import unittest

from build_private_atlas import bounds


class PrivateAtlasBoundsTest(unittest.TestCase):
    def test_nominal_and_asymmetric_ranges(self):
        self.assertEqual([6.1, 6.7], bounds("6.1:6.7", "Hardness"))
        self.assertEqual([2.3, 2.9], bounds("2.7+.2-.4", "SG"))
        self.assertEqual([1.34, 1.36], bounds("1.35±.01", "RI"))
        self.assertIsNone(bounds("-", "SG"))

    def test_reject_overlapping_cells_and_inferred_limits(self):
        for value in ("1.42:1.38", "1.6 2.3", "1.5+.2", "1.5?,1.6", "Infinity"):
            with self.subTest(value=value), self.assertRaises(ValueError):
                bounds(value, "RI")
