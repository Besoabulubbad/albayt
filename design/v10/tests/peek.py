# Pictures of the board's screens by code: python3 tests/peek.py K1 Q3 [--w=320] [--ts=2] [--x1] -> /tmp/peek/<code>.png (light and dark side by side)
import sys, os
from playwright.sync_api import sync_playwright
HERE = os.path.dirname(os.path.abspath(__file__))
codes = [a for a in sys.argv[1:] if not a.startswith('--')]
W = next((int(a[4:]) for a in sys.argv if a.startswith('--w=')), None); TS = next((float(a[5:]) for a in sys.argv if a.startswith('--ts=')), None)
dsf = 2 if '--x1' not in sys.argv else 1
os.makedirs('/tmp/peek', exist_ok=True)
with sync_playwright() as p:
    b = p.chromium.launch(); pg = b.new_page(viewport={'width': 1500, 'height': 1000}, device_scale_factor=dsf)
    board = os.path.join(HERE, '..', 'index.html')
    if not os.path.exists(board): board = os.path.join(HERE, '..', 'board', 'index.html')
    pg.goto('file://' + os.path.abspath(board)); pg.wait_for_timeout(900)
    if W or TS:
        pg.add_style_tag(content='*{animation:none!important}.fr.duo .duow>.ph:not(.keep){--pw:%dpx;--ts:%s}' % ((W or 346) + 14, TS or 1))
        if (TS or 1) >= 1.3: pg.evaluate("document.querySelectorAll('.fr.duo .duow>.ph:not(.keep)').forEach(p=>p.classList.add('mid'))")
        if (TS or 1) >= 1.5: pg.evaluate("document.querySelectorAll('.fr.duo .duow>.ph:not(.keep)').forEach(p=>p.classList.add('big'))")
        pg.wait_for_timeout(300)
    for c in codes:
        el = pg.locator(f'figure[data-code="{c}"] .duow').first
        el.scroll_into_view_if_needed(); el.screenshot(path=f'/tmp/peek/{c}.png'); print(c, 'ok')
    b.close()
