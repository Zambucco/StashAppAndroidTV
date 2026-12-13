"""entityDedupe - server-side name de-duplication for Stash (GigVault).

The StashAppAndroidTV title splitter, the tagger (``TaggerEngine``) and the location finder all
resolve names with ``util/NameMatch.kt``, which delegates to ``PerformanceTitleParser``. Anything
that creates entities *outside* the app - the web UI's Scrape, the Tagger, ``bulkImportPerformers``,
a folder watcher - can still introduce a second studio / performer / tag for the same thing.

This plugin applies the very same comparison rules on the server, so ``Rockin Chair`` and
``Rocking Chair Festival`` are recognised as one venue even when they were created elsewhere:

* ``entity_key`` / ``fuzzy_tokens`` / ``close_token`` / ``fuzzy_name_matches`` are a 1:1 port of
  ``PerformanceTitleParser.entityKey`` / ``fuzzyTokens`` / ``closeToken`` / ``fuzzyNameMatches``
  (``FUZZY_MIN_SIZE_RATIO = 0.6``, prefix tolerance of 2 characters, edit distance <= 1 for
  words of 5+ letters, filler and type words removed, numbers removed).
* One deliberate addition for whole-library use: two *single-word* names of 6+ letters that are a
  typo apart (``Wonkydonk`` / ``Wonkeydonk``) are also considered the same, because the splitter's
  "two tokens or nothing" rule would never catch them. The splitter itself stays untouched.
* A hard guard: two *conflicting* numbers are never grouped (``Rockin Chair 2016`` vs ``Rocking
  Chair 2015``, ``Gabefest Ten`` vs ``Gabefest Thirteen``). A year on only one side is accepted,
  because the splitter's own fixture ``Rocking Chair Festival`` carries it in the title only.

Tasks
-----
``Report duplicate names`` (mode=report)
    Read-only. Writes one log line per group; nothing is modified.

``Merge duplicate names`` (mode=merge)
    Repeats the report, then merges each group into the entry with the most scenes (ties: the
    lowest id, i.e. the oldest record). Performers and tags use ``performerMerge`` / ``tagsMerge``.
    Stash v0.31 has no ``studioMerge``, so scenes, galleries and groups are re-pointed with the
    bulk update mutations and the emptied studio is destroyed afterwards.
    Refuses to run unless the ``confirm`` argument is exactly ``yes``.
"""

import json
import re
import sys
import unicodedata
import urllib.request
from collections import defaultdict

try:
    import stashapi.log as log
except ImportError:  # running outside Stash (tests, manual run)
    import logging

    logging.basicConfig(level=logging.INFO, format="%(levelname)s %(message)s")
    log = logging.getLogger("entityDedupe")


def _info(message, *args):
    """stashapi.log.info takes a single string, so the formatting happens here."""
    log.info(message % args if args else message)


def _error(message, *args):
    log.error(message % args if args else message)

# --------------------------------------------------------------------------------------
# Name matching - ported 1:1 from PerformanceTitleParser.kt (+ NameMatch.kt)
# --------------------------------------------------------------------------------------

STOPWORDS = {
    "the",
    "a",
    "an",
    "and",
    "of",
    "at",
    "in",
    "on",
    "to",
    "for",
    "with",
    "live",
    "presents",
}

FESTIVAL_WORDS = ["festival", "fest", "weekender", "fringe", "carnival", "gathering", "jamboree"]

VENUE_WORDS = [
    "tavern",
    "hotel",
    "inn",
    "pub",
    "bar",
    "club",
    "hall",
    "rooms",
    "room",
    "arms",
    "pavilion",
    "theatre",
    "theater",
    "arena",
    "stadium",
    "park",
    "centre",
    "center",
    "venue",
    "brewery",
    "mill",
    "farm",
    "church",
    "stage",
    "marquee",
    "academy",
    "ballroom",
    "casino",
    "cellar",
    "cellars",
    "tap",
    "brewhouse",
    "barns",
    "skittle",
    "alehouse",
]

NUMBER_TOKEN = re.compile(r"^\d{1,4}$")
MIN_SIZE_RATIO = 0.6
SINGLE_WORD_MIN_LENGTH = 6


def _strip_diacritics(text):
    decomposed = unicodedata.normalize("NFKD", text)
    return "".join(char for char in decomposed if not unicodedata.combining(char))


