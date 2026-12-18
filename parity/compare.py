#!/usr/bin/env python3
"""Diff two parity capture directories. Exit code 1 if any case differs.

Usage: parity/compare.py parity/baseline parity/java21
"""
import json
import os
import sys


def main(before_dir, after_dir):
    names = sorted(set(os.listdir(before_dir)) | set(os.listdir(after_dir)))
    mismatches = []
    for name in names:
        a = os.path.join(before_dir, name)
        b = os.path.join(after_dir, name)
        if not (os.path.exists(a) and os.path.exists(b)):
            mismatches.append((name, "missing on one side"))
            continue
        if json.load(open(a)) != json.load(open(b)):
            mismatches.append((name, "response differs"))
    print("compared %d cases, %d mismatches" % (len(names), len(mismatches)))
    for name, why in mismatches:
        print("  MISMATCH %s: %s" % (name, why))
    return 1 if mismatches else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1], sys.argv[2]))
