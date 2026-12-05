import unittest

from build_identification_evidence import numeric


class IdentificationExtractionTest(unittest.TestCase):
    def test_exact_interval_and_explicit_uncertainty(self):
        self.assertEqual(numeric("3.52 (+/-0.10)", "SpecificGravity"), [3.42, 3.62])
        self.assertEqual(numeric("1.762 to 1.770 (+0.009/-0.005)", "RefractiveIndex"), [1.757, 1.779])
        self.assertEqual(numeric("1.544 to 1.553", "RefractiveIndex"), [1.544, 1.553])
        self.assertEqual(numeric("0.044 (moderate fire)", "Dispersion"), [0.044, 0.044])

    def test_no_inference_from_unresolved_or_invalid_readings(self):
        self.assertIsNone(numeric("OTL", "RefractiveIndex"))
        self.assertIsNone(numeric("3.5 or 4.5", "SpecificGravity"))
        self.assertIsNone(numeric("4 to 3", "Hardness"))
        self.assertIsNone(numeric("0.7", "RefractiveIndex"))
