#!/bin/bash
# Says whether a picture of the Mushaf page holds a lit ayah: the band behind a recited ayah is the one large area of
# the page's highlight colour, which no other part of the reader uses. The band has no words, so a scripted drive
# cannot assert it; it takes the picture and this reads it.
#   tooling/flows/lit.sh <picture.png>     exits 0 when an ayah is lit, 1 when none is
set -euo pipefail
python3 -I - "$1" <<'READ'
import struct, sys, zlib

def pixels(path):
    data = open(path, "rb").read()
    assert data[:8] == b"\x89PNG\r\n\x1a\n", "not a PNG"
    at, chunks, head = 8, [], None
    while at < len(data):
        size, kind = struct.unpack(">I4s", data[at:at + 8])
        body = data[at + 8:at + 8 + size]
        if kind == b"IHDR": head = struct.unpack(">IIBBBBB", body)
        if kind == b"IDAT": chunks.append(body)
        at += size + 12
    width, height, depth, colour = head[0], head[1], head[2], head[3]
    assert depth == 8 and colour in (2, 6), "an 8-bit RGB or RGBA picture is expected"
    step = 4 if colour == 6 else 3
    raw = zlib.decompress(b"".join(chunks))
    row, prev, out = width * step, bytearray(width * step), []
    for y in range(height):
        f = raw[y * (row + 1)]
        line = bytearray(raw[y * (row + 1) + 1:(y + 1) * (row + 1)])
        for i in range(row):
            a = line[i - step] if i >= step else 0
            b = prev[i]
            c = prev[i - step] if i >= step else 0
            if f == 1: line[i] = (line[i] + a) & 255
            elif f == 2: line[i] = (line[i] + b) & 255
            elif f == 3: line[i] = (line[i] + (a + b) // 2) & 255
            elif f == 4:
                p = a + b - c
                pa, pb, pc = abs(p - a), abs(p - b), abs(p - c)
                line[i] = (line[i] + (a if pa <= pb and pa <= pc else b if pb <= pc else c)) & 255
        out.append(line)
        prev = line
    return width, height, step, out

width, height, step, rows = pixels(sys.argv[1])
# The band: a warm yellow, clearly more red and green than blue. On a light page it is pale; on a dark page it is
# dim. The page itself is near grey in both looks, and the dock's dot is far too small to count.
lit = 0
for y in range(0, height, 2):
    line = rows[y]
    for x in range(0, width, 2):
        r, g, b = line[x * step], line[x * step + 1], line[x * step + 2]
        if r - b >= 30 and g - b >= 20 and abs(r - g) <= 45:
            lit += 1
share = lit * 4 / (width * height)
print(f"lit share of the picture: {share:.3%}")
sys.exit(0 if share >= 0.01 else 1)
READ
