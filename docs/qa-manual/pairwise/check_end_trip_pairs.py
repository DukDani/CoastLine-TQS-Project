"""T7 (CL-24): checks that the rows of EndTripPairwiseTest cover every pair of parameter values.

Run from the repository root: python docs/qa-manual/pairwise/check_end_trip_pairs.py
It reads the @CsvSource table from the test, so the check always runs against the table the build runs.
"""
import itertools
import pathlib
import re
import sys

TEST = pathlib.Path("backend/src/test/java/pt/ua/coastline/hub/EndTripPairwiseTest.java")
VALUES = [
    ["LOW", "MID", "HIGH", "EVENT"],                          # season
    ["NONE", "BEACH"],                                        # zone of the hub
    ["E_BIKE", "E_SCOOTER", "CARGO_BIKE", "ADAPTED_BIKE"],    # vehicle type
    ["ROOM", "FULL"],                                         # hub state
    ["29", "35", "45", "60"],                                 # vehicles parked in the zone
]

block = re.search(r'textBlock = """(.*?)"""', TEST.read_text(encoding="utf-8"), re.S).group(1)
rows = [[cell.strip() for cell in line.split(",")][:5]
        for line in block.splitlines() if line.strip() and not line.strip().startswith("#")]

needed = {(a, va, b, vb) for a, b in itertools.combinations(range(5), 2) for va in VALUES[a] for vb in VALUES[b]}
covered = {(a, row[a], b, row[b]) for row in rows for a, b in itertools.combinations(range(5), 2)}
missing = sorted(needed - covered)
full = 1
for values in VALUES:
    full *= len(values)
print(f"{len(rows)} rows instead of {full}; {len(needed)} pairs, {len(missing)} missing")
for pair in missing:
    print("missing:", pair)
sys.exit(1 if missing else 0)
