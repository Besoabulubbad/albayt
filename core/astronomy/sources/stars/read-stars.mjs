// Reads the naked-eye stars out of NASA's map of the catalogue stars (SOURCES.md says which file, and how to run this).
//   node read-stars.mjs <the map as raw floats: green, blue, red planes, 8192 by 4096> <stars.tsv>
import fs from 'node:fs';

const W = 8192, H = 4096, N = W * H, PX = 360 / W, RAD = Math.PI / 180;
const bytes = fs.readFileSync(process.argv[2]);
const all = new Float32Array(bytes.buffer, bytes.byteOffset, bytes.length / 4);
const green = all.subarray(0, N), blue = all.subarray(N, 2 * N), red = all.subarray(2 * N, 3 * N);
const light = new Float32Array(N);
for (let i = 0; i < N; i++) light[i] = 0.2126 * red[i] + 0.7152 * green[i] + 0.0722 * blue[i];

const declination = (row) => 90 - (row + 0.5) * PX;
const narrowing = (row) => Math.cos(declination(row) * RAD); // a pixel is this much narrower away from the equator
const column = (x) => (x + W) % W;

// The map cuts a bright star's middle off at white. Softened a little, each star has one highest point.
let soft = light;
for (let pass = 0; pass < 2; pass++) {
    const next = new Float32Array(N);
    for (let y = 1; y < H - 1; y++) {
        const step = Math.max(1, Math.min(200, Math.round(1 / narrowing(y))));
        for (let x = 0; x < W; x++) {
            const at = y * W + x, a = y * W + column(x - step), b = y * W + column(x + step);
            next[at] = (4 * soft[at] + 2 * (soft[a] + soft[b] + soft[at - W] + soft[at + W]) +
                soft[a - W] + soft[b - W] + soft[a + W] + soft[b + W]) / 16;
        }
    }
    soft = next;
}

const peaks = [];
for (let y = 2; y < H - 2; y++) {
    const reach = Math.min(400, Math.ceil(2 / narrowing(y)));
    for (let x = 0; x < W; x++) {
        const value = soft[y * W + x];
        if (value < 0.006) continue;
        let highest = true;
        for (let dy = -2; dy <= 2 && highest; dy++) {
            for (let dx = -reach; dx <= reach; dx++) {
                if (!dx && !dy) continue;
                const other = soft[(y + dy) * W + column(x + dx)];
                if (other > value || (other === value && (dy < 0 || (dy === 0 && dx < 0)))) { highest = false; break; }
            }
        }
        if (highest) peaks.push([x, y]);
    }
}

// Each star is the light within four pixels of its peak that is nearer to it than to another star's.
const rows = new Map();
peaks.forEach(([, y], k) => {
    for (let c = -1; c <= 1; c++) {
        const row = (y >> 4) + c;
        if (!rows.has(row)) rows.set(row, []);
        rows.get(row).push(k);
    }
});
const stars = peaks.map(([x, y], k) => {
    const narrow = narrowing(y);
    const apart = (q) => { const d = Math.abs(peaks[q][0] - x); return Math.min(d, W - d) * narrow; };
    const near = rows.get(y >> 4).filter((q) => q !== k && apart(q) < 9 && Math.abs(peaks[q][1] - y) < 9);
    const reach = Math.min(1500, Math.ceil(4 / narrow));
    let sum = 0, across = 0, down = 0, g = 0, b = 0;
    for (let dy = -4; dy <= 4; dy++) {
        const row = y + dy;
        if (row < 0 || row >= H) continue;
        const c = narrowing(row);
        for (let dx = -reach; dx <= reach; dx++) {
            const from = (dx * c) ** 2 + dy * dy;
            if (from > 16.5) continue;
            const theirs = near.some((q) => {
                let d = peaks[q][0] - x - dx;
                d -= Math.round(d / W) * W;
                return (d * c) ** 2 + (peaks[q][1] - row) ** 2 < from;
            });
            if (theirs) continue;
            const at = row * W + column(x + dx), v = light[at] * c;
            sum += v; across += v * dx; down += v * dy;
            if (light[at] < 0.95) { g += green[at] * c; b += blue[at] * c; }
        }
    }
    // The map begins at 0h in its middle, and right ascension grows to the left.
    const ascension = (((180 - (x + across / sum + 0.5) * PX) % 360) + 360) % 360;
    return [ascension, 90 - (y + down / sum + 0.5) * PX, -2.5 * Math.log10(sum), b / g];
});

// From the light summed on the map to the brightness astronomers give, by forty stars whose brightness is well known.
const SCALE = [[-3.85, -0.6], [-3.74, 0], [-3.65, 0.2], [-3.55, 0.5], [-3.36, 0.76], [-3.16, 1], [-3.01, 1.25],
    [-2.91, 1.35], [-2.79, 1.5], [-2.69, 1.7], [-2.6, 1.95], [-2.49, 2.1], [-2.3, 2.45], [-2.04, 3], [-1.85, 3.3],
    [-1.71, 3.7], [-1.59, 4], [-1.34, 4.35], [-0.82, 5], [-0.3, 5.47], [0.39, 6]];
const magnitude = (sum) => {
    const i = Math.max(1, SCALE.findIndex(([x]) => x >= sum));
    const [[x0, y0], [x1, y1]] = [SCALE[i - 1], SCALE[i]];
    return Math.max(SCALE[0][1], y0 + (y1 - y0) * (sum - x0) / (x1 - x0));
};
const FAINTEST = 5.5;
const kept = stars.filter((s) => s[2] < SCALE.at(-1)[0]).map(([a, d, sum, b]) => [a, d, magnitude(sum), b])
    .filter((s) => s[2] <= FAINTEST).sort((p, q) => p[2] - q[2] || p[0] - q[0]);
const warmth = (blueToGreen) => Math.round(9 * Math.min(1, Math.max(0, (1 - blueToGreen) / 0.5)));
fs.writeFileSync(process.argv[3], [
    '# The stars the eye sees, brightest first, read from NASA\'s star map (sources/stars/SOURCES.md).',
    '# right ascension and declination in degrees (2000), brightness as a magnitude, warmth of the colour 0 to 9',
    ...kept.map(([a, d, m, b]) => [a.toFixed(2), d.toFixed(2), (m + 0).toFixed(1), warmth(b)].join('\t')),
].join('\n') + '\n');
console.log(`${kept.length} stars`);
