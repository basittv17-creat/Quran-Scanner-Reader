#!/usr/bin/env python3
"""Read the signer certificate SHA-256 from successfully verified apksigner output."""
import re
import sys
from pathlib import Path


def fingerprint(text):
    signers = re.findall(r'(?m)^Signer #(\d+) certificate SHA-256 digest:\s*([0-9A-Fa-f:]+)\s*$', text)
    if len(signers) != 1 or signers[0][0] != '1':
        raise ValueError('Expected exactly one APK signer certificate')
    result = signers[0][1].replace(':', '').lower()
    if not re.fullmatch(r'[0-9a-f]{64}', result):
        raise ValueError('Invalid SHA-256 signer digest')
    return result


if __name__ == '__main__':
    print(fingerprint(Path(sys.argv[1]).read_text()))
