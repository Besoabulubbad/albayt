# البيت v10 board: automatic checks. Every phone on the board, in light and dark, at three widths and three text sizes.
# Usage: python3 tests/run.py [path/to/board/index.html] [quick]   -> findings.json beside this file, and a printed summary.
# Needs Python 3 with Playwright and its Chromium. A phone with class "keep" is checked at its own size (the frames of sizes, Z1 to Z10).
import json, sys, os, collections
from playwright.sync_api import sync_playwright
HERE = os.path.dirname(os.path.abspath(__file__))
ARGS = [a for a in sys.argv[1:] if a != 'quick']
BOARD = 'file://' + os.path.abspath(ARGS[0] if ARGS else os.path.join(HERE, '..', 'index.html'))      # python3 tests/run.py [path/to/board/index.html] [quick]
WIDTHS = [320, 360, 412, 560]; SCALES = [1, 1.3, 2]
if 'quick' in sys.argv: WIDTHS, SCALES = [360], [1]
JS = r'''
(cfg) => {
  const out = [];
  const add = (ph, kind, what, extra) => out.push({code: ph.closest('figure').dataset.code, theme: ph.classList.contains('D') ? 'D' : 'L', kind, what, ...(extra || {})});
  const lum = c => { const f = v => { v /= 255; return v <= 0.03928 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4) }; return 0.2126 * f(c[0]) + 0.7152 * f(c[1]) + 0.0722 * f(c[2]) };
  const parse = s => { const m = s.match(/rgba?\(([^)]+)\)/); if (!m) return null; const p = m[1].split(/[,\/ ]+/).filter(Boolean).map(Number); return [p[0], p[1], p[2], p.length > 3 ? p[3] : 1] };
  const over = (fg, bg) => [0, 1, 2].map(i => fg[i] * fg[3] + bg[i] * (1 - fg[3])).concat([1]);
  const ratio = (a, b) => { const l1 = lum(a), l2 = lum(b); return (Math.max(l1, l2) + 0.05) / (Math.min(l1, l2) + 0.05) };
  const hex = c => '#' + c.slice(0, 3).map(v => Math.round(v).toString(16).padStart(2, '0')).join('').toUpperCase();
  const label = el => { let t = (el.className && el.className.baseVal !== undefined ? el.className.baseVal : el.className) || el.tagName; return String(t).slice(0, 40) };
  const txt = el => (el.textContent || '').replace(/\s+/g, ' ').trim().slice(0, 46);
  const TAP = '.ib,.vm6,.btn,.btn2,.chip,.sw,.pc,.fbar>span,.seg>span,.hrow,.hsq,.mm,.lik:not(.none):not(.own),.rq:not(.gone):not(.mhd),.hb,.mpb,.opt,.ropt,.cand,.srq,.mcell,.nav3>span,.abd>span,.bigb,.backpill,.hmoon,.rd,.na';   // a status pill is not a button; a toast's action is transient and checked by eye
  document.querySelectorAll('figure.fr.duo .duow > .ph').forEach(ph => {
    const fig = ph.closest('figure'); if (fig.closest('#assets')) return;
    const pr = ph.getBoundingClientRect(); const L = pr.left + 7, R = pr.right - 7, T = pr.top + 7, B = pr.bottom - 7;
    const isFix = ph.classList.contains('fix');
    // ---- 1. sideways: anything that leaves the screen
    const seen = new Set();
    ph.querySelectorAll('*').forEach(el => {
      if (el.closest('svg') && el.tagName !== 'svg') return;
      const r = el.getBoundingClientRect(); if (!r.width || !r.height) return;
      const cs = getComputedStyle(el); if (cs.position === 'absolute' && (el.classList.contains('scrim') || el.classList.contains('ovl'))) return;
      if (r.left < L - 1 || r.right > R + 1) {
        let p = el.parentElement, clipped = false;
        while (p && p !== ph) { const c = getComputedStyle(p); if (c.overflowX !== 'visible') { const q = p.getBoundingClientRect(); if (q.left >= L - 1 && q.right <= R + 1) clipped = true } p = p.parentElement }
        const key = label(el) + '|' + txt(el);
        if (el.closest('.hscroll')) return;
        if (!seen.has(key)) { seen.add(key); add(ph, clipped ? 'cut-sideways' : 'spills-sideways', label(el), {text: txt(el), by: Math.round(Math.max(L - r.left, r.right - R))}) }
      }
    });
    // ---- 2. a fixed screen whose content is taller than the screen (a pinned bar would be pushed out)
    if (isFix && !ph.querySelector('.scrolls') && ph.scrollHeight > ph.clientHeight + 2) add(ph, 'taller-than-screen', 'fixed screen', {by: ph.scrollHeight - ph.clientHeight});
    // ---- text rectangles
    const texts = []; const w = document.createTreeWalker(ph, NodeFilter.SHOW_TEXT);
    while (w.nextNode()) { const n = w.currentNode; if (!n.nodeValue.trim()) continue; const el = n.parentElement; if (el.closest('svg')) continue;
      const cs = getComputedStyle(el); if (cs.visibility === 'hidden' || cs.display === 'none') continue;
      const rg = document.createRange(); rg.selectNodeContents(n); const raw = [...rg.getClientRects()].filter(r => r.width > 1 && r.height > 1);
      if (!raw.length) continue;
      const clips = []; let p = el; while (p && p !== ph) { const c = getComputedStyle(p); if (c.overflowX !== 'visible' || c.overflowY !== 'visible') clips.push(p.getBoundingClientRect()); p = p.parentElement }
      clips.push({left: L, right: R, top: T, bottom: isFix ? B : 1e9});
      const vis = raw.map(r => { let a = {left: r.left, right: r.right, top: r.top, bottom: r.bottom}; for (const q of clips) { a.left = Math.max(a.left, q.left); a.right = Math.min(a.right, q.right); a.top = Math.max(a.top, q.top); a.bottom = Math.min(a.bottom, q.bottom) } a.width = a.right - a.left; a.height = a.bottom - a.top; return a }).filter(a => a.width > 1 && a.height > 1);
      const quran = /AQ/.test(cs.fontFamily) || !!el.closest('.g') || (el.classList.contains('n') && !!el.closest('.q'));   // the end mark's number is part of its verse line
      texts.push({n, el, rects: raw, vis, cs, quran}) }
    // ---- 3. text cut by a box that is not meant to scroll or clamp
    const OKCLIP = '.lvb,.ia,.vs.cpt,.page,.ovl,.sheet,.kb,.dkp,.qsq,.lv,.hsg,.np,.lsr,.hscroll,.scrolls';
    texts.forEach(t => {
      let p = t.el, hit = null;
      while (p && p !== ph) { const c = getComputedStyle(p);
        if (c.overflowX !== 'visible' || c.overflowY !== 'visible') { const q = p.getBoundingClientRect();
          for (const r of t.rects) { if (r.left < q.left - 1.5 || r.right > q.right + 1.5 || r.top < q.top - 3 || r.bottom > q.bottom + 3) { hit = p; break } } }
        if (hit) break; p = p.parentElement }
      if (hit && !hit.matches(OKCLIP) && !hit.closest('.lvb') && c_ok(hit, t.el)) add(ph, 'text-cut', label(hit), {text: txt(t.el)});
      // and by the screen itself, on a fixed screen
      if (isFix) for (const r of t.rects) { if (r.bottom > B + 2 && !t.el.closest('.page') && !t.el.closest('.lvb') && !t.el.closest('.scrolls') && !t.el.closest('.sheet')) { add(ph, 'below-the-screen', label(t.el), {text: txt(t.el)}); break } }
    });
    function c_ok(hit, el) { const c = getComputedStyle(el); return !(c.webkitLineClamp && c.webkitLineClamp !== 'none') && !(getComputedStyle(hit).webkitLineClamp && getComputedStyle(hit).webkitLineClamp !== 'none') && getComputedStyle(hit).textOverflow !== 'ellipsis' }
    // ---- 4. the verse being recited must be whole inside the wheel
    ph.querySelectorAll('.lvb .ia.c').forEach(c => { const q = c.closest('.lvb').getBoundingClientRect(), r = c.getBoundingClientRect(); if (r.top < q.top - 1 || r.bottom > q.bottom + 1) add(ph, 'recited-verse-cut', 'the wheel', {by: Math.round(Math.max(q.top - r.top, r.bottom - q.bottom))}) });
    // ---- 5. two texts on top of each other
    const seenO = new Set();
    for (let i = 0; i < texts.length; i++) for (let j = i + 1; j < texts.length; j++) {
      const a = texts[i], b = texts[j]; if (a.el.contains(b.el) || b.el.contains(a.el)) continue;
      if (a.el.closest('.toast,.backpill,.here,.fbar,.abar,.hbk,.ovl,.mp') || b.el.closest('.toast,.backpill,.here,.fbar,.abar,.hbk,.ovl,.mp')) continue;
      if (a.el.closest('.ovl') !== b.el.closest('.ovl')) continue;
      if (a.quran || b.quran) continue;                      // a Quran font's line box is far taller than its letters; verses are checked by eye
      let hit = false;
      for (const r of a.vis) { for (const s of b.vis) { const ox = Math.min(r.right, s.right) - Math.max(r.left, s.left), oy = Math.min(r.bottom, s.bottom) - Math.max(r.top, s.top); if (ox > 3 && oy > Math.min(r.height, s.height) * 0.45) { hit = true; break } } if (hit) break }
      if (hit) { const key = txt(a.el) + '|' + txt(b.el); if (!seenO.has(key)) { seenO.add(key); add(ph, 'texts-overlap', label(a.el) + ' / ' + label(b.el), {text: txt(a.el) + '  ×  ' + txt(b.el)}) } }
    }
    // ---- 5b. a text under a box that is not its own (a pill over a title, a button over a line)
    const BOX = '.livepill,.chip,.btn,.btn2,.tag,.vchip,.av,.ib,.sw,.seg,.field,.pc,.hb,.mpb,.bigb,.lvl,.rd,.anum,.hic';
    const boxes = [...ph.querySelectorAll(BOX)].filter(e => { const r = e.getBoundingClientRect(); return r.width > 0 && r.height > 0 && !e.closest('.kb') });
    const seenB = new Set();
    texts.forEach(t => { if (t.quran) return; boxes.forEach(bx => { if (bx.contains(t.el) || t.el.contains(bx)) return; if (t.el.closest('.ovl') !== bx.closest('.ovl')) return;
      if (t.el.closest('.toast,.backpill,.here,.fbar,.hbk,.mp') || bx.closest('.toast,.backpill,.here,.fbar,.hbk,.avs,.mp')) return;
      const q = bx.getBoundingClientRect();
      for (const r of t.vis) { const ox = Math.min(r.right, q.right) - Math.max(r.left, q.left), oy = Math.min(r.bottom, q.bottom) - Math.max(r.top, q.top);
        if (ox > 3 && oy > Math.min(r.height, q.height) * 0.45) { const key = label(bx) + '|' + txt(t.el); if (!seenB.has(key)) { seenB.add(key); add(ph, 'box-over-text', label(bx), {text: txt(t.el) + '  ×  ' + txt(bx)}) } break } } }) });
    // ---- 5c. a text squeezed into a sliver: three lines or more, none wider than a third of the screen
    const seenS = new Set();
    texts.forEach(t => { if (t.quran || t.el.closest('.opt,.sgi,.mcell,.dbars,.kb,.abd,.fbar')) return; const lines = {}; t.rects.forEach(r => { const k = Math.round((r.top + r.bottom) / 2 / 6); lines[k] = (lines[k] || 0) + r.width }); const nl = Object.keys(lines).length;
      if (nl >= 3 && Math.max(...Object.values(lines)) < (R - L) * 0.34) { const key = txt(t.el); if (!seenS.has(key)) { seenS.add(key); add(ph, 'squeezed', label(t.el), {text: txt(t.el), lines: nl}) } } });
    // ---- 6. a floating thing covering the pinned bars or the words it must not cover is checked by eye; here: overlays inside the screen
    ph.querySelectorAll('.toast,.fbar,.abar,.backpill').forEach(el => { const r = el.getBoundingClientRect(); if (r.left < L - 1 || r.right > R + 1 || r.top < T - 1 || r.bottom > B + 1) add(ph, 'float-leaves-screen', label(el), {text: txt(el)}) });
    // ---- 7. tap targets: 48 by 48, and two targets never share their 48
    if (cfg.tap) { const taps = [...ph.querySelectorAll(TAP)].filter(el => { const r = el.getBoundingClientRect(); return r.width > 0 && r.height > 0 && !el.closest('.kb') });
      const grown = taps.map(el => { const r = el.getBoundingClientRect(); const w = Math.max(r.width, 48), h = Math.max(r.height, 48); const cx = (r.left + r.right) / 2, cy = (r.top + r.bottom) / 2; return {el, r, x0: cx - w / 2, x1: cx + w / 2, y0: cy - h / 2, y1: cy + h / 2} });
      const seenT = new Set();
      for (let i = 0; i < grown.length; i++) for (let j = i + 1; j < grown.length; j++) { const a = grown[i], b = grown[j]; if (a.el.contains(b.el) || b.el.contains(a.el)) continue;
        if (a.el.closest('.ovl') !== b.el.closest('.ovl')) continue;
        if (a.r.width >= 48 && a.r.height >= 48 && b.r.width >= 48 && b.r.height >= 48) continue;
        const ox = Math.min(a.x1, b.x1) - Math.max(a.x0, b.x0), oy = Math.min(a.y1, b.y1) - Math.max(a.y0, b.y0);
        if (ox > 4 && oy > 4) { const key = label(a.el) + '/' + label(b.el); if (!seenT.has(key)) { seenT.add(key); add(ph, 'tap-targets-share', key, {text: txt(a.el) + ' | ' + txt(b.el), sizes: Math.round(a.r.width) + 'x' + Math.round(a.r.height) + ' , ' + Math.round(b.r.width) + 'x' + Math.round(b.r.height), by: Math.round(Math.min(ox, oy))}) } } }
    }
    // ---- 8. contrast of text on what is behind it
    if (cfg.contrast && !fig.classList.contains('later')) { const seenC = new Set();
      texts.forEach(t => { let op = 1, p = t.el; while (p && p !== ph.parentElement) { op *= parseFloat(getComputedStyle(p).opacity); p = p.parentElement }
        if (op < 0.99) return;
        let fg = parse(t.cs.color); if (!fg) return;
        let bg = null, q = t.el, grad = false;
        while (q && q !== ph.parentElement) { const c = getComputedStyle(q); if (c.backgroundImage && c.backgroundImage !== 'none') { grad = true; break }
          const b = parse(c.backgroundColor); if (b && b[3] > 0) { bg = bg ? over(bg, b) : b; if (b[3] >= 0.99) break; } q = q.parentElement }
        if (grad || !bg) return; if (bg[3] < 0.99) bg = over(bg, [255, 255, 255, 1]);
        const f2 = over(fg, bg); const ra = ratio(f2, bg); const size = parseFloat(t.cs.fontSize), bold = parseInt(t.cs.fontWeight) >= 700;
        const need = (size >= 24 || (bold && size >= 18.66)) ? 3 : 4.5;
        if (ra < need - 0.02) { const key = hex(f2) + ' on ' + hex(bg); if (!seenC.has(key)) { seenC.add(key); add(ph, 'contrast', key, {ratio: Math.round(ra * 100) / 100, need, text: txt(t.el), size: Math.round(size * 10) / 10, cls: label(t.el)}) } } }) }
  });
  return out;
}
'''
def run():
    allf = []
    with sync_playwright() as p:
        b = p.chromium.launch()
        for w in WIDTHS:
            for ts in SCALES:
                pg = b.new_page(viewport={'width': 1600, 'height': 1000})
                pg.goto(BOARD); pg.add_style_tag(content='*{animation:none!important}.ph.tab{zoom:1!important}.fr.duo .duow>.ph:not(.keep){--pw:%dpx;--ts:%s}' % (w + 14, ts))
                if ts >= 1.3: pg.evaluate("document.querySelectorAll('.fr.duo .duow>.ph:not(.keep)').forEach(p=>p.classList.add('mid'))")
                if ts >= 1.5: pg.evaluate("document.querySelectorAll('.fr.duo .duow>.ph:not(.keep)').forEach(p=>p.classList.add('big'))")
                pg.wait_for_timeout(700)
                res = pg.evaluate(JS, {'tap': True, 'contrast': ts == 1 and w == 360})
                for r in res: r['width'] = w; r['ts'] = ts
                allf += res; pg.close()
                print(f'width {w}, text {int(ts * 100)}%: {len(res)} findings', flush=True)
        b.close()
    json.dump(allf, open(os.path.join(HERE, 'findings.json'), 'w'), ensure_ascii=False, indent=0)
    return allf
if __name__ == '__main__':
    f = run()
    by = collections.Counter((x['kind'], x['ts']) for x in f)
    for k in sorted(by): print(k, by[k])
