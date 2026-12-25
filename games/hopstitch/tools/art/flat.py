"""The knitted pictures: the stitch every model wears, the ground of each blanket, and the game's name."""
import numpy as np
from PIL import Image
import yarn
from shapes import rgb

WIDE = 32  # stitches: four hops, and then it repeats
ROWS = ['grass', 'grass-2', 'road', 'stream', 'zip', 'needles', 'cushion', 'rug']  # from the top; a test compares them with the game's

# For each blanket: two greens (or what stands for them) with their pattern colours, the road and its line, the stream and
# its ripple, the zip's tape, the needles' row, the cushion, and the rug a nest stands on.
LOOKS = {
    'meadow': dict(grass=('#8CC867', '#79B858', '#FBF1DE'), grass2=('#9AD274', '#86C364', '#F7B1C8'), road=('#A48FA6', '#94809A', '#FBF1DE'), stream=('#58B7DD', '#7CCBEA', '#D9F3FB'),
                   zip=('#7C6BA8', '#6B5B96'), needles=('#C7DD84', '#A9C76B'), cushion=('#D9708A', '#C65C78'), rug=('#F6C445', '#DE5148')),
    'harvest': dict(grass=('#E3B04B', '#D49E3B', '#B5532C'), grass2=('#EBBE5F', '#DDAA48', '#FBF1DE'), road=('#8F6B5C', '#7F5D50', '#F6D47A'), stream=('#3E9A98', '#5AB3AD', '#C7EBDD'),
                    zip=('#6E4A6B', '#5E3D5C'), needles=('#EFD48A', '#D9B864'), cushion=('#A9433F', '#943733'), rug=('#7FA650', '#FBF1DE')),
    'snowdrift': dict(grass=('#EDF4FB', '#DCE8F5', '#7FA9D8'), grass2=('#F7FAFE', '#E4EEF8', '#EE9C98'), road=('#8F8BA8', '#7F7B99', '#F7FAFE'), stream=('#2F78B7', '#4C92CB', '#B9DDF5'),
                      zip=('#B8434C', '#A23740'), needles=('#BFD6EE', '#A5C2E2'), cushion=('#5B77B0', '#4C679F'), rug=('#DE5148', '#FBF1DE')),
    'moonlight': dict(grass=('#4C5FA0', '#435592', '#8E9FDB'), grass2=('#5469AC', '#495C9C', '#F2D98A'), road=('#383560', '#302D55', '#F2D98A'), stream=('#2A9BA6', '#3FB3B8', '#B4F0E2'),
                      zip=('#8A4F9E', '#78418C'), needles=('#6E7FC4', '#6071B5'), cushion=('#B2557F', '#9E476F'), rug=('#F2D98A', '#8A4F9E')),
    'clouds': dict(grass=('#F9D3E0', '#F3C2D3', '#FFFFFF'), grass2=('#FCE0E8', '#F6CEDB', '#9FD8E8'), road=('#B9A2DE', '#AA92D2', '#FFF1A8'), stream=('#86D3E6', '#A3E0EE', '#FFFFFF'),
                   zip=('#F29A7A', '#E48767'), needles=('#FBE8B0', '#F2D88E'), cushion=('#EE8FA8', '#E17B97'), rug=('#8FD9A8', '#FFFFFF')),
}

# Charts, one letter a stitch: a is the main colour, b the second and c the third. They repeat across.
GRASS = {
    'meadow': ('aaaaaaaa abaaabaa aaaaaaaa aaabaaab aaaaaaaa abaaabaa aaaaaaaa aaabaaab',
               'aaaaaaaa aaacaaaa aaccacaa aaacaaaa aaabaaaa aabbbaaa aaabaaaa aaaaaaaa'),
    'harvest': ('aaaaaaaa abbaabba aaaaaaaa baabbaab aaaaaaaa abbaabba aaaaaaaa baabbaab',
                'aaaaaaaa aaabaaab aabababa abaaabaa aaaaaaaa acacacac aaaaaaaa aaaaaaaa'),
    'snowdrift': ('aaaaaaaa aaaabaaa aaaaaaaa abaaaaaa aaaaaaaa aaaaabaa aaaaaaaa aabaaaaa',
                  'aaacaaaa acacacaa aacccaaa cccacccb aacccaaa acacacaa aaacaaaa aaaaaaaa'),
    'moonlight': ('aaaaaaaa aabaaaaa aaaaaaaa aaaaaaba aaaaaaaa baaaaaaa aaaaaaaa aaaabaaa',
                  'aaaaaaaa aaaabaaa aacaaaaa acccaaba aacaaaaa aaaaabaa abaaaaaa aaaaaaaa'),
    'clouds': ('aaaaaaaa aabbbaaa abbbbbaa aaaaaaaa aaaaaaaa baaaaabb baaaabbb aaaaaaaa',
               'aaaaaaaa acaacaaa acccccaa aacccaaa aaacaaaa aaaaaaaa aabaaaba aaaaaaaa'),
}
ROAD = 'bbbbbbbb aaaaaaaa aaaaaaaa ccccaaaa ccccaaaa aaaaaaaa aaaaaaaa bbbbbbbb'
STREAM = 'bbbbaaaa aabbbbaa aaaaaaaa aaaaaccc abbbaaaa aaaaaaaa cccaaabb aaabbbba'
ZIP = 'bbbbbbbb aaaaaaaa abababab aaaaaaaa aaaaaaaa abababab aaaaaaaa bbbbbbbb'
NEEDLES = 'bbbbbbbb baaaaaab baaaaaab baaaaaab baaaaaab baaaaaab baaaaaab bbbbbbbb'
CUSHION = 'baaaaaab abaaaaba aabaabaa aaabbaaa aaabbaaa aabaabaa abaaaaba baaaaaab'
RUG = 'bbbbbbbb aaaaaaaa abaabaab bbbbbbbb bbbbbbbb abaabaab aaaaaaaa bbbbbbbb'


