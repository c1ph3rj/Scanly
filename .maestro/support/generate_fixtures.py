"""Creates the documents the Maestro flows import, with new text on every run.

The text is unique per run, so a flow that finds it in Scanly proves this run's page went through
import, recognition, search and export, and not something left on the device.

    python generate_fixtures.py <output folder> [--seed N]

Writes page-1.png, page-2.png, report.pdf (three pages), letter.pdf (one page) and fixtures.json.
"""

import argparse
import json
import random
import time
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

# Plain words without look-alike characters, so a mismatch is a real recognition failure.
FIRST = ["Maple", "Harbor", "Granite", "Walnut", "Meadow", "Copper", "Summit", "Lantern"]
SECOND = ["Garden", "Market", "Bakery", "Studio", "Laundry", "Furniture", "Printing", "Hardware"]
NAMES = ["Anderson", "Fernandez", "Krishnan", "Petersen", "Donovan", "Tanaka", "Romano", "Hughes"]
ITEMS = ["Paper", "Pencils", "Notebooks", "Markers", "Envelopes", "Folders", "Staplers", "Scissors"]


def font(size, bold=False):
    names = ["arialbd.ttf", "DejaVuSans-Bold.ttf"] if bold else ["arial.ttf", "DejaVuSans.ttf"]
    for name in names:
        try:
            return ImageFont.truetype(name, size)
        except OSError:
            continue
    return ImageFont.load_default(size)


def draw_page(path, heading, lines, seed):
    """A white page lying on a darker desk, slightly turned, like a photo of a document."""
    page = Image.new("RGB", (1240, 1754), "#fbfaf6")
    draw = ImageDraw.Draw(page)
    draw.text((110, 130), heading, font=font(76, bold=True), fill="#161616")
    draw.line((110, 245, 1130, 245), fill="#333333", width=5)
    y = 320
    for line in lines:
        draw.text((110, y), line, font=font(46), fill="#202020")
        y += 96
    turned = page.rotate(random.Random(seed).uniform(-2, 2), expand=True, resample=Image.BICUBIC, fillcolor="#5b4636")
    desk = Image.new("RGB", (turned.width + 260, turned.height + 260), "#5b4636")
    desk.paste(turned, (130, 130))
    desk.save(path)


def write_pdf(path, pages):
    """A small PDF with selectable Helvetica text, written by hand to avoid another dependency."""
    objects = ["<< /Type /Catalog /Pages 2 0 R >>", "", "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>"]
    kids = []
    for lines in pages:
        text = "BT /F1 22 Tf 34 TL 60 760 Td " + " ".join(f"({line}) Tj T*" for line in lines) + " ET"
        objects.append(f"<< /Length {len(text)} >>\nstream\n{text}\nendstream")
        objects.append(
            "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] "
            f"/Resources << /Font << /F1 3 0 R >> >> /Contents {len(objects)} 0 R >>"
        )
        kids.append(f"{len(objects)} 0 R")
    objects[1] = f"<< /Type /Pages /Count {len(kids)} /Kids [{' '.join(kids)}] >>"
    out = "%PDF-1.4\n"
    offsets = []
    for number, body in enumerate(objects, start=1):
        offsets.append(len(out))
        out += f"{number} 0 obj\n{body}\nendobj\n"
    start = len(out)
    out += f"xref\n0 {len(objects) + 1}\n0000000000 65535 f \n"
    out += "".join(f"{offset:010d} 00000 n \n" for offset in offsets)
    out += f"trailer << /Size {len(objects) + 1} /Root 1 0 R >>\nstartxref\n{start}\n%%EOF\n"
    path.write_bytes(out.encode("ascii"))


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("output", type=Path)
    parser.add_argument("--seed", type=int, default=int(time.time()))
    args = parser.parse_args()
    args.output.mkdir(parents=True, exist_ok=True)
    rng = random.Random(args.seed)

    shop_word, other_word = rng.sample(FIRST, 2)
    shop = f"{shop_word} {rng.choice(SECOND)}"
    customer, sender = rng.sample(NAMES, 2)
    items = rng.sample(ITEMS, 4)

    draw_page(
        args.output / "page-1.png",
        shop,
        [f"Invoice for {customer}", "", *[f"{item}  {rng.randint(12, 89)}.00" for item in items], "", "Thank you for your order"],
        args.seed,
    )
    draw_page(
        args.output / "page-2.png",
        f"{other_word} Notes",
        [f"Letter from {sender}", "", "Please review the attached pages", "and reply before the next meeting."],
        args.seed + 1,
    )
    write_pdf(args.output / "report.pdf", [[f"{shop} report", f"Page {n} of 3", f"Prepared by {sender}"] for n in (1, 2, 3)])

    write_pdf(args.output / "letter.pdf", [[f"{other_word} letter", f"From {sender}"]])

    fixtures = {"seed": args.seed, "shop": shop, "shopWord": shop_word, "customer": customer, "secondWord": other_word, "sender": sender}
    (args.output / "fixtures.json").write_text(json.dumps(fixtures, indent=2), encoding="utf-8")
    print(json.dumps(fixtures))


if __name__ == "__main__":
    main()
