import json
import math
import sys

import numpy as np
from PIL import Image

FACE_NORMALS = {'north': (0, 0, -1), 'south': (0, 0, 1), 'west': (-1, 0, 0), 'east': (1, 0, 0), 'up': (0, 1, 0), 'down': (0, -1, 0)}
SHADE = {'up': 1.0, 'down': 0.5, 'north': 0.8, 'south': 0.8, 'west': 0.6, 'east': 0.6}


def face_corners(name, f, t):
    x0, y0, z0 = f
    x1, y1, z1 = t
    if name == 'north':
        return [(x1, y1, z0), (x0, y1, z0), (x0, y0, z0), (x1, y0, z0)]
    if name == 'south':
        return [(x0, y1, z1), (x1, y1, z1), (x1, y0, z1), (x0, y0, z1)]
    if name == 'west':
        return [(x0, y1, z0), (x0, y1, z1), (x0, y0, z1), (x0, y0, z0)]
    if name == 'east':
        return [(x1, y1, z1), (x1, y1, z0), (x1, y0, z0), (x1, y0, z1)]
    if name == 'up':
        return [(x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)]
    if name == 'down':
        return [(x0, y0, z1), (x1, y0, z1), (x1, y0, z0), (x0, y0, z0)]
    raise ValueError(name)


def element_rotation(element):
    rotation = element.get('rotation')
    if not rotation:
        return np.eye(3), np.zeros(3)
    angle = math.radians(rotation['angle'])
    c, s = math.cos(angle), math.sin(angle)
    matrices = {
        'x': [[1, 0, 0], [0, c, -s], [0, s, c]],
        'y': [[c, 0, s], [0, 1, 0], [-s, 0, c]],
        'z': [[c, -s, 0], [s, c, 0], [0, 0, 1]],
    }
    return np.array(matrices[rotation['axis']]), np.array(rotation['origin'], float)


def face_shade(normal):
    vertical = SHADE['up'] if normal[1] > 0 else SHADE['down']
    return SHADE['east'] * normal[0] ** 2 + vertical * normal[1] ** 2 + SHADE['north'] * normal[2] ** 2


def render(model, texture, yaw, pitch, scale, size=(640, 640)):
    tex = np.asarray(texture.convert('RGBA')).astype(float)
    th, tw = tex.shape[:2]
    W, H = size
    img = np.zeros((H, W, 4))
    img[..., :3] = (40, 44, 52)
    img[..., 3] = 255
    zbuf = np.full((H, W), -1e9)
    cy, sy = math.cos(math.radians(yaw)), math.sin(math.radians(yaw))
    cp, sp = math.cos(math.radians(pitch)), math.sin(math.radians(pitch))
    camera = np.array([[1, 0, 0], [0, cp, -sp], [0, sp, cp]]) @ np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])

    for el in model['elements']:
        turn, origin = element_rotation(el)
        for name, face in el.get('faces', {}).items():
            normal = turn @ np.array(FACE_NORMALS[name], float)
            if (camera @ normal)[2] <= 1e-6:
                continue
            u0, v0, u1, v1 = face['uv']
            corners = [camera @ (turn @ (np.array(c, float) - origin) + origin - 8) for c in face_corners(name, el['from'], el['to'])]
            a, b, d = corners[0], corners[1], corners[3]
            across = int(max(np.linalg.norm(b - a) * scale, abs(u1 - u0) * tw / 16) * 1.5) + 2
            down = int(max(np.linalg.norm(d - a) * scale, abs(v1 - v0) * th / 16) * 1.5) + 2
            S, T = np.meshgrid((np.arange(across) + 0.5) / across, (np.arange(down) + 0.5) / down)
            P = a + S[..., None] * (b - a) + T[..., None] * (d - a)
            tx = np.clip(((u0 + (u1 - u0) * S) / 16 * tw).astype(int), 0, tw - 1)
            ty = np.clip(((v0 + (v1 - v0) * T) / 16 * th).astype(int), 0, th - 1)
            col = tex[ty, tx]
            X = (W / 2 + P[..., 0] * scale).astype(int)
            Y = (H / 2 - P[..., 1] * scale).astype(int)
            depth = P[..., 2]
            ok = (col[..., 3] > 0) & (X >= 0) & (X < W) & (Y >= 0) & (Y < H)
            X, Y, depth, col = X[ok], Y[ok], depth[ok], col[ok][:, :3]
            order = np.argsort(depth)
            X, Y, depth, col = X[order], Y[order], depth[order], col[order]
            nearer = depth > zbuf[Y, X]
            X, Y, depth, col = X[nearer], Y[nearer], depth[nearer], col[nearer]
            zbuf[Y, X] = depth
            img[Y, X, :3] = col * (1.0 if el.get('light_emission') else face_shade(normal))
    return Image.fromarray(img.astype(np.uint8))


def main():
    model = json.load(open(sys.argv[1]))
    texture = Image.open(sys.argv[2])
    views = [(30, 20, 14), (180, 10, 14), (90, 10, 14), (0, 10, 14)]
    if len(sys.argv) > 4:
        vals = [float(v) for v in sys.argv[4:]]
        views = [tuple(vals[i:i + 3]) for i in range(0, len(vals), 3)]
    tiles = [render(model, texture, *v) for v in views]
    W, H = tiles[0].size
    sheet = Image.new('RGB', (W * len(tiles), H))
    for i, t in enumerate(tiles):
        sheet.paste(t, (i * W, 0))
    sheet.save(sys.argv[3])


if __name__ == '__main__':
    main()
