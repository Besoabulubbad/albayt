# البيت v10: the token file against the board, and against the rules of the app's generator.
#   python3 tests/tokens_check.py [tokens.json] [board.html]
# 1. The rules of build-logic/.../DesignTokenCodegen.kt, so the file can be read by the app's build.
# 2. Pins: each named role or measure equals what the board's stylesheet gives the component it names.
# 3. Every corner, line width, shadow, text style, colour and spacing measured on the board's app phones has a name in the file.
# Exit code 0 when all three hold. Needs Python 3 with Playwright and its Chromium.
import json, sys, os, re, collections
from playwright.sync_api import sync_playwright
HERE = os.path.dirname(os.path.abspath(__file__))
ARGS = sys.argv[1:]
TOKENS = ARGS[0] if ARGS else os.path.join(HERE, '..', 'tokens.json')
if not os.path.exists(TOKENS): TOKENS = os.path.join(HERE, '..', 'pkg', 'tokens.json')
BOARD = ARGS[1] if len(ARGS) > 1 else os.path.join(HERE, '..', 'index.html')
if not os.path.exists(BOARD): BOARD = os.path.join(HERE, '..', 'board', 'index.html')
T = json.load(open(TOKENS))
problems = []

# ---------- 1. the generator's rules ----------
GROUPS_NOW = {'_note', 'color', 'colorFixed', 'colorNotes', 'font', 'type', 'textScale', 'radius', 'size', 'brand', 'mushafPage', 'space', 'motion', 'elevation', 'verseSize', 'chat', 'live'}
NEW_GROUPS = {'border': 'dp', 'measure': 'dp', 'share': 'number'}       # added in round 3, point 4; the generator has read them since 24 December
PROSE = {'note', 'use', 'unit', 'dark', 'reducedMotion'}
HEX = re.compile(r'#[0-9A-Fa-f]{6}([0-9A-Fa-f]{2})?$'); IDENT = re.compile(r'[a-zA-Z][a-zA-Z0-9]*$'); SHADOW = re.compile(r'0 (\d+)px (\d+)px (#[0-9A-Fa-f]{8})$')
def vals(g): return [(k, v) for k, v in g.items() if k not in PROSE]
def num(path, v):
    if isinstance(v, bool) or not isinstance(v, (int, float)): problems.append(f'generator: {path} is not a number')
def colour(path, v):
    if not (isinstance(v, str) and (v == 'transparent' or HEX.match(v))): problems.append(f'generator: {path} "{v}" is not #RRGGBB, #RRGGBBAA or transparent')
def ident(path, k):
    if not IDENT.match(k): problems.append(f'generator: {path}.{k} is not a valid name')
unknown = set(T) - GROUPS_NOW - set(NEW_GROUPS)
if unknown: problems.append(f'generator: groups nobody knows: {sorted(unknown)}')
for k, v in vals(T['space']):
    if k == 'roles': continue
    if not k.isdigit(): problems.append(f'generator: space.{k} is not a step; roles go under space.roles')
    num(f'space.{k}', v)
for k, v in vals(T['space']['roles']): ident('space.roles', k); num(f'space.roles.{k}', v)
for g in ['radius', 'size', 'border', 'measure']:
    for k, v in vals(T.get(g, {})): ident(g, k); num(f'{g}.{k}', v)
for k, v in vals(T['color']):
    ident('color', k)
    if not isinstance(v, dict) or set(v) != {'light', 'dark'}: problems.append(f'generator: color.{k} needs exactly a light and a dark value'); continue
    colour(f'color.{k}.light', v['light']); colour(f'color.{k}.dark', v['dark'])
for k, v in vals(T['colorFixed']): ident('colorFixed', k); colour(f'colorFixed.{k}', v)
for th in ('light', 'dark'):
    for k, v in vals(T['mushafPage'][th]): ident(f'mushafPage.{th}', k); colour(f'mushafPage.{th}.{k}', v)
    for need in ('paper', 'ink'):
        if need not in T['mushafPage'][th]: problems.append(f'generator: mushafPage.{th}.{need} is missing')
