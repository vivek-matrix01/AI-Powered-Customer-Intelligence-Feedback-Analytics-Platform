import unittest
import json

from pydantic import ValidationError
from app import parse_analysis

FEATURES = ("product_damage", "refund_request", "delivery_issue", "support_issue",
            "safety_concern", "packaging_issue", "pricing_issue")


class ClassifierContractTests(unittest.TestCase):
    def baseline(self):
        return {"sentiment": "positive",
                "features": {key: {"state": "absent", "evidence": None} for key in FEATURES}}

    def test_accepts_verified_evidence(self):
        data = self.baseline()
        data["sentiment"] = "negative"
        data["features"]["product_damage"] = {"state": "present", "evidence": "arrived broken"}
        result = parse_analysis(json.dumps(data), "The headphones arrived broken.")
        self.assertEqual(result.features.product_damage.state, "present")

    def test_rejects_fabricated_evidence(self):
        data = self.baseline()
        data["features"]["refund_request"] = {"state": "present", "evidence": "I want a refund"}
        with self.assertRaises(ValueError):
            parse_analysis(json.dumps(data), "Excellent product.")

    def test_rejects_action_field_and_wrong_states(self):
        data = self.baseline()
        data["approved_refund"] = True
        with self.assertRaises(ValidationError):
            parse_analysis(json.dumps(data), "Excellent product.")
        data = self.baseline()
        data["features"]["safety_concern"]["state"] = "urgent"
        with self.assertRaises(ValidationError):
            parse_analysis(json.dumps(data), "Excellent product.")


if __name__ == "__main__":
    unittest.main()
