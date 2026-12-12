import re
from pathlib import Path

input_dir = Path(r"E:\DoAnTotNgiep\chart\input")
output_dir = Path(r"E:\DoAnTotNgiep\chart\output")

output_dir.mkdir(parents=True, exist_ok=True)

for input_file in input_dir.glob("*.svg"):
    output_file = output_dir / input_file.name

    with open(input_file, "r", encoding="utf-8") as f:
        svg = f.read()

    svg = re.sub(
        r'<text\b[^>]*>Visual Paradigm Enterprise \[evaluation copy\]\s*</text>',
        '',
        svg
    )

    with open(output_file, "w", encoding="utf-8") as f:
        f.write(svg)

    print(f"Processed: {input_file.name}")

print("Done!")