def entity_key(name):
    """Lower case, no diacritics/punctuation, '&' and 'and' dropped, leading 'the' removed."""
    key = _strip_diacritics(name or "").lower()
    key = key.replace("&", " ")
    key = re.sub(r"\band\b", " ", key)
    key = re.sub(r"[^a-z0-9]+", " ", key)
    key = re.sub(r"\s+", " ", key).strip()
    if key.startswith("the "):
        key = key[4:].strip()
    return key


GENERIC_WORDS = {entity_key(word) for word in FESTIVAL_WORDS + VENUE_WORDS}


def fuzzy_tokens(name):
    """Distinctive words of a name, filler/type words and numbers removed (order kept)."""
    tokens = []
    seen = set()
    for token in entity_key(name).split(" "):
        if not token or token in STOPWORDS or token in GENERIC_WORDS:
            continue
        if NUMBER_TOKEN.match(token):
            continue
        if token in seen:
            continue
        seen.add(token)
        tokens.append(token)
    return tokens


def edit_distance_at_most(first, second, maximum):
    """Bounded Levenshtein check, mirroring PerformanceTitleParser.editDistanceAtMost."""
    if abs(len(first) - len(second)) > maximum:
        return False
    previous = list(range(len(second) + 1))
    for i in range(1, len(first) + 1):
        current = [i]
        for j in range(1, len(second) + 1):
            substitution = previous[j - 1] + (0 if first[i - 1] == second[j - 1] else 1)
            current.append(min(current[j - 1] + 1, previous[j] + 1, substitution))
        if min(current) > maximum:
            return False
        previous = current
    return previous[-1] <= maximum


def close_token(first, second):
    """`rockin`/`rocking` (prefix, <=2 chars apart) or a single typo in words of 5+ letters."""
    if first == second:
        return True
    if len(first) >= 4 and len(second) >= 4 and abs(len(first) - len(second)) <= 2:
        if first.startswith(second) or second.startswith(first):
            return True
    return len(first) >= 5 and len(second) >= 5 and edit_distance_at_most(first, second, 1)


def fuzzy_name_matches(first_name, second_name):
    """Every word of the shorter name must appear (allowing a typo/plural) in the longer one."""
    first = fuzzy_tokens(first_name)
    second = fuzzy_tokens(second_name)
    if len(first) < 2 or len(second) < 2:
        return False
    shorter, longer = (first, second) if len(first) <= len(second) else (second, first)
    if len(shorter) < len(longer) * MIN_SIZE_RATIO:
        return False
    if not any(len(token) >= 4 for token in shorter):
        return False
    return all(any(close_token(token, other) for other in longer) for token in shorter)


def numbers_in(name):
    return tuple(sorted(re.findall(r"\d+", entity_key(name))))


def is_duplicate(first_name, second_name):
    """Same entity? Splitter rule + single-word typo rule, never across conflicting years.

    A number on only one side is fine (`Rockin Chair 2016` vs `Rocking Chair Festival`), two
    different numbers are not (`Rockin Chair 2016` vs `Rocking Chair 2015`).
    """
    if entity_key(first_name) == entity_key(second_name):
        return True
    first_numbers = numbers_in(first_name)
    second_numbers = numbers_in(second_name)
    if first_numbers and second_numbers and first_numbers != second_numbers:
        return False
    if fuzzy_name_matches(first_name, second_name):
        return True
    first = fuzzy_tokens(first_name)
    second = fuzzy_tokens(second_name)
    if len(first) == 1 and len(second) == 1:
        if len(first[0]) >= SINGLE_WORD_MIN_LENGTH and len(second[0]) >= SINGLE_WORD_MIN_LENGTH:
            return close_token(first[0], second[0])
    return False


# --------------------------------------------------------------------------------------
# Stash access
# --------------------------------------------------------------------------------------

STUDIOS_QUERY = """query($page: Int!, $per_page: Int!) {
  findStudios(filter: {page: $page, per_page: $per_page}) { count studios { id name scene_count } }
}"""

PERFORMERS_QUERY = """query($page: Int!, $per_page: Int!) {
  findPerformers(filter: {page: $page, per_page: $per_page}) { count performers { id name scene_count } }
}"""

TAGS_QUERY = """query($page: Int!, $per_page: Int!) {
  findTags(filter: {page: $page, per_page: $per_page}) { count tags { id name scene_count } }
}"""

SCENES_OF_STUDIO = """query($sid: ID!) {
  findScenes(filter: {per_page: -1}, scene_filter: {studios: {value: [$sid], modifier: EQUALS}}) {
    scenes { id }
  }
}"""

