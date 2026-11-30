"""Conservative source hygiene checks; javac remains the semantic authority."""
from pathlib import Path
import re

ROOT = Path(__file__).resolve().parents[1] / "src/main/java"
IMPORT = re.compile(r"^import (static )?([\w.]+);", re.MULTILINE)
ALL_IMPORTS = re.compile(r"^import [^;]+;", re.MULTILINE)


def findings(source):
    """Find duplicate explicit imports and names absent even from comments/Javadoc."""
    imports = list(IMPORT.finditer(source))
    body = ALL_IMPORTS.sub("", source)
    # Escaped Java identifiers require a real compiler/parser to interpret.
    escaped = re.search(r"\\u+[0-9a-fA-F]{4}", body)
    seen = set()
    for entry in imports:
        key = (entry[1], entry[2])
        line = source.count("\n", 0, entry.start()) + 1
        name = entry[2].rsplit(".", 1)[-1]
        if key in seen:
            yield line, f"duplicate import: {entry[2]}"
        elif not escaped and not re.search(r"(?<![\w$])" + re.escape(name) + r"(?![\w$])", body):
            yield line, f"unused explicit import: {entry[2]}"
        seen.add(key)


def main():
    files = sorted(ROOT.rglob("*.java"))
    violations = []
    for path in files:
        for line, reason in findings(path.read_text(encoding="utf-8-sig")):
            violations.append(f"{path.relative_to(ROOT)}:{line}: {reason}")
    if violations:
        print("\n".join(violations))
        return 1
    print(f"Java import hygiene passed ({len(files)} production files).")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
