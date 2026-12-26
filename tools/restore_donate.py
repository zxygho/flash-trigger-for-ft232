#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Restore the donation (WeChat / Alipay) QR codes from base64 text in tools/donate/.

Like the launcher icons, the repository does not store binary images directly
(upload-channel limit); the donation QR codes are kept as base64 fragments in
``tools/donate/``. After cloning, run:

    python3 tools/restore_donate.py

Each code is a sequence of ``<name>.part1.b64``, ``<name>.part2.b64``, ...
fragments that are concatenated before decoding. The script writes the decoded
WebP image into ``docs/donate/<name>.webp``.
"""
import base64
import os

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
DATA_DIR = os.path.join(HERE, "donate")
OUT_DIR = os.path.join(ROOT, "docs", "donate")

CODES = [
    "alipay",
    "wechat",
]


def load_b64(name):
    parts = []
    index = 1
    while True:
        part = os.path.join(DATA_DIR, name + ".part" + str(index) + ".b64")
        if not os.path.exists(part):
            break
        with open(part, "r", encoding="utf-8") as f:
            parts.append("".join(f.read().split()))
        index += 1
    return "".join(parts)


def main():
    os.makedirs(OUT_DIR, exist_ok=True)
    for name in CODES:
        b64 = load_b64(name)
        out = os.path.join(OUT_DIR, name + ".webp")
        with open(out, "wb") as f:
            f.write(base64.b64decode(b64))
        print("restored", out)


if __name__ == "__main__":
    main()
