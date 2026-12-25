#!/usr/bin/env python3
"""Makes the models and the knitted pictures in app/src/main/assets, and the manifest that the tests read.

    python3 tools/make_art.py [name ...]      names of models, `ground`, `knit` or `logo`; everything without any

Needs numpy and Pillow. The art is code: change art/*.py and run this, never the files it writes.
"""
import json
import sys
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path

HERE = Path(__file__).parent
sys.path.insert(0, str(HERE / 'art'))
import flat  # noqa: E402
from models import LENGTHS, MODELS, OFF_THE_GROUND  # noqa: E402

APP = HERE.parent / 'app/src'
MOST_TRIANGLES = 1500


def model(name):
    m = MODELS[name]()
    (APP / 'main/assets/models' / f'{name}.glb').write_bytes(m.glb(ground=name not in OFF_THE_GROUND))
    return name, len(m)


def picture(name):
    flat.PICTURES[name](APP / 'main/assets/art')


def main(names):
    for folder in ('main/assets/models', 'main/assets/art', 'test/resources'):
        (APP / folder).mkdir(parents=True, exist_ok=True)
    with ProcessPoolExecutor() as pool:
        pictures = pool.map(picture, [n for n in flat.PICTURES if not names or n in names or n.split('-')[0] in names])
        sizes = dict(pool.map(model, [n for n in MODELS if not names or n in names]))
        list(pictures)
    if sizes:
        print(' '.join(f'{k}:{v}' for k, v in sizes.items()))
        assert max(sizes.values()) <= MOST_TRIANGLES, 'too many triangles'
    if not names:
        manifest = APP / 'test/resources/manifest.json'
        manifest.write_text(json.dumps({'lengths': LENGTHS, 'triangles': sizes}, indent=1) + '\n')


if __name__ == '__main__':
    main(sys.argv[1:])