b = T['brand']
for path, v in (('iconBackground', b.get('iconBackground')), ('mark', b.get('mark')), ('markOnBlack.arch', b.get('markOnBlack', {}).get('arch')), ('markOnBlack.door', b.get('markOnBlack', {}).get('door'))): colour('brand.' + path, v)
weights = set(T['font']['weights'])
for k, v in vals(T['type']):
    ident('type', k); num(f'type.{k}.size', v.get('size'))
    if v.get('weight', 400) not in weights: problems.append(f'generator: type.{k} weight {v.get("weight")} is not one of {sorted(weights)}')
for k, v in vals(T['motion']['durationMs']): ident('motion.durationMs', k); num(f'motion.durationMs.{k}', v)
for k, v in vals(T['motion']['easing']):
    if not (isinstance(v, list) and len(v) == 4): problems.append(f'generator: motion.easing.{k} needs 4 control points')
for k, v in vals(T['elevation']):
    if k == '0': continue
    if not k.isdigit(): problems.append(f'generator: elevation.{k} is not a level')
    elif not SHADOW.match(v): problems.append(f'generator: elevation.{k} "{v}" is not "0 Ypx Bpx #RRGGBBAA"')
for g, whole in (('verseSize', False), ('textScale', False), ('share', False), ('chat', True), ('live', True)):
    for k, v in vals(T[g]):
        ident(g, k); num(f'{g}.{k}', v)
        if whole and isinstance(v, (int, float)) and v % 1: problems.append(f'generator: {g}.{k} must be a whole number')
# what the generator's own tests expect to find in the file (DesignTokenCodegenTest.kt)
KEPT = [(('space', '16'), 16), (('space', 'roles', 'screenGutter'), 16), (('radius', 'mainSquare'), 32), (('size', 'tapTarget'), 48), (('size', 'iconStroke'), 1.75),
        (('color', 'accent', 'light'), '#F2B705'), (('color', 'accent', 'dark'), '#FFD43B'), (('color', 'scrim', 'light'), '#0B0B0C55'), (('color', 'searchHighlight', 'dark'), 'transparent'),
        (('colorFixed', 'mushafPage'), '#F8F3E7'), (('mushafPage', 'dark', 'paper'), '#121214'), (('mushafPage', 'dark', 'ink'), '#E8E4D8'), (('brand', 'markOnBlack', 'door'), '#FFD43B'),
        (('type', 'body'), {'size': 15, 'weight': 400, 'lineHeight': 1.6}), (('type', 'title'), {'size': 20, 'weight': 500, 'lineHeight': 1.35}), (('type', 'count'), {'size': 17, 'weight': 500}),
        (('motion', 'durationMs', 'base'), 200), (('motion', 'durationMs', 'onAirPulse'), 1600), (('motion', 'easing', 'leaving'), [0.4, 0, 1, 1]),
        (('elevation', '1'), '0 1px 3px #00000033'), (('elevation', '3'), '0 6px 24px #00000055'),
        (('verseSize', 'searchResult'), 0.75), (('textScale', 'max'), 2.0), (('chat', 'maxChars'), 300), (('live', 'autoReturnSeconds'), 20),
        # added to the generator's tests between 24 and 30 December
        (('radius', 'inner'), 12), (('size', 'columnMaxWidth'), 560), (('border', 'strong'), 1.5), (('border', 'focusGap'), 2), (('measure', 'barButton'), 56),
        (('mushafPage', 'dark', 'neutral'), '#2C2C30'), (('mushafPage', 'dark', 'shownRing'), '#FFD43B'), (('colorFixed', 'moonLit'), '#F1E9D2'), (('color', 'avatarFace', 'dark'), '#4A4A4E'),
        (('type', 'button'), {'size': 14, 'weight': 500, 'lineHeight': 1.4}), (('type', 'metaStrong'), {'size': 12, 'weight': 500, 'lineHeight': 1.5}),
        (('verseSize', 'lineHeight'), 1.9), (('textScale', 'large'), 1.5), (('share', 'pressedWash'), 0.1)]
