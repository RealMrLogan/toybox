"""Draws what the tracks stand on, and the road's plastic. Needs numpy and Pillow: python3 tools/make_tables.py [names]"""
import sys
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent / 'art'))
import tables  # noqa: E402

OUT = Path(__file__).parent.parent / 'app/src/main/assets/pictures'


def make(name):
    path = OUT / (name + '.webp')
    img = getattr(tables, name)()
    img.save(path, method=6, **(dict(lossless=True, exact=True) if name == 'road' else dict(quality=84)))
    return '%s %d KB' % (path.name, path.stat().st_size // 1024)


if __name__ == '__main__':
    OUT.mkdir(parents=True, exist_ok=True)
    with ProcessPoolExecutor(3) as pool:
        for line in pool.map(make, sys.argv[1:] or [t.__name__ for t in tables.TABLES] + ['road']):
            print(line)
