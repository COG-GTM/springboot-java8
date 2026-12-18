#!/usr/bin/env python3
"""Diff two parity capture directories field by field.

Differences listed in parity/accepted-differences.json (each with a reason) are reported but
tolerated; any other difference fails with exit code 1.

Usage: parity/compare.py parity/baseline parity/java21
"""
import json
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
MISSING = "<missing>"


def diff(a, b, path=""):
    if isinstance(a, dict) and isinstance(b, dict):
        out = []
        for k in sorted(set(a) | set(b)):
            out += diff(a.get(k, MISSING), b.get(k, MISSING), path + "." + k if path else k)
        return out
    if isinstance(a, list) and isinstance(b, list) and len(a) == len(b):
        out = []
        for i, (x, y) in enumerate(zip(a, b)):
            out += diff(x, y, "%s[%d]" % (path, i))
        return out
    return [] if type(a) is type(b) and a == b else [(path, a, b)]


def accepted(rules, case, response, field, before, after):
    for rule in rules:
        if rule["field"] != field or (rule["cases"] != "*" and case not in rule["cases"]):
            continue
        if "from" in rule and (rule["from"], rule["to"]) != (before, after):
            continue
        if "mediaType" in rule and response.get("mediaType") != rule["mediaType"]:
            continue
        if rule.get("requireValue") and not (isinstance(after, str) and after and after != MISSING):
            continue
        return rule
    return None


def main(before_dir, after_dir):
    rules = json.load(open(os.path.join(HERE, "accepted-differences.json")))
    names = sorted(set(os.listdir(before_dir)) | set(os.listdir(after_dir)))
    identical, accepted_cases, unexplained = 0, [], []
    for name in names:
        a, b = os.path.join(before_dir, name), os.path.join(after_dir, name)
        if not (os.path.exists(a) and os.path.exists(b)):
            unexplained.append((name, "missing on one side"))
            continue
        after_doc = json.load(open(b))
        diffs = diff(json.load(open(a)), after_doc)
        if not diffs:
            identical += 1
            continue
        open_diffs = [d for d in diffs if not accepted(rules, name, after_doc.get("response", {}), *d)]
        if open_diffs:
            unexplained += [(name, "%s: %r -> %r" % d) for d in open_diffs]
        else:
            accepted_cases.append((name, ", ".join(d[0] for d in diffs)))
    print("compared %d cases: %d identical, %d accepted differences, %d unexplained mismatches"
          % (len(names), identical, len(accepted_cases), len(unexplained)))
    for name, fields in accepted_cases:
        print("  ACCEPTED  %s (%s)" % (name, fields))
    for name, why in unexplained:
        print("  MISMATCH  %s %s" % (name, why))
    return 1 if unexplained else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1], sys.argv[2]))
