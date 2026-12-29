#!/usr/bin/env python3
"""Draws the two typefaces of Atlas from strokes. Every letter lives on a grid of blocks: the numbers below are the
centres of the blocks a stroke runs through. Usage: python3 tools/make_font.py"""
import math, os
from fontTools.fontBuilder import FontBuilder
from fontTools.pens.ttGlyphPen import TTGlyphPen

# "x y x y ..." per stroke, strokes separated by "/"; a single point is a dot
G = {
 'A': '0 0 0 5 1 6 3 6 4 5 4 0/0 2.6 4 2.6', 'B': '0 0 0 6 3 6 4 5 4 4 3 3.2 0 3.2/3 3.2 4 2.4 4 1 3 0 0 0',
 'C': '4 5 3 6 1 6 0 5 0 1 1 0 3 0 4 1', 'D': '0 0 0 6 2.6 6 4 4.6 4 1.4 2.6 0 0 0', 'E': '4 6 0 6 0 0 4 0/0 3.1 3.2 3.1',
 'F': '4 6 0 6 0 0/0 3 3.2 3', 'G': '4 5 3 6 1 6 0 5 0 1 1 0 3 0 4 1 4 2.8 2.4 2.8', 'H': '0 0 0 6/4 0 4 6/0 3 4 3',
 'I': '0 0 0 6', 'J': '3 6 3 1 2 0 1 0 0 1', 'K': '0 0 0 6/4 6 1 3 4 0/0 3 1 3', 'L': '0 6 0 0 3.6 0', 'M': '0 0 0 6 2.5 3 5 6 5 0',
 'N': '0 0 0 6 4 0 4 6', 'O': '1 0 0 1 0 5 1 6 3 6 4 5 4 1 3 0 1 0', 'P': '0 0 0 6 3 6 4 5 4 3.6 3 2.6 0 2.6',
 'Q': '1 0 0 1 0 5 1 6 3 6 4 5 4 1 3 0 1 0/2.6 1.4 4.3 -0.5', 'R': '0 0 0 6 3 6 4 5 4 3.8 3 2.8 0 2.8/2 2.8 4 0.6 4 0',
 'S': '4 5 3 6 1 6 0 5 0 4.1 1 3.1 3 3.1 4 2.1 4 1 3 0 1 0 0 1', 'T': '0 6 4 6/2 6 2 0', 'U': '0 6 0 1 1 0 3 0 4 1 4 6',
 'V': '0 6 0 4 2 0 4 4 4 6', 'W': '0 6 0 0 2.5 3 5 0 5 6', 'X': '0 6 0 5 4 1 4 0/4 6 4 5 0 1 0 0', 'Y': '0 6 0 5 2 3 4 5 4 6/2 3 2 0',
 'Z': '0 6 4 6 4 5 0 1 0 0 4 0',
 'a': '0.4 4 3 4 4 3 4 0/4 0 1 0 0 0.8 0 1.4 1 2.2 4 2.2', 'b': '0 6.6 0 0 3 0 4 1 4 3 3 4 0 4', 'c': '3.6 4 1 4 0 3 0 1 1 0 3.6 0',
 'd': '4 6.6 4 0 1 0 0 1 0 3 1 4 4 4', 'e': '3.6 0 1 0 0 1 0 3 1 4 3 4 4 3 4 2 0 2', 'f': '2.6 6.6 2 6.6 1 5.6 1 0/0 4 2.6 4',
 'g': '4 0 1 0 0 1 0 3 1 4 4 4 4 -1 3 -2 0.4 -2', 'h': '0 6.6 0 0/0 4 3 4 4 3 4 0', 'i': '0 4 0 0/0 6.2', 'ı': '0 4 0 0',
 'j': '1 4 1 -1 0 -2/1 6.2', 'k': '0 6.6 0 0/3.6 4 1.4 2 3.6 0/0 2 1.4 2', 'l': '0 6.6 0 1 1 0', 'm': '0 0 0 4 2 4 2.6 3.4 2.6 0/2.6 3.4 3.2 4 4.4 4 5.2 3.2 5.2 0',
 'n': '0 0 0 4 3 4 4 3 4 0', 'o': '1 0 0 1 0 3 1 4 3 4 4 3 4 1 3 0 1 0', 'p': '0 -2 0 4 3 4 4 3 4 1 3 0 0 0', 'q': '4 -2 4 4 1 4 0 3 0 1 1 0 4 0',
 'r': '0 0 0 4/0 2.8 1.2 4 2.6 4', 's': '3.6 4 1 4 0 3.4 0 2.6 1 2 2.8 2 3.8 1.4 3.8 0.6 2.8 0 0.2 0', 't': '1 5.6 1 1 2 0 2.8 0/0 4 2.8 4',
 'u': '0 4 0 1 1 0 4 0 4 4', 'v': '0 4 0 3 2 0 4 3 4 4', 'w': '0 4 0 1 1 0 1.8 0 2.6 0.8 3.4 0 4.2 0 5.2 1 5.2 4/2.6 0.8 2.6 3', 'x': '0 4 4 0/4 4 0 0',
 'y': '0 4 0 1 1 0 4 0/4 4 4 -1 3 -2 0.4 -2', 'z': '0 4 4 4 0 0 4 0',
 '0': '1 0 0 1 0 5 1 6 3 6 4 5 4 1 3 0 1 0/2 2.7 2 3.3', '1': '0 4.8 1.4 6 1.4 0/0 0 2.8 0', '2': '0 5 1 6 3 6 4 5 4 4 0 0.6 0 0 4 0',
 '3': '0 6 3 6 4 5 4 4 3 3.1 1.2 3.1/3 3.1 4 2.1 4 1 3 0 0 0', '4': '3 0 3 6 0 2.6 0 1.7 4.2 1.7', '5': '4 6 0 6 0 3.5 3 3.5 4 2.5 4 1 3 0 0 0',
 '6': '3.6 6 1 6 0 5 0 1 1 0 3 0 4 1 4 2.4 3 3.4 0 3.4', '7': '0 6 4 6 4 5 1.6 1.6 1.6 0', '8': '1 3.1 0 4 0 5 1 6 3 6 4 5 4 4 3 3.1 1 3.1 0 2.2 0 1 1 0 3 0 4 1 4 2.2 3 3.1',
 '9': '0.4 0 3 0 4 1 4 5 3 6 1 6 0 5 0 3.6 1 2.6 4 2.6',
 '.': '0 0', ',': '0.4 0.2 0 -1.2', ':': '0 0/0 3.6', ';': '0.4 0.2 0 -1.2/0.4 3.6', '!': '0 6 0 2/0 0', '?': '0 5 1 6 3 6 4 5 4 4 2 2.8 2 2/2 0', "'": '0 6 0 4.6',
 '"': '0 6 0 4.6/2 6 2 4.6', '-': '0 2.6 2.6 2.6', '_': '0 -1 4 -1', '+': '0 2.8 3.6 2.8/1.8 1 1.8 4.6', '=': '0 1.8 3.4 1.8/0 3.8 3.4 3.8', '/': '0 -0.4 2.8 6.4',
 '\\': '0 6.4 2.8 -0.4', '|': '0 -1.4 0 6.8', '(': '1.4 7 0 5.4 0 0.4 1.4 -1.2', ')': '0 7 1.4 5.4 1.4 0.4 0 -1.2', '[': '1.6 6.8 0 6.8 0 -1 1.6 -1', ']': '0 6.8 1.6 6.8 1.6 -1 0 -1',
 '{': '2 6.8 1 6 1 3.8 0 2.9 1 2 1 -0.2 2 -1', '}': '0 6.8 1 6 1 3.8 2 2.9 1 2 1 -0.2 0 -1', '<': '2.6 5 0 2.8 2.6 0.6', '>': '0 5 2.6 2.8 0 0.6', '*': '1.6 6 1.6 3/0.2 5.2 3 3.8/3 5.2 0.2 3.8',
 '%': '0 0 4 6/0 5.6 0.7 5.6/3.4 0.4 4.1 0.4', '#': '1 0 1.6 6/3 0 3.6 6/0 1.9 4.4 1.9/0.2 4.1 4.6 4.1', '&': '4.4 0 1 4.2 1 5.2 1.8 6 2.8 5.2 2.8 4.4 0 2 0 0.9 1 0 2.6 0 4.4 2',
 '@': '4 1.6 3 1.6 2 2.6 2 3.4 3 4.2 4 4.2 4 1.6 5 1.6 5 5 4 6 1 6 0 5 0 1 1 0 4 0', '$': '4 5 3 5.4 1 5.4 0 4.6 0 3.8 1 3.1 3 3.1 4 2.2 4 1.4 3 0.6 1 0.6 0 1/2 -0.6 2 6.6',
 '^': '0 4.4 1.6 6 3.2 4.4', '~': '0 2.4 1 3.2 2.4 2.4 3.4 3.2', '`': '0 6.4 1 5.2', '°': '0 5 1 6 2 5 1 4 0 5', '·': '0 2.8', '•': '0.2 2.8 0.8 2.8', '…': '0 0/2 0/4 0', '–': '0 2.6 3.6 2.6', '—': '0 2.6 5 2.6',
 '’': '0.4 6 0 4.8', '‘': '0 6 0.4 4.8', '“': '0 6 0.4 4.8/1.8 6 2.2 4.8', '”': '0.4 6 0 4.8/2.2 6 1.8 4.8', '«': '1.6 4.4 0 2.8 1.6 1.2/3.6 4.4 2 2.8 3.6 1.2', '»': '0 4.4 1.6 2.8 0 1.2/2 4.4 3.6 2.8 2 1.2',
 '×': '0 4.4 3 1.4/3 4.4 0 1.4', '←': '4.6 2.8 0 2.8/1.8 4.6 0 2.8 1.8 1', '→': '0 2.8 4.6 2.8/2.8 4.6 4.6 2.8 2.8 1', '↑': '1.8 0 1.8 5.4/0 3.6 1.8 5.4 3.6 3.6', '↓': '1.8 5.6 1.8 0.2/0 2 1.8 0.2 3.6 2',
 '✓': '0 2.6 1.4 1 4.4 5', '¿': '4 1 3 0 1 0 0 1 0 2 2 3.2 2 4/2 6', '¡': '0 0 0 4/0 6', '§': '3 6 1 6 0 5.2 3 3 3 2.2/0 3.8 0 3 3 0.8 2 0 0 0', '€': '4 5 3 6 1.6 6 0.8 5 0.8 1 1.6 0 3 0 4 1/0 3.6 2.8 3.6/0 2.4 2.8 2.4', '£': '3.8 5 3 6 1.8 6 1 5 1 0 0 0 4 0/0 3 2.8 3',
 'ß': '0 0 0 5.4 1 6.4 2.6 6.4 3.4 5.6 3.4 4.4 2.4 3.6 3.8 2.4 3.8 0.8 3 0 1.6 0', 'æ': '0.2 4 2 4 2.8 3.2 2.8 0.8 2 0 0.8 0 0 0.8 0 1.4 0.8 2.1 5.4 2.1 5.4 3.2 4.6 4 3.6 4 2.8 3.2/2.8 0.8 3.6 0 5.2 0', 'ø': '1 0 0 1 0 3 1 4 3 4 4 3 4 1 3 0 1 0/-0.4 -0.6 4.4 4.6',
 'Ø': '1 0 0 1 0 5 1 6 3 6 4 5 4 1 3 0 1 0/-0.4 -0.6 4.4 6.6', 'Æ': '0 0 0 5 1 6 5.6 6/3 6 3 0 5.6 0/0 2.8 5 2.8', 'ł': '0.8 6.6 0.8 1 1.8 0/0 2.6 1.8 3.8', 'Ł': '0.6 6 0.6 0 4 0/-0.2 2.2 2.2 3.8', 'đ': '4 6.6 4 0 1 0 0 1 0 3 1 4 4 4/2.6 5.6 5 5.6', 'Đ': '0.6 0 0.6 6 3 6 4.4 4.6 4.4 1.4 3 0 0.6 0/-0.4 3 2.4 3',
}
MARKS = {'acute': '-0.6 0 0.6 1.1', 'grave': '-0.6 1.1 0.6 0', 'circ': '-1.1 0 0 1 1.1 0', 'caron': '-1.1 1 0 0 1.1 1', 'uml': '-1 0.5/1 0.5', 'breve': '-1.2 1 -0.6 0.1 0.6 0.1 1.2 1',
         'tilde': '-1.3 0.2 -0.5 0.8 0.5 0.2 1.3 0.8', 'ring': '-0.7 0.6 0 1.3 0.7 0.6 0 -0.1 -0.7 0.6', 'dot': '0 0.5', 'macron': '-1.1 0.5 1.1 0.5', 'dacute': '-1 0 -0.3 1.1/0.7 0 1.4 1.1',
         'ced': '0 0 0 -1 0.7 -1.7 -0.4 -2.2', 'ogon': '0.6 0 0 -1 0.6 -1.9 1.3 -1.9'}
