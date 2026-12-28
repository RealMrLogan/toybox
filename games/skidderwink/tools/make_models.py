"""Makes the models in app/src/main/assets/models, and the manifest that the tests read. Needs numpy.

    python3 tools/make_models.py [name ...]      everything without any names

The art is code: change art/models.py and run this, never the files it writes.
"""
import json
import sys
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path

HERE = Path(__file__).parent
sys.path.insert(0, str(HERE / 'art'))
from models import MANY, MODELS  # noqa: E402

APP = HERE.parent / 'app/src'
FLYING = {'pointer', 'puff', 'spark', 'lamp', 'pillar'}  # nothing under them darkens them


def make(name):
    m = MODELS[name]()
    (APP / 'main/assets/models' / f'{name}.glb').write_bytes(m.glb(ground=name not in FLYING))
    p = m.arrays()[0]
    reach = float(((p[:, 0] ** 2 + p[:, 2] ** 2) ** 0.5).max())
    return name, {'triangles': len(m), 'reach': round(reach, 2), 'high': round(float(p[:, 1].max()), 2)}


if __name__ == '__main__':
    for d in ('main/assets/models', 'test/resources'):
        (APP / d).mkdir(parents=True, exist_ok=True)
    names = sys.argv[1:] or list(MODELS)
    with ProcessPoolExecutor() as pool:
        made = dict(pool.map(make, names))
    print(' '.join(f"{k}:{v['triangles']}" for k, v in made.items()))
    for k, v in made.items():
        assert v['triangles'] <= (280 if k in MANY else 2200), f'{k} has too many triangles'
    path = APP / 'test/resources/manifest.json'
    old = json.loads(path.read_text()) if path.exists() and sys.argv[1:] else {}
    path.write_text(json.dumps(old | made, indent=1) + '\n')
