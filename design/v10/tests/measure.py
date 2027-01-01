# البيت v10 board: measures every app phone on the board and returns what it uses: corners, line widths, shadows,
# text styles, colours and spacing. Used by tokens_check.py. Usage as a script: python3 tests/measure.py [board.html] -> prints a summary.
import json, sys, os, collections
from playwright.sync_api import sync_playwright
HERE = os.path.dirname(os.path.abspath(__file__))

JS = r'''
() => {
  const out = [];
  const lab = el => { let t = (el.className && el.className.baseVal !== undefined ? el.className.baseVal : el.className) || el.tagName; return String(t).trim().split(/\s+/).slice(0, 3).join('.') || el.tagName.toLowerCase() };
  const SYS = ['L7', 'U6', 'T6'];
  const SKIP = '.kb,.sb,.stbar,.notch,svg,.rimg,.g,.dk,.wg,.np,.lsr,.nt,.nmedia,.qs,.scm,.w6,.clp';      // the keyboard, the status bar, drawings, pictures, desktop and system surfaces; a widget's drawing (.w6) and a clip's picture (.clp), whose sizes are parts of their own width
  document.querySelectorAll('figure.fr.duo .duow > .ph').forEach(ph => {
    const fig = ph.closest('figure'); if (fig.closest('#assets') || fig.closest('#real')) return;
    const code = fig.dataset.code, theme = ph.classList.contains('D') ? 'D' : 'L';
    if (SYS.includes(code)) return;                 // the phone's own surfaces, not the app's: the lock screen (L7), the notification shade (U6)
    const ts = parseFloat(getComputedStyle(ph).getPropertyValue('--ts')) || 1;
    const zoom = parseFloat(getComputedStyle(ph).zoom) || 1;
    const add = (kind, value, el, extra) => out.push({code, theme, kind, value, cls: lab(el), ...(extra || {})});
    ph.querySelectorAll('*').forEach(el => {
      if (el.closest(SKIP)) return;
      const cs = getComputedStyle(el); if (cs.display === 'none' || cs.visibility === 'hidden') return;
      const r = el.getBoundingClientRect(); if (!r.width || !r.height) return;
      const w = r.width / zoom, h = r.height / zoom;
      // corners
      const rad = ['borderTopLeftRadius', 'borderTopRightRadius', 'borderBottomLeftRadius', 'borderBottomRightRadius'].map(k => cs[k]);
      const painted = cs.backgroundColor !== 'rgba(0, 0, 0, 0)' || cs.backgroundImage !== 'none' || cs.boxShadow !== 'none' || ['Top', 'Right', 'Bottom', 'Left'].some(s => parseFloat(cs['border' + s + 'Width']) > 0 && cs['border' + s + 'Style'] !== 'none') || cs.overflow !== 'visible';
      if (painted) new Set(rad).forEach(v => { if (v === '0px') return;
        let px = v.endsWith('%') ? Math.min(w, h) * parseFloat(v) / 100 : parseFloat(v);
        const round = px >= Math.min(w, h) / 2 - 0.6;                       // fully round ends: a pill or a circle
        add('radius', round ? 'pill' : String(parseFloat(v.endsWith('%') ? px.toFixed(1) : v)), el, {box: Math.round(w) + 'x' + Math.round(h)}) });
      // lines
      ['Top', 'Right', 'Bottom', 'Left'].forEach(s => { const bw = parseFloat(cs['border' + s + 'Width']), st = cs['border' + s + 'Style'], col = cs['border' + s + 'Color'];
        if (bw > 0 && st !== 'none' && col !== 'rgba(0, 0, 0, 0)') { add('line', String(bw) + (st === 'solid' ? '' : ' ' + st), el); add('colour', col, el, {use: 'line'}) } });
      if (cs.boxShadow !== 'none') add('shadow', cs.boxShadow, el);
      if (cs.opacity !== '1') add('fade', cs.opacity, el);
      if (cs.outlineStyle !== 'none' && parseFloat(cs.outlineWidth) > 0) add('line', 'outline ' + cs.outlineWidth, el);
      if (cs.backgroundColor !== 'rgba(0, 0, 0, 0)') add('colour', cs.backgroundColor, el, {use: 'fill'});
      if (cs.backgroundImage !== 'none') add('gradient', cs.backgroundImage.slice(0, 90), el);
      // spacing
      ['paddingTop', 'paddingRight', 'paddingBottom', 'paddingLeft', 'marginTop', 'marginRight', 'marginBottom', 'marginLeft', 'rowGap', 'columnGap'].forEach(k => { const v = cs[k]; if (!v || v === 'normal' || v === 'auto') return; const n = parseFloat(v); if (n > 0) add('space', String(Math.round(n * 100) / 100), el, {prop: k}) });
      // words
      const own = [...el.childNodes].some(n => n.nodeType === 3 && n.nodeValue.trim());
      if (own) { const quran = /AQ|P\d/.test(cs.fontFamily.split(',')[0]);
        const fs = parseFloat(cs.fontSize);
        const lh = cs.lineHeight === 'normal' ? 0 : Math.round(parseFloat(cs.lineHeight) / fs * 100) / 100;
        if (!quran && ts === 1) add('type', (Math.round(fs * 100) / 100) + '/' + cs.fontWeight, el, {lh, raw: fs});
        add('colour', cs.color, el, {use: quran ? 'quran' : 'words'}) }
    });
  });
  return out;
}
'''

