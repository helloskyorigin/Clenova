"""Reject collisions among native MainActivity request codes."""
import re
from pathlib import Path
source = Path("app/src/main/java/com/clenova/app/MainActivity.java").read_text()
codes = {}
for name, value in re.findall(r"\b((?:REQUEST|PICK|EXPORT)_[A-Z_]+)\s*=\s*(\d+)\b", source):
    value = int(value)
    if value in codes:
        raise AssertionError(f"Request code {value}: {codes[value]} and {name}")
    codes[value] = name
assert len(codes) >= 12
print("MainActivity request codes are unique")
