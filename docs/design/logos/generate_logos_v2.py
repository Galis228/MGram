#!/usr/bin/env python3
"""
MGram logo 2.0: Material 3 styled variants (rounded strokes, tonal layers, expressive shapes).
Writes SVGs to docs/design/logos/v2/ and, with --boards DIR, canvas boards Logo2-N.dc.html.

    pip install shapely
    python3 docs/design/logos/generate_logos_v2.py [--boards DIR]
"""
import math
import os
import sys

from shapely.geometry import LineString, Point, Polygon, box
from shapely.affinity import translate, scale
from shapely.ops import unary_union

HERE = os.path.dirname(os.path.abspath(__file__))


def f(v):
    return ('%.2f' % v).rstrip('0').rstrip('.')


def path(g):
    out = []
    for poly in getattr(g, 'geoms', [g]):
        for ring in [poly.exterior] + list(poly.interiors):
            c = list(ring.coords)
            out.append('M' + ' L'.join(f(x) + ',' + f(y) for x, y in c[:-1]) + 'Z')
    return ' '.join(out)


def rrect(x0, y0, x1, y1, r):
    return box(x0 + r, y0 + r, x1 - r, y1 - r).buffer(r, resolution=24)


def stroke(points, width):
    return LineString(points).buffer(width / 2, cap_style=1, join_style=1, resolution=24)


def m_upper(cx, cy, w, h, t):
    """Rounded-stroke capital M."""
    x0, x1, y0, y1 = cx - w / 2, cx + w / 2, cy - h / 2, cy + h / 2
    return stroke([(x0, y1), (x0, y0), (cx, cy + h * 0.12), (x1, y0), (x1, y1)], t)


def m_lower(cx, cy, w, h, t):
    """Rounded-stroke lowercase m: a stem and two arches."""
    x0, x1 = cx - w / 2, cx + w / 2
    y0, y1 = cy - h / 2, cy + h / 2
    r = (w / 2) / 2
    pts = [(x0, y1), (x0, y0 + r)]
    # first arch
    for i in range(0, 25):
        a = math.pi + math.pi * i / 24
        pts.append((x0 + r + r * math.cos(a), y0 + r + r * math.sin(a)))
    pts.append((cx, y1))
    arch2 = [(cx, y1), (cx, y0 + r)]
    for i in range(0, 25):
        a = math.pi + math.pi * i / 24
        arch2.append((cx + r + r * math.cos(a), y0 + r + r * math.sin(a)))
    arch2.append((x1, y1))
    return unary_union([stroke(pts, t), stroke(arch2, t)])


def bubble(x0, y0, x1, y1, r, tail_side='left'):
    body = rrect(x0, y0, x1, y1, r)
    if tail_side == 'left':
        tail = Polygon([(x0 + 2, y1 - 14), (x0 + 20, y1 - 2), (x0 + 1, y1 + 9)]).buffer(1.5, join_style=1)
    else:
        tail = Polygon([(x1 - 2, y1 - 14), (x1 - 20, y1 - 2), (x1 - 1, y1 + 9)]).buffer(1.5, join_style=1)
    return unary_union([body, tail])


def burst(cx, cy, R, amp, n, steps=360):
    pts = []
    for i in range(steps):
        t = 2 * math.pi * i / steps
        r = R + amp * math.cos(n * t)
        pts.append((cx + r * math.cos(t - math.pi / 2), cy + r * math.sin(t - math.pi / 2)))
    return Polygon(pts)


# ---------- variants: name, description, background, layers [(geom, color)], mono geometry ----------