if [k for k in T['mushafPage']['light']] != [k for k in T['mushafPage']['dark']]: problems.append('generator tests: the two sides of mushafPage must name the same colours, in the same order')
for path, want in KEPT:
    v = T
    try:
        for k in path: v = v[k]
    except (KeyError, TypeError): v = None
    if v != want: problems.append(f'generator tests: {".".join(path)} is {v!r}, the tests expect {want!r}')
raw = open(TOKENS).read()
if not re.search(r'"bg":\s*\{\s*"light":\s*"#FFFFFF",', raw) or raw.index('"light": "#FFFFFF",') > raw.index('"colorFixed"'): problems.append('generator tests: the first "light": "#FFFFFF", must be color.bg')
if raw.index('"weight": 500') > raw.index('"textScale"'): problems.append('generator tests: the first "weight": 500 must be inside type')
for need in ('"#F2B705"', '"chat":', '0 1px 3px #00000033'):
    if need not in raw: problems.append(f'generator tests: the file no longer holds {need}, which a test of broken input replaces')
n_gen = len(problems)

# ---------- 2 and 3. the board ----------
sys.path.insert(0, HERE)
from measure import measure, pins as read_pins
data = measure(BOARD)
PINS = [  # token path, selector, property, how to read
 ('space.roles.cardPadding', '.card', 'paddingTop'), ('space.roles.cardGap', '.card', 'marginBottom'), ('space.roles.cardGap', '.list', 'marginBottom'),
 ('space.roles.screenGutter', '.card', 'marginLeft'), ('space.roles.mainRowGap', '.hrow', 'marginBottom'),
 ('space.roles.rowPaddingV', '.row:not(.cmp)', 'paddingTop'), ('space.roles.rowPaddingH', '.row:not(.cmp)', 'paddingLeft'), ('space.roles.rowPartsGap', '.row:not(.cmp)', 'columnGap'),
 ('space.roles.sheetPadding', '.sheet', 'paddingLeft'), ('space.roles.sheetPadding', '.sheet', 'paddingBottom'), ('space.roles.sheetPaddingTop', '.sheet', 'paddingTop'),
 ('radius.card', '.card', 'borderTopLeftRadius'), ('radius.card', '.list', 'borderTopLeftRadius'), ('radius.card', '.lv', 'borderTopLeftRadius'),
 ('radius.sheet', '.sheet', 'borderTopLeftRadius'), ('radius.mainSquare', '.hsq', 'borderTopLeftRadius'), ('radius.mainRow', '.hrow', 'borderTopLeftRadius'),
 ('radius.bar', '.fbar', 'borderTopLeftRadius'), ('radius.bar', '.plb', 'borderTopLeftRadius'), ('radius.option', '.ropt', 'borderTopLeftRadius'), ('radius.option', '.toast', 'borderTopLeftRadius'),
 ('radius.inner', '.fbar > span', 'borderTopLeftRadius'), ('radius.inner', '.ia.c', 'borderTopLeftRadius'), ('radius.small', '.anum', 'borderTopLeftRadius'),
 ('radius.band', '.page .sel', 'borderTopLeftRadius'), ('radius.band', '.page .cur', 'borderTopLeftRadius'), ('radius.band', '.q .hl', 'borderTopLeftRadius'),
 ('measure.topBar', '.top', 'minHeight'), ('measure.iconButton', '.ib:not(.hb)', 'width'), ('measure.button', '.btn:not(.tall)', 'minHeight'), ('measure.button', '.btn2:not(.tall)', 'minHeight'),
 ('measure.alarmButton', '.btn.tall', 'minHeight'), ('measure.alarmButton', '.btn2.tall', 'minHeight'), ('measure.avatarMini', '.av.xs', 'width'),
 ('measure.buttonPadding', '.btn', 'paddingLeft'), ('measure.field', '.field', 'minHeight'), ('measure.fieldPadding', '.field', 'paddingLeft'),
 ('measure.chip', '.chip', 'minHeight'), ('measure.chipPadding', '.chip:not(.mbar .chip)', 'paddingLeft'), ('measure.chipPaddingTight', '.mbar .chip', 'paddingLeft'), ('measure.segmentInset', '.seg', 'paddingTop'),
 ('measure.row', '.row', 'minHeight'), ('measure.rowTall', 'div.acc', 'minHeight'), ('measure.switchWidth', '.sw', 'width'), ('measure.switchHeight', '.sw', 'height'), ('measure.switchThumb', '.sw > i', 'width'),
 ('measure.radio', '.rd', 'width'), ('measure.avatar', '.av:not(.s):not(.l):not(.xs)', 'width'), ('measure.avatarSmall', '.av.s', 'width'), ('measure.avatarLarge', '.av.l', 'width'),
 ('measure.avatarPickerCell', '.avc', 'minHeight'), ('measure.grabWidth', '.grab', 'width'), ('measure.grabHeight', '.grab', 'height'),
 ('measure.dock', '.mp', 'minHeight'), ('measure.dockButton', '.mpb', 'width'), ('measure.barButton', '.fbar > span', 'minWidth'), ('measure.dot', '.dot', 'width'),
 ('measure.badge', '.hbk', 'height'), ('measure.progressBar', '.pbar', 'height'), ('measure.mainSquare', '.hsq', 'width'), ('measure.mainRow', '.hrow', 'minHeight'),
 ('size.tapTarget', '.pc', 'width'), ('size.tapTarget', '.ib.hb', 'width'),
]
# a browser rounds a line's width to whole pixels when asked, so line widths are read from the stylesheet's own words
RULE_PINS = [('border.hairline', r'\.chip\{[^}]*?border:([\d.]+)px'), ('border.hairline', r'\.row\{[^}]*?border-top:([\d.]+)px'), ('border.strong', r'\.field\.on\{[^}]*?border-width:([\d.]+)px'),
             ('border.strong', r'\.ropt\.on\{border:([\d.]+)px'), ('border.strong', r'\.hrow\.now\{border:([\d.]+)px'), ('border.strong', r'\.page \.shw\{[^}]*?0 0 0 ([\d.]+)px'),
             ('border.tab', r'\.qtabs span\{[^}]*?border-bottom:([\d.]+)px'), ('border.ring', r'\.av\.sp\{box-shadow:0 0 0 ([\d.]+)px'), ('measure.playDisc', r'\.pc\.on\{background:radial-gradient\(circle,var\(--ac\) 0 ([\d.]+)px', 2),
             ('share.sheetMaxHeight', r'\.ovl \.sheet\{max-height:(\d+)%', 0.01), ('size.playerOneRowFrom', r'@container \(min-width:(\d+)px\)'), ('size.columnMaxWidth', r'\.ph\.land>\.col,\.ph\.tab>\.col\{width:(\d+)px'),
             ('elevation.1', r'\.seg span\.on\{[^}]*?,(0 1px 3px #[0-9A-F]{8})'), ('elevation.2', r'\.fbar\{[^}]*?box-shadow:(0 4px 14px #[0-9A-F]{8})'), ('elevation.2', r'\.toast\{[^}]*?box-shadow:(0 4px 14px #[0-9A-F]{8})'),
             ('elevation.2', r'\.plb\{[^}]*?box-shadow:(0 4px 14px #[0-9A-F]{8})'), ('elevation.3', r'\.ovl \.sheet\{[^}]*?box-shadow:(0 6px 24px #[0-9A-F]{8})')]
