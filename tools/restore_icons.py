#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Restore the five launcher icons from base64 data files in tools/icons/.

The repository does not store binary PNGs directly (upload-channel limit);
the launcher icons are kept as base64 text in tools/icons/. After cloning,
run:

    python3 tools/restore_icons.py

Each icon is either a single ``<folder>.b64`` file, or a sequence of
``<folder>.part1.b64``, ``<folder>.part2.b64``, ... fragments that are
concatenated before decoding. The script writes the decoded PNG into
``app/src/main/res/<folder>/ic_launcher.png``.
"""
import base64
import os

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
DATA_DIR = os.path.join(HERE, "icons")

ICONS = [
    "mipmap-mdpi",
    "mipmap-hdpi",
    "mipmap-xhdpi",
    "mipmap-xxhdpi",
    "mipmap-xxxhdpi",
]


def load_b64(folder):
    single = os.path.join(DATA_DIR, folder + ".b64")
    if os.path.exists(single):
        with open(single, "r", encoding="utf-8") as f:
            return "".join(f.read().split())

    parts = []
    index = 1
    while True:
        part = os.path.join(DATA_DIR, folder + ".part" + str(index) + ".b64")
        if not os.path.exists(part):
            break
        with open(part, "r", encoding="utf-8") as f:
            parts.append("".join(f.read().split()))
        index += 1
    return "".join(parts)


def main():
    for folder in ICONS:
        out_dir = os.path.join(ROOT, "app", "src", "main", "res", folder)
        os.makedirs(out_dir, exist_ok=True)
        out = os.path.join(out_dir, "ic_launcher.png")
        b64 = load_b64(folder)
        with open(out, "wb") as f:
            f.write(base64.b64decode(b64))
        print("restored", out)


if __name__ == "__main__":
    main()
