#!/usr/bin/env python3
"""Generate the oil sprites; preserve the Minecraft 26.3 bucket metal silhouette."""
from pathlib import Path
import argparse
import math
import random
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1] / "src/main/resources/assets/trading_cells/textures"
# Pixel layout derived from the vanilla water bucket in the project's 26.3 client.
# All non-liquid pixels are retained; only the five blue tones change.
BUCKET_ROWS = ('0000000000000000', '0000044444400000', '0004488aaaa44000', '0048125332218400', '0041566536351400', '0044413553144400', '004cb44444479400', '004ccccbb9779400', '004ccdcbb977b400', '004bcdcbb977b400', '0047cdcbb9779400', '0004cccbb9794000', '0004bccb99794000', '00004bcb97940000', '0000044444400000', '0000000000000000')
BUCKET_COLORS = {'0': '#00000000', '1': '#171313', '2': '#231c1a', '3': '#2d2420', '4': '#353535ff', '5': '#392d26', '6': '#594536', '7': '#727272ff', '8': '#787878ff', '9': '#969696ff', 'a': '#989898ff', 'b': '#a8a8a8ff', 'c': '#d8d8d8ff', 'd': '#ffffffff'}

def bucket():
    image = Image.new("RGBA", (16, 16))
    from PIL import ImageColor
    for y, row in enumerate(BUCKET_ROWS):
        for x, code in enumerate(row):
            image.putpixel((x, y), ImageColor.getcolor(BUCKET_COLORS[code], "RGBA"))
    return image

def noise_grid(seed, n):
    rng = random.Random(seed)
    return [[rng.random() for _ in range(n)] for _ in range(n)]

def periodic_noise(grid, x, y):
    n = len(grid)
    ix, iy = math.floor(x), math.floor(y)
    tx, ty = x - ix, y - iy
    tx, ty = tx * tx * (3 - 2 * tx), ty * ty * (3 - 2 * ty)
    a = grid[iy % n][ix % n] * (1 - tx) + grid[iy % n][(ix + 1) % n] * tx
    b = grid[(iy + 1) % n][ix % n] * (1 - tx) + grid[(iy + 1) % n][(ix + 1) % n] * tx
    return a * (1 - ty) + b * ty

def fluid(size, flowing):
    # Toroidal fields: both edges and the eighth-to-first frame transition
    # wrap naturally, without isolated stripes or checkerboard tile seams.
    broad = noise_grid(827, 4)
    detail = noise_grid(971, 8)
    image = Image.new("RGBA", (size, size * 8))
    for frame in range(8):
        angle = math.tau * frame / 8
        for y in range(size):
            for x in range(size):
                u, v = x / size, y / size
                if flowing:
                    # Advect the pattern by one periodic tile over a cycle.
                    v -= frame / 8
                    base = periodic_noise(broad, 4*u, 4*v)
                    fine = periodic_noise(detail, 8*u, 8*v)
                else:
                    dx, dy = .20*math.sin(angle), .20*math.cos(angle)
                    base = periodic_noise(broad, 4*u+dx, 4*v+dy)
                    fine = periodic_noise(detail, 8*u-dy, 8*v+dx)
                tone = round(4 * (.75*base + .25*fine)) * 4
                # Subtle warm specular mottles, not bright linear bands.
                sheen = round(max(0, base + .2*fine - .78)*18)
                image.putpixel((x, y + frame*size),
                               (15+tone+sheen, 13+tone+sheen//2, 14+tone, 255))
    return image

def reservoir_overlay():
    # Transparent surroundings let any resource pack's bedrock show through.
    image = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)
    draw.polygon([(5,3),(10,3),(10,4),(12,4),(12,6),(13,6),(13,10),
                  (11,10),(11,12),(9,12),(9,13),(5,13),(5,12),(3,12),
                  (3,9),(2,9),(2,6),(4,6),(4,4)], fill="#25201d")
    draw.polygon([(5,4),(10,4),(10,5),(12,5),(12,10),(10,10),(10,12),
                  (5,12),(5,11),(3,11),(3,6),(5,6)], fill="#100e0e")
    draw.line([(5,4),(9,4),(11,5)], fill="#080707")
    draw.line([(3,10),(5,12),(9,12),(11,10)], fill="#70503a")
    draw.line([(5,7),(8,6),(10,7)], fill="#352722")
    draw.line([(7,10),(9,10)], fill="#49352a")
    return image

def assets():
    yield ROOT / "block/oil/crude_oil_still.png", fluid(16, False)
    yield ROOT / "block/oil/crude_oil_flow.png", fluid(32, True)
    yield ROOT / "item/crude_oil_bucket.png", bucket()
    yield ROOT / "block/oil/oil_bedrock.png", reservoir_overlay()

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    for path, expected in assets():
        if args.check:
            with Image.open(path) as actual:
                if actual.size != expected.size or actual.convert("RGBA").tobytes() != expected.tobytes():
                    raise SystemExit(f"Stale oil sprite: {path}")
        else:
            expected.save(path)
    print("Oil sprites: 4 verified" if args.check else "Oil sprites: 4 generated")

if __name__ == "__main__":
    main()