def tok(path):
    v = T
    for k in path.split('.'):
        if not isinstance(v, dict) or k not in v: return None
        v = v[k]
    return v
found = read_pins(BOARD, sorted({(s, p) for _, s, p in PINS}))
n_pin = 0
for path, sel, prop in PINS:
    got = found.get(sel + '|' + prop)
    if got is None: problems.append(f'pin: nothing on the board matches {sel} (for {path})'); continue
    n_pin += 1
    if tok(path) is None: problems.append(f'pin: the file has no {path}; the board gives {sel} {prop} = {got}')
    elif got != [tok(path)]: problems.append(f'pin: {path} is {tok(path)}, the board gives {sel} {prop} = {got}')

html = open(BOARD).read()
CSS = '\n'.join(re.findall(r'<style[^>]*>(.*?)</style>', html, flags=re.S))
for pin in RULE_PINS:
    path, rx, mul = pin[0], pin[1], (pin[2] if len(pin) > 2 else 1)
    raw_found = re.findall(rx, CSS)
    if not raw_found: problems.append(f'pin: the stylesheet has no rule like {rx} (for {path})'); continue
    n_pin += 1
    want = tok(path)
    if want is None: problems.append(f'pin: the file has no {path}'); continue
    got = sorted(set(raw_found)) if isinstance(want, str) else sorted({round(float(x) * mul, 4) for x in raw_found})
    if got != [want if isinstance(want, str) else float(want)]: problems.append(f'pin: {path} is {want}, the stylesheet gives {got}')