def measure(board=None):
    board = 'file://' + os.path.abspath(board or os.path.join(HERE, '..', 'index.html'))
    with sync_playwright() as p:
        b = p.chromium.launch(); pg = b.new_page(viewport={'width': 1500, 'height': 1000}, device_scale_factor=4)
        pg.goto(board); pg.wait_for_timeout(900)
        pg.add_style_tag(content='*{animation:none!important}.ph.tab{zoom:1!important}')
        data = pg.evaluate(JS); b.close()
    return data

PINJS = r"""
(pairs) => {
  const out = {};
  const phones = [...document.querySelectorAll('figure.fr.duo .duow > .ph')].filter(ph => { const fig = ph.closest('figure');
    if (fig.closest('#assets') || fig.closest('#real')) return false;
    if (['land', 'tab', 'big', 'mid', 'keep'].some(c => ph.classList.contains(c))) return false;
    return (parseFloat(getComputedStyle(ph).getPropertyValue('--ts')) || 1) === 1 });
  for (const [sel, prop] of pairs) { const seen = new Set();
    phones.forEach(ph => ph.querySelectorAll(sel).forEach(el => { if (el.closest('.kb,.sb,svg')) return;
      const inline = el.getAttribute('style') || ''; const css = prop.replace(/[A-Z]/g, m => '-' + m.toLowerCase());
      const fam = css.replace(/-(top|left|right|bottom)(-left|-right)?(-radius|-width)?$/, '').replace(/^(min-)?(width|height)$/, '$2');
      if (inline.includes(fam + ':') || inline.includes(fam + '-') || (/(width|height)$/.test(css) && /(?:^|;)\s*(min-)?(width|height|flex)\s*:/.test(inline))) return;      // a one-off set on the element is not the component's own measure
      const v = parseFloat(getComputedStyle(el)[prop]); if (!isNaN(v)) seen.add(Math.round(v * 100) / 100) }));
    if (seen.size) out[sel + '|' + prop] = [...seen].sort((a, b) => a - b) }
  return out;
}
"""

def pins(board, pairs):
    board = 'file://' + os.path.abspath(board or os.path.join(HERE, '..', 'index.html'))
    with sync_playwright() as p:
        b = p.chromium.launch(); pg = b.new_page(viewport={'width': 1500, 'height': 1000}, device_scale_factor=4)
        pg.goto(board); pg.wait_for_timeout(900)
        out = pg.evaluate(PINJS, [list(x) for x in pairs]); b.close()
    return out

CLSJS = r"""
() => { const out = new Set();
  document.querySelectorAll('figure.fr.duo .duow > .ph').forEach(ph => { const fig = ph.closest('figure');
    if (fig.closest('#assets') || fig.closest('#real') || ['L7', 'U6', 'T6'].includes(fig.dataset.code)) return;
    ph.querySelectorAll('*').forEach(el => { if (el.closest('svg,.kb,.sb')) return; const c = el.className && el.className.baseVal !== undefined ? el.className.baseVal : el.className; String(c || '').split(/\s+/).filter(Boolean).forEach(x => out.add(x)) }) });
  return [...out] }
"""

def classes(board):
    board = 'file://' + os.path.abspath(board or os.path.join(HERE, '..', 'index.html'))
    with sync_playwright() as p:
        b = p.chromium.launch(); pg = b.new_page(viewport={'width': 1500, 'height': 1000})
        pg.goto(board); pg.wait_for_timeout(700); out = pg.evaluate(CLSJS); b.close()
    return set(out)

def summary(data, kind, top=60):
    g = collections.defaultdict(lambda: collections.Counter())
    for d in data:
        if d['kind'] == kind: g[d['value']][d['cls']] += 1
    rows = sorted(g.items(), key=lambda kv: -sum(kv[1].values()))
    for v, c in rows[:top]:
        print(f"{v:>34}  {sum(c.values()):>6}  " + ', '.join(f"{k}×{n}" for k, n in c.most_common(6)))

if __name__ == '__main__':
    d = measure(sys.argv[1] if len(sys.argv) > 1 else None)
    json.dump(d, open('/tmp/measure.json', 'w'), ensure_ascii=False)
    for k in ['radius', 'line', 'shadow', 'type']:
        print('\n==', k); summary(d, k)
