import unittest

from build_dictionary_local_facts import interval, name_key


class LocalFactsTest(unittest.TestCase):
    def test_recorded_intervals_require_both_ordered_bounded_values(self):
        self.assertEqual(interval(2, 4, 1, 10), "2–4")
        self.assertEqual(interval(7, 7, 1, 10), "7")
        self.assertIsNone(interval(None, 4, 1, 10))
        self.assertIsNone(interval(8, 4, 1, 10))
        self.assertIsNone(interval(1, float("inf"), 1, 10))
        self.assertIsNone(interval(1, "4", 1, 10))

    def test_name_normalization_does_not_merge_distinct_words(self):
        self.assertEqual(name_key("GéM—Name"), "gem name")
        self.assertNotEqual(name_key("name one"), name_key("name two"))