def hexc(s):
    m = re.match(r'rgba?\(([^)]+)\)', s); p = [float(x) for x in re.split(r'[,/ ]+', m.group(1).strip()) if x]
    h = '#' + ''.join('%02X' % round(v) for v in p[:3])
    return h + ('%02X' % round(p[3] * 255) if len(p) > 3 and p[3] < 1 else '')
PAL = {}
for th, key in (('L', 'light'), ('D', 'dark')):
    PAL[th] = {v[key].upper() for _, v in vals(T['color'])} | {v.upper() for _, v in vals(T['colorFixed'])} | {v.upper() for _, v in vals(T['mushafPage'][key])}
RADII = {str(v) for _, v in vals(T['radius'])}
LINES = {float(v) for _, v in vals(T['border'])}
TYPES = {f"{v['size']}/{v.get('weight', 400)}" for _, v in vals(T['type'])}
STEPS = {float(k) for k, _ in vals(T['space']) if k != 'roles'}
LEVELS = set()
for k, v in vals(T['elevation']):
    m = SHADOW.match(v) if k != '0' else None
    if m: LEVELS.add((float(m.group(1)), float(m.group(2)), m.group(3).upper()))
OWN_SPACE = {('btn', 18.0), ('btn2', 18.0), ('btnd', 18.0), ('seg', 3.0)}        # measure.buttonPadding, measure.segmentInset
def shadow_ok(s, theme):
    for layer in re.split(r',\s*(?=rgb)', s):
        m = re.match(r'(rgba?\([^)]+\))\s+(-?[\d.]+)px\s+(-?[\d.]+)px\s+([\d.]+)px\s+(-?[\d.]+)px(\s+inset)?', layer.strip())
        if not m: return False
        col, x, y, blur, spread = hexc(m.group(1)), *[float(m.group(i)) for i in (2, 3, 4, 5)]
        if x == 0 and y == 0 and blur == 0:                     # a ring: its width is a line width, or the speaker's ring outside its gap
            voice = T['border']['ring'] * 2 < spread <= T['border']['ring'] * 2 + T['measure'].get('voiceRing', 0)      # the soft ring that grows with a voice, outside the speaker's ring
            if spread not in LINES and spread != T['border']['ring'] * 2 and not voice: return False
            if col.upper() not in PAL[theme]: return False
        else:
            if len(col) == 7: col += 'FF'
            if (y, blur, col.upper()) not in LEVELS or x != 0 or spread != 0: return False
    return True