def chart(text, *colors):
    paint = {k: rgb(c) for k, c in zip('abc', colors)}
    rows = [[paint[k] for k in row] for row in text.split()]
    return np.tile(np.array(rows), (1, WIDE // len(rows[0]), 1))


def save(img, path, **how):
    Image.fromarray((np.clip(img, 0, 1) * 255 + 0.5).astype(np.uint8)).save(path, **({'quality': 90, 'method': 6} | how))
    print(path.name, path.stat().st_size // 1024, 'KB')


def ground(zone):
    def paint(out):
        k = LOOKS[zone]
        soft = lambda name: [k[name][0], '#' + ''.join('%02x' % round(255 * v) for v in rgb(k[name][0]) * 0.45 + rgb(k[name][1]) * 0.55), k[name][2]]
        a, b = GRASS[zone]
        strips = [
            yarn.knit(chart(a, *soft('grass')), seed=1), yarn.knit(chart(b, *k['grass2']), seed=2),
            yarn.garter(chart(ROAD, *k['road']), seed=3), yarn.knit(chart(STREAM, *k['stream']), seed=4, turned=True),
            yarn.garter(chart(ZIP, *k['zip']), seed=5), yarn.knit(chart(NEEDLES, *k['needles']), seed=6),
            yarn.garter(chart(CUSHION, *k['cushion']), seed=7), yarn.knit(chart(RUG, *k['rug']), seed=8),
        ]
        save(np.concatenate(strips), out / f'ground-{zone}.webp')
    return paint


def stitch(out):
    """Plain light on white wool, for multiplying with a colour. Half as bright, so that the highlights fit."""
    light = yarn.shaded(8, 8, seed=9)[0]
    save(np.repeat(yarn.smaller(light, 32) * 0.72, 3, 2), out / 'knit.webp', quality=92)


# The name, a stitch to a letter's square.
LETTERS = {
    'H': 'XX..XX XX..XX XX..XX XXXXXX XXXXXX XX..XX XX..XX XX..XX', 'o': '...... ...... .XXXX. XX..XX XX..XX XX..XX XX..XX .XXXX.',
    'p': '...... ...... XXXXX. XX..XX XX..XX XXXXX. XX.... XX....', 's': '...... ...... .XXXXX XX.... .XXXX. ....XX ....XX XXXXX.',
    't': '.XX.. .XX.. XXXXX .XX.. .XX.. .XX.. .XX.. ..XXX', 'i': 'XX XX .. XX XX XX XX XX', 'c': '..... ..... .XXXX XX... XX... XX... XX... .XXXX',
    'h': 'XX.... XX.... XXXXX. XX..XX XX..XX XX..XX XX..XX XX..XX',
}


def logo(out):
    """The name as a knitted band with a border, see-through round its edge."""
    colors = ['#DE5148', '#F6C445', '#3C9C95', '#EE8A3C', '#8E6BC1']
    cols = [[None] * 8]
    for k, letter in enumerate('Hopstitch'):
        rows = LETTERS[letter].split()
        for x in range(len(rows[0])):
            cols.append([colors[k % 5] if rows[y][x] == 'X' else None for y in range(8)])
        cols.append([None] * 8)
    art = np.array([[rgb(c or '#FBF1DE') for c in col] for col in cols]).transpose(1, 0, 2)
    w = art.shape[1] + 6
    full = np.tile(rgb('#FBF1DE'), (16, w, 1))
    full[4:12, 3:-3] = art
    for y in (1, 14):
        full[y, ::2] = rgb('#DE5148')
    for y in (0, 15):
        full[y] = rgb('#DE5148')
    px = 16
    img = yarn.knit(full, px, seed=11)
    h, W = img.shape[:2]
    y, x = np.mgrid[0:h, 0:W]
    d = np.hypot(np.maximum(np.maximum(20 - x, x - (W - 21)), 0), np.maximum(np.maximum(20 - y, y - (h - 21)), 0))
    alpha = np.clip(20.5 - d, 0, 1)
    save(np.dstack([img, alpha]), out / 'logo.webp')


PICTURES = {'knit': stitch, 'logo': logo} | {f'ground-{z}': ground(z) for z in LOOKS}