def variants():
    out = []

    # 1. Tonal bubble: violet bubble, rounded M cut out, light lavender background
    b = bubble(31, 31, 77, 69, 18)
    m = m_upper(54, 50, 20, 15, 5.6)
    out.append(dict(name='1 · Тональный пузырь', desc='Облачко со скруглённой «M» толстой линией. Мягко и чисто, как иконки Google Material.',
                    bg='#E9DDFF', layers=[(b, '#6A3DE8'), (m, '#E9DDFF')], mono=b.difference(m)))

    # 2. Expressive wave: 12-lobe soft burst with rounded M, dark background
    c = burst(54, 54, 27, 2.2, 12)
    m = m_upper(54, 55, 21, 16, 5.6)
    out.append(dict(name='2 · Волна', desc='Волнистая форма Material 3 Expressive с 12 лепестками и скруглённой «M» на тёмном фоне.',
                    bg='#1D1B20', layers=[(c, '#CFBCFF'), (m, '#381E72')], mono=c.difference(m)))

    # 3. Lowercase m with a notification dot
    m = m_lower(52, 56, 30, 22, 7)
    dot = Point(74, 34).buffer(6.5, resolution=24)
    ring = Point(74, 34).buffer(9.5, resolution=24)
    out.append(dict(name='3 · Строчная m', desc='Дружелюбная строчная «m» из двух арок и розовая точка нового сообщения.',
                    bg='#6A3DE8', layers=[(m.difference(ring), '#FFFFFF'), (dot, '#FFD8E4')],
                    mono=unary_union([m.difference(ring), dot])))

    # 4. Tonal layers: two bubbles in one hue (M3 tonal elevation)
    back = rrect(44, 29, 79, 57, 14)
    front = bubble(32, 41, 69, 71, 15)
    gap = front.buffer(2.2, join_style=1)
    m = m_upper(50.5, 56.5, 16, 12, 4.6)
    out.append(dict(name='4 · Тональные слои', desc='Два облачка одного цвета разной глубины, как тональные поверхности Material 3.',
                    bg='#FEF7FF', layers=[(back, '#CFBCFF'), (gap, '#FEF7FF'), (front, '#6A3DE8'), (m, '#FFFFFF')],
                    mono=unary_union([back.difference(gap), front]).difference(m)))

    # 5. Outlined (Material Symbols rounded style)
    outer = bubble(31, 32, 77, 70, 18)
    inner = outer.buffer(-5, join_style=1)
    ring_b = outer.difference(inner)
    m = m_upper(54, 51, 16, 12, 4.6)
    dot = Point(74, 35).buffer(6, resolution=24)
    out.append(dict(name='5 · Контурный', desc='В стиле контурных иконок Material Symbols: обводка облачка, «M» той же толщины, акцентная точка.',
                    bg='#F3EDF7', layers=[(ring_b.difference(dot.buffer(2.5)), '#4F378A'), (m, '#4F378A'), (dot, '#B44CFF')],
                    mono=unary_union([ring_b.difference(dot.buffer(2.5)), m, dot])))

    # 6. Soft blob, pink tone
    blob = burst(54, 54, 27, 3.2, 5)
    blob = blob.buffer(2, join_style=1).buffer(-2, join_style=1)
    m = m_upper(54, 55, 21, 16, 5.6)
    out.append(dict(name='6 · Мягкий цветок', desc='Пятилепестковая «мягкая» форма Material 3 в розово-фиолетовых тонах.',
                    bg='#4F378A', layers=[(blob, '#FFD8E4'), (m, '#633B48')], mono=blob.difference(m)))
    return out


def svg_icon(v, size=432, mono=None):
    if mono:
        bgc, fg = mono
        inner = f'<path d="{path(v["mono"])}" fill="{fg}" fill-rule="evenodd"/>'
    else:
        bgc = v['bg']
        inner = ''.join(f'<path d="{path(g)}" fill="{c}" fill-rule="evenodd"/>' for g, c in v['layers'])
    return (f'<svg xmlns="http://www.w3.org/2000/svg" width="{size}" height="{size}" viewBox="0 0 108 108">'
            f'<rect width="108" height="108" fill="{bgc}"/>{inner}</svg>')


def icon_div(v, size, radius, mono=None):
    if mono:
        bgc, fg = mono
        inner = f'<rect x="0" y="0" width="108" height="108" fill="{bgc}"/><path d="{path(v["mono"])}" fill="{fg}" fill-rule="evenodd"/>'
    else:
        inner = f'<rect x="0" y="0" width="108" height="108" fill="{v["bg"]}"/>' + ''.join(
            f'<path d="{path(g)}" fill="{c}" fill-rule="evenodd"/>' for g, c in v['layers'])
    return (f'<div style="width: {size}px; height: {size}px; border-radius: {radius}; overflow: hidden; flex: none">'
            f'<svg width="{size}" height="{size}" viewBox="18 18 72 72" role="img" aria-label="Иконка MGram">{inner}</svg></div>')


