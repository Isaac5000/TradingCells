import unittest

from check_java_imports import findings


class JavaImportHygiene(unittest.TestCase):
    def test_unused(self):
        self.assertEqual(list(findings("import a.b.Widget;\nclass Example {}")), [
            (1, "unused explicit import: a.b.Widget")])

    def test_referenced_and_javadoc(self):
        self.assertEqual(list(findings(
            "import a.b.Widget;\n/** See {@link Widget}. */\nclass Example {}")), [])
        self.assertEqual(list(findings(
            "import a.b.Widget;\nclass Example { Widget field; }")), [])

    def test_duplicate(self):
        self.assertEqual(list(findings(
            "import a.b.Widget;\nimport a.b.Widget;\nclass Example { Widget field; }")), [
                (2, "duplicate import: a.b.Widget")])

    def test_static_and_wildcard(self):
        self.assertEqual(list(findings(
            "import static a.b.Constants.LIMIT;\nimport a.b.*;\nclass Example { int n = LIMIT; }")), [])
        self.assertEqual(list(findings(
            "import static a.b.Constants.LIMIT;\nclass Example {}")), [
                (1, "unused explicit import: a.b.Constants.LIMIT")])

    def test_unicode_escape_is_conservative(self):
        self.assertEqual(list(findings(
            "import a.b.Widget;\nclass Example { \\u0057idget field; }")), [])
