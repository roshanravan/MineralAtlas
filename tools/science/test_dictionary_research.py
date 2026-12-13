import unittest

from process_dictionary_research import key, positioned_entries


class PageFixture:
    def extract_text(self, visitor_text):
        def emit(text, x, y, bold=False):
            visitor_text(text, [], [10.5, 0, 0, 10.5, x, y],
                         {"/BaseFont": "/TestBold" if bold else "/Test"}, 1)
        emit("Fixture", 36, 650, True)
        emit(";", 64, 650, True)
        emit("first meaning", 70, 650)
        emit("continuation", 36, 636)
        emit("Fixture;", 284, 650, True)
        emit("second meaning", 324, 650)
        emit("Table 1;", 350, 600, True)


class DictionaryResearchTest(unittest.TestCase):
    def test_layout_preserves_repeated_meanings_and_split_punctuation(self):
        rows = positioned_entries(PageFixture())
        self.assertEqual([name for name, body in rows], ["Fixture", "Fixture"])
        self.assertEqual(rows[0][1], "first meaning continuation")
        self.assertTrue(rows[1][1].startswith("second meaning"))

    def test_research_normalization_retains_distinct_symbols(self):
        self.assertEqual(key(" A’B\u00ad "), "a'b")
        self.assertNotEqual(key("A"), key("Å"))
        self.assertNotEqual(key("a"), key("α"))