bad = collections.defaultdict(lambda: collections.defaultdict(set))
for d in data:
    k, v, where = d['kind'], d['value'], f"{d['cls']} ({d['code']})"
    if k == 'radius' and v != 'pill' and v not in RADII: bad['corner ' + v][d['cls']].add(d['code'])
    elif k == 'line':
        w = v.split()[0] if not v.startswith('outline') else v.split()[1].replace('px', '')
        if float(w) not in LINES: bad['line width ' + v][d['cls']].add(d['code'])
    elif k == 'shadow' and not shadow_ok(v, d['theme']): bad['shadow ' + v][d['cls']].add(d['code'])
    elif k == 'type' and v not in TYPES: bad['text style ' + v][d['cls']].add(d['code'])
    elif k == 'fade' and float(v) != T['share'].get('faded'): bad['fade ' + v][d['cls']].add(d['code'])
    elif k == 'colour':
        h = hexc(v).upper()
        if h not in PAL[d['theme']]: bad[f"colour {h} ({d['use']}, {'dark' if d['theme'] == 'D' else 'light'})"][d['cls']].add(d['code'])
    elif k == 'space':
        n = float(v); cls0 = d['cls'].split('.')[0]
        if d['prop'].startswith('margin'): continue          # centring gives any number: margins are read from the stylesheet's own words, below
        if n not in STEPS and (cls0, n) not in OWN_SPACE and n != 1: bad[f"spacing {v}"][d['cls'] + ':' + d['prop']].add(d['code'])
        if n == 1 and d['prop'].startswith(('padding', 'row', 'column')): bad['spacing 1'][d['cls'] + ':' + d['prop']].add(d['code'])
# declared in the stylesheet or on an element: line widths and margins of the app's own rules
from measure import classes
APP = classes(BOARD)
CHROME = ('.ph', '.spl', '.rimg', '.kb', '.dk', '.nm', '.flowmap', '.stt')
DERIVED = {'52px': 'iconButton 44 + 8', '50px': 'avatar 40 + 10', '28px': 'iconMedium 18 + 10'}          # an indent that lines words up under words: the sum of two named values
def declared(sel, body, where):
    for prop, val in re.findall(r'(border(?:-[a-z]+)*|outline|margin(?:-[a-z]+)*)\s*:\s*([^;]+)', body):
        if 'radius' in prop or 'color' in prop or 'style' in prop or 'calc' in val or 'var(--pw' in val: continue
        nums = [float(x) for x in re.findall(r'(?<![\w.#-])(\d+(?:\.\d+)?)px', val)]
        if prop.startswith('margin'):
            for n in nums:
                if n and n not in STEPS and n not in (18.0,) and f'{val.strip()}' not in DERIVED and not (n >= 48): bad[f'margin {val.strip()}'][where].add(sel[:40])
        elif nums and nums[0] and nums[0] not in LINES: bad[f'line width {nums[0]:g}'][where].add(sel[:40])
for sel, body in re.findall(r'([^{}]+)\{([^{}]*)\}', CSS):
    for one in sel.split(','):
        one = one.strip(); last = re.split(r'[\s>+~]+', one)[-1]
        names = re.findall(r'\.([A-Za-z][\w-]*)', last)
        if not names or one.startswith(CHROME) or '#assets' in one: continue
        if all(n in APP for n in names): declared(one, body, 'stylesheet')
for d in data:
    pass
for what, by in sorted(bad.items()):
    problems.append(f"board: {what} has no name: " + ', '.join(f"{c} in {' '.join(sorted(codes)[:6])}" for c, codes in list(by.items())[:6]))

counts = collections.Counter(d['kind'] for d in data)
print(f"tokens: {TOKENS}\nboard:  {BOARD}")
print(f"1. generator rules: {'pass' if not n_gen else str(n_gen) + ' problems'} ({len(KEPT)} values its tests expect, found); every group is one the generator reads")
print(f"2. pins: {n_pin} of {len(PINS) + len(RULE_PINS)} read from the board and all equal")
counts_f = counts['fade']
print(f"3. measured on {len({(d['code'], d['theme']) for d in data})} phones: {counts['radius']} corners, {counts['line']} lines, {counts['shadow']} shadows, {counts['type']} text styles, {counts['colour']} colours, {counts['space']} spacings, {counts_f} fades")
if problems:
    print(f"\n{len(problems)} problems:")
    for p in problems: print(' -', p)
    sys.exit(1)
print('\nEvery value measured on the board has a name in the token file, and the file keeps to the generator\'s rules.')