C = {'acute': 'ÁáÉéÍíÓóÚúÝýĆćŃńŚśŹź', 'grave': 'ÀàÈèÌìÒòÙù', 'circ': 'ÂâÊêÎîÔôÛû', 'caron': 'ČčĎďĚěŇňŘřŠšŤťŽž', 'uml': 'ÄäËëÏïÖöÜüŸÿ', 'breve': 'ĂăĞğ', 'tilde': 'ÃãÑñÕõ', 'ring': 'ÅåŮů', 'dot': 'İŻżĖė',
     'macron': 'ĀāĒēĪīŌōŪū', 'dacute': 'ŐőŰű', 'ced': 'ÇçŞşȚțȘșŢţ', 'ogon': 'ĄąĘęĮį'}
import unicodedata

def strokes(s):
    out = []
    for part in s.split('/'):
        n = [float(v) for v in part.split()]
        out.append([(n[i], n[i+1]) for i in range(0, len(n), 2)])
    return out

def width(ss): return max(p[0] for s in ss for p in s)

def compose(lift=0.0):
    g = {k: strokes(v) for k, v in G.items()}
    for ch in 'ij':
        g[ch] = [[(x, y + lift) for x, y in s] if len(s) == 1 else s for s in g[ch]]
    for mark, chars in C.items():
        for ch in chars:
            base = unicodedata.normalize('NFD', ch)[0]
            if ch in 'íìîïī': base = 'ı'
            b = g[base]
            cx = width(b) / 2 if base not in 'Ll' else 1.6
            up = 0 if mark in ('ced', 'ogon') else (5.7 if base.islower() or base == 'ı' else 7.55) + lift
            if mark == 'ogon': cx = width(b) - 0.8
            m = [[(x + cx, y + up) for x, y in s] for s in strokes(MARKS[mark])]
            g[ch] = b + m
    return g

