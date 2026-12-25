"""python preview.py <module> <NAME> : a contact sheet, for looking at while drawing."""
import sys
from PIL import Image
import numpy as np
def sheet(arts, cols, scale=5, bg=(120, 168, 92)):
    w = max(a.w for a in arts); h = max(a.h for a in arts); rows = -(-len(arts) // cols)
    out = np.zeros((rows * h, cols * w, 3), np.uint8); out[:] = bg
    for i, a in enumerate(arts):
        y, x = i // cols * h, i % cols * w; k = a.a[..., 3:] / 255
        out[y:y + a.h, x:x + a.w] = out[y:y + a.h, x:x + a.w] * (1 - k) + a.a[..., :3] * k
    return Image.fromarray(out).resize((cols * w * scale, rows * h * scale), 0)
