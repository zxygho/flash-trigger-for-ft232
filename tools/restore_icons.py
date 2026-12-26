#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Restore the five launcher icons from base64 data files in tools/icons/.

The repository does not store binary PNGs directly (upload-channel limit);
the launcher icons are kept as base64 text in tools/icons/. After cloning,
run:

    python3 tools/restore_icons.py

The script decodes each base64 file into the matching
``app/src/main/res/mipmap-*/ic_launcher.png``.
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


def main():
    for folder in ICONS:
        b64_path = os.path.join(DATA_DIR, folder + ".b64")
        out_dir = os.path.join(ROOT, "app", "src", "main", "res", folder)
        os.makedirs(out_dir, exist_ok=True)
        out = os.path.join(out_dir, "ic_launcher.png")
        with open(b64_path, "r", encoding="utf-8") as f:
            b64 = "".join(f.read().split())
        with open(out, "wb") as f:
            f.write(base64.b64decode(b64))
        print("restored", out)


if __name__ == "__main__":
    main()