def build(path, family, weight, sx, gap, U=100):
    glyphs, metrics, cmap = {}, {}, {}
    order = ['.notdef', 'space']
    pen = TTGlyphPen(None); glyphs['.notdef'] = pen.glyph(); metrics['.notdef'] = (400, 0)
    glyphs['space'] = TTGlyphPen(None).glyph(); metrics['space'] = (int(U*3.4*sx), 0); cmap[32] = 'space'; cmap[160] = 'space'
    for ch, ss in compose((weight - 1.06) * 1.1).items():
        pen = TTGlyphPen(None)
        half = weight / 2
        def P(x, y): return (x * sx + half, y * (6.0 + 1 - weight) / 6.0 + half)
        def poly(pts):
            area = sum(pts[i][0]*pts[(i+1) % len(pts)][1] - pts[(i+1) % len(pts)][0]*pts[i][1] for i in range(len(pts)))
            if area > 0: pts = pts[::-1]
            pen.moveTo((round(pts[0][0]*U), round(pts[0][1]*U)))
            for p in pts[1:]: pen.lineTo((round(p[0]*U), round(p[1]*U)))
            pen.closePath()
        def octagon(p, r):
            c = r * 0.42
            x, y = p
            poly([(x-r+c, y-r), (x+r-c, y-r), (x+r, y-r+c), (x+r, y+r-c), (x+r-c, y+r), (x-r+c, y+r), (x-r, y+r-c), (x-r, y-r+c)])
        for s in ss:
            q = [P(*p) for p in s]
            if len(q) == 1:
                x, y = q[0]; r = half * 1.08
                poly([(x-r, y-r), (x+r, y-r), (x+r, y+r), (x-r, y+r)]); continue
            closed = q[0] == q[-1]
            for i in range(len(q) - 1):
                (x0, y0), (x1, y1) = q[i], q[i+1]
                L = math.hypot(x1-x0, y1-y0); dx, dy = (x1-x0)/L, (y1-y0)/L
                e0 = half if i == 0 and not closed else 0; e1 = half if i == len(q)-2 and not closed else 0
                straight = abs(dx) < 1e-6 or abs(dy) < 1e-6
                if not straight: e0 *= 0.55; e1 *= 0.55
                a = (x0-dx*e0, y0-dy*e0); b = (x1+dx*e1, y1+dy*e1); nx, ny = -dy*half, dx*half
                poly([(a[0]+nx, a[1]+ny), (b[0]+nx, b[1]+ny), (b[0]-nx, b[1]-ny), (a[0]-nx, a[1]-ny)])
            for i in range(0 if closed else 1, len(q)-1): octagon(q[i], half)
        name = 'u%04X' % ord(ch)
        order.append(name); cmap[ord(ch)] = name; glyphs[name] = pen.glyph()
        metrics[name] = (round((width(ss)*sx + weight + gap) * U), 0)
    fb = FontBuilder(1000, isTTF=True)
    fb.setupGlyphOrder(order); fb.setupCharacterMap(cmap); fb.setupGlyf(glyphs)
    fb.setupHorizontalMetrics({k: (v[0], getattr(glyphs[k], 'xMin', 0) or 0) for k, v in metrics.items()})
    fb.setupHorizontalHeader(ascent=900, descent=-250)
    fb.setupNameTable({'familyName': family, 'styleName': 'Regular', 'copyright': 'Atlas, GPL-3.0-only'})
    fb.setupOS2(sTypoAscender=900, sTypoDescender=-250, usWinAscent=900, usWinDescent=250); fb.setupPost()
    fb.save(path)

here = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src/main/resources/assets/atlas/font')
os.makedirs(here, exist_ok=True)
build(os.path.join(here, 'body.ttf'), 'Atlas Body', 1.06, 1.0, 0.86)
build(os.path.join(here, 'heavy.ttf'), 'Atlas Heavy', 1.62, 1.06, 0.66)
