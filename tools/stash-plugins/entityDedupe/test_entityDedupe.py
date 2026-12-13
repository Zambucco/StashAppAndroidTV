"""Tests for the entityDedupe matching port and the merge plumbing.

Run with:  python -m unittest discover -s tools/stash-plugins/entityDedupe -p "test_*.py"
The cases mirror app/src/test/java/com/github/damontecres/stashapp/util/NameMatchTest.kt, so the
server rules can never quietly drift away from the Android matcher.
"""

import os
import sys
import unittest

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import entityDedupe as ed  # noqa: E402


class MatchingTest(unittest.TestCase):
    def test_punctuation_and_case_are_ignored(self):
        self.assertTrue(ed.is_duplicate("The Bitterne Park Hotel", "bitterne park hotel"))

    def test_misspelt_venue_is_the_same_place(self):
        self.assertTrue(ed.is_duplicate("Rockin Chair 2016", "Rocking Chair Festival"))

    def test_plural_single_word_is_the_same_place(self):
        self.assertTrue(ed.is_duplicate("Wonkydonk", "Wonkydonks"))

    def test_different_years_are_never_merged(self):
        self.assertFalse(ed.is_duplicate("Rockin Chair 2016", "Rocking Chair 2015"))

    def test_venue_and_event_at_that_venue_stay_apart(self):
        self.assertFalse(ed.is_duplicate("The Rose Bowl", "The Rose Bowl -Southampton Tattoo Festival"))

    def test_numbered_festivals_are_kept_apart(self):
        self.assertFalse(ed.is_duplicate("Gabefest Ten", "Gabefest Thirteen"))

    def test_unrelated_places_are_kept_apart(self):
        self.assertFalse(ed.is_duplicate("The Dolphin", "The Vaults"))

    def test_short_single_words_need_more_than_a_typo(self):
        self.assertFalse(ed.is_duplicate("Brook", "Brooke"))

    def test_generic_words_and_numbers_are_dropped(self):
        self.assertEqual(ed.fuzzy_tokens("The Rose Bowl Tavern 2016"), ["rose", "bowl"])


class GroupingTest(unittest.TestCase):
    def test_keeper_is_the_one_with_most_scenes(self):
        items = [
            {"id": "2", "name": "Rocking Chair Festival", "count": 3},
            {"id": "9", "name": "Rockin Chair 2016", "count": 7},
            {"id": "4", "name": "The Dolphin", "count": 13},
        ]
        groups = ed.find_groups(items)
        self.assertEqual(len(groups), 1)
        self.assertEqual([member["id"] for member in groups[0]], ["9", "2"])

    def test_no_groups_for_distinct_names(self):
        items = [
            {"id": "1", "name": "The 1865", "count": 7},
            {"id": "2", "name": "The Brook", "count": 5},
            {"id": "3", "name": "Tonefest", "count": 7},
        ]
        self.assertEqual(ed.find_groups(items), [])


class FakeStash:
    """Records GraphQL calls and answers the studio queries with canned ids."""

    def __init__(self):
        self.calls = []

    def call(self, query, variables=None):
        self.calls.append((query, variables))
        if query is ed.SCENES_OF_STUDIO:
            return {"scenes": [{"id": "100"}, {"id": "101"}]}
        if query is ed.GALLERIES_OF_STUDIO:
            return {"galleries": []}
        if query is ed.GROUPS_OF_STUDIO:
            return {"groups": []}
        return {}


class MergeTest(unittest.TestCase):
    def test_studio_merge_moves_scenes_then_destroys_the_empty_studio(self):
        stash = FakeStash()
        moved = ed.merge_studios(stash, "5", "7")
        self.assertEqual(moved, 2)
        self.assertIn((ed.BULK_SCENE_STUDIO, {"ids": ["100", "101"], "studio": "5"}), stash.calls)
        self.assertIn((ed.STUDIO_DESTROY, {"id": "7"}), stash.calls)
        # never touch galleries/groups that are empty
        self.assertNotIn(ed.BULK_GALLERY_STUDIO, [query for query, _ in stash.calls])

    def test_performer_and_tag_merges_pass_the_duplicates_as_source(self):
        found = {
            "studios": [],
            "performers": [[{"id": "1", "name": "King King", "count": 9}, {"id": "2", "name": "King Kings", "count": 1}]],
            "tags": [[{"id": "5", "name": "Blues Rock", "count": 4}, {"id": "7", "name": "Bluesrock", "count": 0}]],
        }
        stash = FakeStash()
        merged = ed.apply_merges(stash, found)
        self.assertEqual(merged, 2)
        self.assertIn((ed.PERFORMER_MERGE, {"source": ["2"], "destination": "1"}), stash.calls)
        self.assertIn((ed.TAGS_MERGE, {"source": ["7"], "destination": "5"}), stash.calls)


if __name__ == "__main__":
    unittest.main()
