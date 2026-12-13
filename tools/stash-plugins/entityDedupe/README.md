# entityDedupe (Stash 2 / GigVault plugin)

Server-side twin of the Android matcher. Reports — and, only on request, merges — studios, performers and tags whose
names differ by spelling, a plural or one typo. The rules are a 1:1 port of
`app/src/main/java/com/github/damontecres/stashapp/util/PerformanceTitleParser.kt`
(`entityKey`, `fuzzyTokens`, `closeToken`, `fuzzyNameMatches`), so the app and the server cannot drift apart.

## Install

```powershell
ssh unraid "mkdir -p /mnt/user/appdata/stash2/plugins/entityDedupe"
(Get-Content -Raw .\entityDedupe.py) | ssh unraid "cat > '/mnt/user/appdata/stash2/plugins/entityDedupe/entityDedupe.py'"
(Get-Content -Raw .\entityDedupe.yml) | ssh unraid "cat > '/mnt/user/appdata/stash2/plugins/entityDedupe/entityDedupe.yml'"
ssh unraid "chown -R 99:users /mnt/user/appdata/stash2/plugins/entityDedupe"
```

Then `mutation { reloadPlugins }` against `http://192.168.1.172:10000/graphql` (or restart the container).

> `scp` to `unraid` hangs silently on this workstation — pipe through `ssh ... "cat > …"` instead.

## Use

- **Settings → Tasks → Entity Dedupe → Report duplicate names** — read-only; one log line per group.
- **… → Merge duplicate names** — same report, then merges. Refuses unless `confirm: "yes"` is passed as an argument:
  `runPluginTask(plugin_id: "entityDedupe", task_name: "Merge duplicate names", args_map: {confirm: "yes"})`.
- Logs: `ssh unraid "docker logs stash2 --tail 40 | grep 'Entity Dedupe'"`.

## Rules

| Case | Result |
| --- | --- |
| `Rockin Chair 2016` vs `Rocking Chair Festival` | duplicate (prefix/typo tolerance) |
| `… 2016` vs `… 2015` | never merged (conflicting numbers) |
| `The Rose Bowl` vs `The Rose Bowl -Southampton Tattoo Festival` | separate (size ratio < 0.6) |
| `Gabefest Ten` vs `Gabefest Thirteen` | separate (single-word names need 6+ letters) |
| `Wonkydonk` vs `Wonkydonks` | duplicate (whole-library single-word rule) |

Merge keeps the entry with the most scenes (tie: lowest id). Performers and tags use `performerMerge`/`tagsMerge`;
v0.31.x has no `studioMerge`, so scenes/galleries/groups are re-pointed with the bulk updates and the emptied studio is
destroyed.

## Test

```powershell
python -m unittest discover -s tools/stash-plugins/entityDedupe -p "test_*.py"
```

13 tests, mirroring `app/src/test/java/com/github/damontecres/stashapp/util/NameMatchTest.kt` and covering the merge
plumbing with a fake GraphQL client.