TPL = '''<!doctype html>
<html lang="ru">
<head>
<meta charset="utf-8">
<title>Логотип MGram 2.0 — {name}</title>
<script src="./support.js"></script>
</head>
<body>
<x-dc>
<helmet>
<link rel="stylesheet" href="https://fonts.googleapis.com/css2?family=Roboto+Flex:opsz,wght@8..144,400;8..144,500;8..144,800&amp;display=swap">
<style>
body{{margin:0}}
</style>
</helmet>
<div style="width: 420px; height: 640px; box-sizing: border-box; padding: 28px; background: #141218; font-family: 'Roboto Flex', Roboto, system-ui, sans-serif; color: #E6E0E9; display: flex; flex-direction: column; gap: 18px">
  <div style="display: flex; flex-direction: column; gap: 6px">
    <h1 style="margin: 0; font-size: 26px; font-weight: 800">{name}</h1>
    <p style="margin: 0; font-size: 14px; line-height: 1.4; color: #CAC4D0">{desc}</p>
  </div>
  <div style="height: 236px; border-radius: 28px; background: #1D1B20; display: flex; align-items: center; justify-content: center">
    {big}
  </div>
  <div style="display: flex; flex-direction: column; gap: 10px">
    <span style="font-size: 13px; font-weight: 500; color: #CFBCFF">Формы иконки на разных телефонах</span>
    <div style="display: flex; justify-content: space-between">{shapes}</div>
  </div>
  <div style="display: flex; flex-direction: column; gap: 10px">
    <span style="font-size: 13px; font-weight: 500; color: #CFBCFF">Тематическая иконка · название</span>
    <div style="display: flex; align-items: center; gap: 14px">
      {monoLight}{monoDark}
      <div style="flex: 1; height: 64px; border-radius: 20px; background: #2B2930; display: flex; align-items: center; gap: 10px; padding: 0 14px">
        {small}<span style="font-size: 24px; font-weight: 800; letter-spacing: -0.3px; color: #E6E0E9">MGram</span>
      </div>
    </div>
  </div>
</div>
</x-dc>
<script type="text/x-dc" data-dc-script data-props='{{"$preview":{{"width":420,"height":640}}}}'>
class Component extends DCLogic {{
  renderVals() {{
    return {{}};
  }}
}}
</script>
</body>
</html>
'''


def main():
    out_dir = os.path.join(HERE, 'v2')
    os.makedirs(out_dir, exist_ok=True)
    vs = variants()
    for i, v in enumerate(vs, start=1):
        with open(os.path.join(out_dir, f'{i}-full-108.svg'), 'w') as fp:
            fp.write(svg_icon(v))
        with open(os.path.join(out_dir, f'{i}-mono.svg'), 'w') as fp:
            fp.write(svg_icon(v, mono=('#2B2930', '#CFBCFF')))
    if '--boards' in sys.argv:
        bdir = sys.argv[sys.argv.index('--boards') + 1]
        for i, v in enumerate(vs, start=1):
            shapes = ''.join([icon_div(v, 64, '50%'), icon_div(v, 64, '30%'), icon_div(v, 64, '16px'), icon_div(v, 64, '50% 50% 50% 14px')])
            html = TPL.format(name=v['name'], desc=v['desc'], big=icon_div(v, 176, '50%'), shapes=shapes,
                              monoLight=icon_div(v, 64, '50%', mono=('#E8DEF8', '#4F378A')),
                              monoDark=icon_div(v, 64, '50%', mono=('#2B2930', '#CFBCFF')),
                              small=icon_div(v, 40, '50%'))
            with open(os.path.join(bdir, f'Logo2-{i}.dc.html'), 'w') as fp:
                fp.write(html)
            print(f'Logo2-{i}.dc.html', len(html))


if __name__ == '__main__':
    main()
