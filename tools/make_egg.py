#!/usr/bin/env python3

import json
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import render_model

BACKGROUND = (40, 44, 52)
SIZE = 16
RENDER_SIZE = 480
RENDER_SCALE = 9.0
FACE_BOX = (11, 12)
EGG_ROWS = {
    0: (6, 9), 1: (5, 10), 2: (4, 11), 3: (3, 12), 4: (3, 12), 5: (2, 13), 6: (2, 13),
    7: (2, 13), 8: (2, 13), 9: (2, 13), 10: (3, 12), 11: (3, 12), 12: (4, 11), 13: (5, 10),
}
ROW_OFFSET = 1


def front_view(model, texture, yaw):
    image = np.asarray(render_model.render(model, texture, yaw, 0, RENDER_SCALE, (RENDER_SIZE, RENDER_SIZE)).convert("RGB")).astype(int)
    mask = np.any(image != np.array(BACKGROUND), axis=2)
    ys, xs = np.nonzero(mask)
    crop = image[ys.min():ys.max() + 1, xs.min():xs.max() + 1]
    crop_mask = mask[ys.min():ys.max() + 1, xs.min():xs.max() + 1]
    return crop, crop_mask


def shrink(crop, mask, box):
    height, width = mask.shape
    factor = min(box[0] / width, box[1] / height)
    target_w = max(1, round(width * factor))
    target_h = max(1, round(height * factor))
    rgba = np.zeros((height, width, 4), np.uint8)
    rgba[..., :3] = crop
    rgba[..., 3] = mask * 255
    small = Image.fromarray(rgba).resize((target_w, target_h), Image.BOX)
    return np.asarray(small).astype(int)


def dominant(crop, mask):
    pixels = crop[mask]
    quantised = (pixels // 24) * 24
    values, counts = np.unique(quantised, axis=0, return_counts=True)
    order = np.argsort(-counts)
    return values[order[0]] + 12, values[order[min(1, len(order) - 1)]] + 12


def build(model, texture, yaw):
    crop, mask = front_view(model, texture, yaw)
    base, accent = dominant(crop, mask)
    base = (np.array(base) * 0.35 + 255 * 0.65).astype(int)
    egg = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    pixels = egg.load()
    for row, (left, right) in EGG_ROWS.items():
        for x in range(left, right + 1):
            y = row + ROW_OFFSET
            t = (x - left) / max(1, right - left)
            shade = 0.78 + 0.3 * (1 - t) - 0.18 * (row / 13)
            color = tuple(int(max(0, min(255, c * shade))) for c in base)
            pixels[x, y] = color + (255,)
    small = shrink(crop, mask, FACE_BOX)
    offset_x = (SIZE - small.shape[1]) // 2
    offset_y = ROW_OFFSET + 1 + (FACE_BOX[1] - small.shape[0]) // 2 + 1
    for y in range(small.shape[0]):
        for x in range(small.shape[1]):
            if small[y, x, 3] > 128:
                px, py = offset_x + x, offset_y + y
                if 0 <= px < SIZE and 0 <= py < SIZE and pixels[px, py][3] > 0:
                    pixels[px, py] = tuple(int(v) for v in small[y, x, :3]) + (255,)
    solid = {(x, y) for y in range(small.shape[0]) for x in range(small.shape[1]) if small[y, x, 3] > 128}
    for (x, y) in solid:
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            if (x + dx, y + dy) not in solid:
                px, py = offset_x + x + dx, offset_y + y + dy
                if 0 <= px < SIZE and 0 <= py < SIZE and pixels[px, py][3] > 0:
                    pixels[px, py] = tuple(int(c * 0.35) for c in base) + (255,)
    outline = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    out = outline.load()
    for y in range(SIZE):
        for x in range(SIZE):
            if pixels[x, y][3] == 0:
                continue
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                nx, ny = x + dx, y + dy
                if not (0 <= nx < SIZE and 0 <= ny < SIZE) or pixels[nx, ny][3] == 0:
                    out[x, y] = tuple(int(c * 0.45) for c in pixels[x, y][:3]) + (255,)
                    break
    for y in range(SIZE):
        for x in range(SIZE):
            if out[x, y][3]:
                pixels[x, y] = out[x, y]
    return egg


def main():
    models, textures, output, yaw = sys.argv[1], sys.argv[2], sys.argv[3], float(sys.argv[4])
    os.makedirs(output, exist_ok=True)
    for name in sorted(os.listdir(models)):
        creature = name[:-len(".json")]
        texture_path = os.path.join(textures, creature + ".png")
        if not name.endswith(".json") or not os.path.exists(texture_path):
            continue
        model = json.load(open(os.path.join(models, name)))
        if "elements" not in model:
            continue
        build(model, Image.open(texture_path), yaw).save(os.path.join(output, creature + "_spawn_egg.png"))


if __name__ == "__main__":
    main()