GALLERIES_OF_STUDIO = """query($sid: ID!) {
  findGalleries(filter: {per_page: -1}, gallery_filter: {studios: {value: [$sid], modifier: EQUALS}}) {
    galleries { id }
  }
}"""

GROUPS_OF_STUDIO = """query($sid: ID!) {
  findGroups(filter: {per_page: -1}, group_filter: {studios: {value: [$sid], modifier: EQUALS}}) {
    groups { id }
  }
}"""

BULK_SCENE_STUDIO = """mutation($ids: [ID!]!, $studio: ID!) {
  bulkSceneUpdate(input: {ids: $ids, studio_id: $studio}) { __typename }
}"""

BULK_GALLERY_STUDIO = """mutation($ids: [ID!]!, $studio: ID!) {
  bulkGalleryUpdate(input: {ids: $ids, studio_id: $studio}) { __typename }
}"""

BULK_GROUP_STUDIO = """mutation($ids: [ID!]!, $studio: ID!) {
  bulkGroupUpdate(input: {ids: $ids, studio_id: $studio}) { __typename }
}"""

STUDIO_DESTROY = """mutation($id: ID!) { studioDestroy(input: {id: $id}) }"""

PERFORMER_MERGE = """mutation($source: [ID!]!, $destination: ID!) {
  performerMerge(input: {source: $source, destination: $destination}) { id name }
}"""

TAGS_MERGE = """mutation($source: [ID!]!, $destination: ID!) {
  tagsMerge(input: {source: $source, destination: $destination}) { id name }
}"""


class Stash:
    """Minimal GraphQL client (stdlib only) built from Stash's server_connection block."""

    def __init__(self, connection):
        scheme = (connection or {}).get("Scheme") or "http"
        host = (connection or {}).get("Host") or "localhost"
        port = (connection or {}).get("Port") or 9999
        self.url = "{}://{}:{}/graphql".format(scheme, host, port)
        self.headers = {"Content-Type": "application/json"}
        api_key = (connection or {}).get("ApiKey") or ""
        if api_key:
            self.headers["ApiKey"] = api_key

    def call(self, query, variables=None):
        payload = json.dumps({"query": query, "variables": variables or {}}).encode("utf-8")
        request = urllib.request.Request(self.url, data=payload, headers=self.headers, method="POST")
        with urllib.request.urlopen(request, timeout=120) as response:
            body = json.loads(response.read())
        if body.get("errors"):
            raise RuntimeError(body["errors"])
        return body["data"]

    def collect(self, query, field, container, per_page=500):
        """Every entity of one kind that has a non-empty name, with its scene count."""
        items = []
        page = 1
        while True:
            data = self.call(query, {"page": page, "per_page": per_page})[field]
            items.extend(data[container])
            if len(items) >= data["count"] or not data[container]:
                break
            page += 1
        return [
            {"id": item["id"], "name": (item.get("name") or "").strip(), "count": item.get("scene_count") or 0}
            for item in items
            if (item.get("name") or "").strip()
        ]


def candidate_pairs(items):
    """Only compare names that share an exact key or a 4-character token prefix."""
    buckets = defaultdict(list)
    for index, item in enumerate(items):
        key = entity_key(item["name"])
        if key:
            buckets["key:" + key].append(index)
        for token in set(fuzzy_tokens(item["name"])):
            buckets["tok:" + token[:4]].append(index)

    pairs = set()
    for indexes in buckets.values():
        if len(indexes) < 2:
            continue
        for i in range(len(indexes)):
            for j in range(i + 1, len(indexes)):
                pairs.add((indexes[i], indexes[j]))
    return pairs


def find_groups(items):
    """Clusters of items that are the same entity, each sorted with the keeper first."""
    parent = list(range(len(items)))

    def find(index):
        while parent[index] != index:
            parent[index] = parent[parent[index]]
            index = parent[index]
        return index

    def union(first, second):
        first, second = find(first), find(second)
        if first != second:
            parent[second] = first

    for first, second in candidate_pairs(items):
        if is_duplicate(items[first]["name"], items[second]["name"]):
            union(first, second)

    clusters = defaultdict(list)
    for index, item in enumerate(items):
        clusters[find(index)].append(item)

    groups = []
    for members in clusters.values():
        if len(members) < 2:
            continue
        # Keeper: most scenes, then the oldest (lowest numeric id).
        members.sort(key=lambda member: (-member["count"], sortable_id(member)))
        groups.append(members)
    groups.sort(key=lambda group: group[0]["name"].lower())
    return groups


