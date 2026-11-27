#!/usr/bin/env python3
"""Ganti placeholder 'yourusername' dengan username Anda (isi file + nama folder/package).

Pemakaian (dari folder proyek):  python rename.py ifs18005
Hasil: package org.delcom.<username>springbootcashflow, artifact <username>-p6-pbo2026-springboot-cashflow
"""
import os
import re
import sys

PLACEHOLDER = "yourusername"
TEXT_EXT = {".java", ".xml", ".yaml", ".yml", ".md", ".css", ".properties", ".example", ""}


def main() -> None:
    if len(sys.argv) != 2 or not re.fullmatch(r"[a-z][a-z0-9]*", sys.argv[1]):
        sys.exit("Pemakaian: python rename.py <username>   (huruf kecil/angka, mis. ifs18005)")
    username = sys.argv[1]
    root = os.path.dirname(os.path.abspath(__file__))

    skip = {".git", "target", "node_modules", ".idea", ".vaadin"}
    for base, dirs, files in os.walk(root):
        dirs[:] = [d for d in dirs if d not in skip]
        for name in files:
            if name == "rename.py" or name.endswith(".png"):
                continue
            ext = os.path.splitext(name)[1]
            if ext not in TEXT_EXT and name not in {"Jenkinsfile", ".env", ".gitignore"}:
                continue
            path = os.path.join(base, name)
            try:
                with open(path, encoding="utf-8") as f:
                    text = f.read()
            except UnicodeDecodeError:
                continue
            if PLACEHOLDER in text:
                with open(path, "w", encoding="utf-8", newline="") as f:
                    f.write(text.replace(PLACEHOLDER, username))

    # rename folder package (dari yang terdalam)
    for base, dirs, _ in os.walk(root, topdown=False):
        for d in dirs:
            if PLACEHOLDER in d:
                os.rename(os.path.join(base, d), os.path.join(base, d.replace(PLACEHOLDER, username)))

    print(f"Selesai. Username = {username}")
    parent, current = os.path.split(root)
    if PLACEHOLDER in current:
        print(f"Ganti juga nama folder proyek menjadi: {current.replace(PLACEHOLDER, username)}")


if __name__ == "__main__":
    main()
