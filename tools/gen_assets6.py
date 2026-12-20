#!/usr/bin/env python3
"""Generates the CasinoCraft 2.5 assets: C-Hua, the goon who rides with Jose.

Run from the repository root: python3 tools/gen_assets6.py
"""
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
import gen_textures as g  # noqa: E402

# Black hair, dark brown eyes, warm light skin; black bomber jacket over a charcoal tee,
# gold chain, dark shades and black jeans.
C_HUA = dict(skin='e6c49c', hair='0c0c0e', eyes='2a1a10', shirt='2e2e34', jacket='141418', pants='1c1c22',
             belt='0a0a0a', necklace='e8c040', glasses='050505', shoes='f0f0f0')


def main():
    g.out('entity/boss/goon_10.png', g.make_skin(C_HUA))
    print('wrote goon_10.png')


if __name__ == '__main__':
    main()