def sortable_id(member):
    try:
        return int(member["id"])
    except (TypeError, ValueError):
        return 0


# --------------------------------------------------------------------------------------
# Report / merge
# --------------------------------------------------------------------------------------

KINDS = (
    ("studios", STUDIOS_QUERY, "findStudios", "studios"),
    ("performers", PERFORMERS_QUERY, "findPerformers", "performers"),
    ("tags", TAGS_QUERY, "findTags", "tags"),
)


def describe(member):
    return "{} (id {}, {} scenes)".format(member["name"], member["id"], member["count"])


def report(stash):
    """Log every group of names that look like the same entity; returns {kind: [group]}."""
    found = {}
    for kind, query, field, container in KINDS:
        items = stash.collect(query, field, container)
        groups = find_groups(items)
        found[kind] = groups
        if not groups:
            _info("%s: %d named item(s), no duplicates", kind, len(items))
            continue
        _info("%s: %d named item(s), %d duplicate group(s)", kind, len(items), len(groups))
        for group in groups:
            keeper = group[0]
            others = "; ".join(describe(member) for member in group[1:])
            _info("  KEEP %s <- %s", describe(keeper), others)
    return found


def merge_studios(stash, keep_id, drop_id):
    """Stash v0.31 has no studioMerge: re-point everything, then destroy the empty studio."""
    moved = 0
    for query, container, mutation in (
        (SCENES_OF_STUDIO, "scenes", BULK_SCENE_STUDIO),
        (GALLERIES_OF_STUDIO, "galleries", BULK_GALLERY_STUDIO),
        (GROUPS_OF_STUDIO, "groups", BULK_GROUP_STUDIO),
    ):
        ids = [row["id"] for row in stash.call(query, {"sid": drop_id})[container]]
        if ids:
            stash.call(mutation, {"ids": ids, "studio": keep_id})
            moved += len(ids)
    stash.call(STUDIO_DESTROY, {"id": drop_id})
    return moved


def apply_merges(stash, found):
    """Merge every reported group into its keeper. Nothing here is reversible - be certain."""
    merged = 0
    for group in found["performers"]:
        keep = group[0]["id"]
        others = [member["id"] for member in group[1:]]
        try:
            stash.call(PERFORMER_MERGE, {"source": others, "destination": keep})
            merged += len(others)
            _info("performers: merged %s into %s (%s)", others, keep, group[0]["name"])
        except Exception as error:  # keep going, one bad group must not stop the rest
            _error("performers: merge failed for %s: %s", group[0]["name"], error)

    for group in found["tags"]:
        keep = group[0]["id"]
        others = [member["id"] for member in group[1:]]
        try:
            stash.call(TAGS_MERGE, {"source": others, "destination": keep})
            merged += len(others)
            _info("tags: merged %s into %s (%s)", others, keep, group[0]["name"])
        except Exception as error:
            _error("tags: merge failed for %s: %s", group[0]["name"], error)

    for group in found["studios"]:
        keep = group[0]
        for member in group[1:]:
            try:
                moved = merge_studios(stash, keep["id"], member["id"])
                merged += 1
                _info(
                    "studios: moved %d scene(s)/gallery(s)/group(s) from %s into %s, destroyed the empty studio",
                    moved,
                    member["name"],
                    keep["name"],
                )
            except Exception as error:
                _error("studios: merge failed for %s: %s", member["name"], error)
    return merged


def main():
    raw = sys.stdin.read()
    if not raw.strip():
        _error("no arguments on stdin - run this from Settings > Tasks")
        return 1

    payload = json.loads(raw)
    args = payload.get("args") or {}
    mode = str(args.get("mode") or "report").lower()
    confirm = str(args.get("confirm") or "").lower()
    stash = Stash(payload.get("server_connection") or {})

    _info("entityDedupe: mode=%s server=%s", mode, stash.url)
    found = report(stash)
    total = sum(len(groups) for groups in found.values())

    if mode != "merge":
        _info("dry run complete: %d duplicate group(s) found, nothing changed", total)
        return 0
    if confirm != "yes":
        _info("mode=merge but confirm is not 'yes': reported only, nothing changed")
        return 0
    if not total:
        _info("nothing to merge")
        return 0

    _info("merging %d group(s) - this rewrites relations", total)
    merged = apply_merges(stash, found)
    _info("done: merged %d entit(ies). Re-run the report task to confirm", merged)
    return 0


if __name__ == "__main__":
    sys.exit(main())
