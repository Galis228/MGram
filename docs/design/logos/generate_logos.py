import math, json, os
OUT='/tmp/claude-0/s/031113825543/scratchpad/m3/project'

def f(v): return ('%.1f' % v).rstrip('0').rstrip('.')

def cookie(cx, cy, R, amp, n, steps=180):
    pts=[]
    for i in range(steps):
        t=2*math.pi*i/steps
        r=R+amp*math.cos(n*t)
        pts.append((cx+r*math.cos(t-math.pi/2), cy+r*math.sin(t-math.pi/2)))
    return 'M'+' L'.join(f(x)+','+f(y) for x,y in pts)+'Z'

def bubble(x0,y0,x1,y1,r,tail=True):
    # rounded rect with tail at bottom-left
    p=f"M{f(x0+r)},{f(y0)}H{f(x1-r)}A{f(r)},{f(r)} 0 0,1 {f(x1)},{f(y0+r)}V{f(y1-r)}A{f(r)},{f(r)} 0 0,1 {f(x1-r)},{f(y1)}"
    if tail:
        p+=f"H{f(x0+r+6)}L{f(x0+2)},{f(y1+9)}V{f(y1-2)}A{f(r)},{f(r)} 0 0,1 {f(x0)},{f(y1-r)}"
    else:
        p+=f"H{f(x0+r)}A{f(r)},{f(r)} 0 0,1 {f(x0)},{f(y1-r)}"
    p+=f"V{f(y0+r)}A{f(r)},{f(r)} 0 0,1 {f(x0+r)},{f(y0)}Z"
    return p

def mletter(cx, cy, w, h, s):
    # geometric M, stroke thickness s, centered at cx,cy
    x0=cx-w/2; x1=cx+w/2; y0=cy-h/2; y1=cy+h/2; mid=cx; vy=y0+h*0.55
    return (f"M{f(x0)},{f(y1)}V{f(y0)}H{f(x0+s)}L{f(mid)},{f(vy-s*0.2)}L{f(x1-s)},{f(y0)}H{f(x1)}V{f(y1)}H{f(x1-s)}"
            f"V{f(y0+h*0.42)}L{f(mid)},{f(vy+s*0.9)}L{f(x0+s)},{f(y0+h*0.42)}V{f(y1)}Z")

logos=[]
def rrect(x0,y0,x1,y1,r):
    return (f"M{f(x0+r)},{f(y0)}H{f(x1-r)}A{f(r)},{f(r)} 0 0,1 {f(x1)},{f(y0+r)}V{f(y1-r)}A{f(r)},{f(r)} 0 0,1 {f(x1-r)},{f(y1)}"
            f"H{f(x0+r)}A{f(r)},{f(r)} 0 0,1 {f(x0)},{f(y1-r)}V{f(y0+r)}A{f(r)},{f(r)} 0 0,1 {f(x0+r)},{f(y0)}Z")
def tbubble(x0,y0,x1,y1,r):
    # rounded rect + tail at bottom-left (union through nonzero)
    return rrect(x0,y0,x1,y1,r)+f" M{f(x0+3)},{f(y1-12)}L{f(x0+20)},{f(y1-1)}L{f(x0+3)},{f(y1+10)}Z"
# layer: (path, colorRole, stroke)  roles: fg (main glyph), fg2, cut (shows background)
b1=tbubble(30,30,78,70,14); m1=mletter(54,50,24,20,5.5)
logos.append(dict(file='Logo-1.dc.html', name='1 · Пузырь M', desc='Развитие текущей иконки: мягкое облачко с геометрической M, светлый лавандовый фон.',
  bg='#CFBCFF', layers=[(b1,'#381E72',None),(m1,'#CFBCFF',None)], mono=[(b1,'fg',None),(m1,'bg',None)]))
c2=cookie(54,54,26,2.6,9); m2=mletter(54,55,22,19,5.2)
logos.append(dict(file='Logo-2.dc.html', name='2 · Печенье', desc='Фирменная волнистая форма Material 3 Expressive с M внутри, как у иконок Android 16.',
  bg='#4F378A', layers=[(c2,'#CFBCFF',None),(m2,'#381E72',None)], mono=[(c2,'fg',None),(m2,'bg',None)]))
back=rrect(46,26,82,58,13); front=tbubble(26,42,66,76,14); m3=mletter(46,59,20,16,4.6)
logos.append(dict(file='Logo-3.dc.html', name='3 · Диалог', desc='Два облачка — разговор: розовое сзади, лавандовое с M спереди. Тёмный фон как в интерфейсе B.',
  bg='#211F26', layers=[(back,'#FFD8E4',None),(front,'#CFBCFF','#211F26'),(m3,'#381E72',None)],
  mono=[(back,'fg',None),(front,'fg','bg'),(m3,'bg',None)]))
gx0,gx1,gy0,gy1=32,76,28,72
step=(gx1-gx0)/3
wave=''.join(f"Q{f(gx1-(i+0.5)*step)},{f(gy1+9)} {f(gx1-(i+1)*step)},{f(gy1)}" for i in range(3))
ghost=f"M{f(gx0)},{f(gy0+22)}A22,22 0 0,1 {f(gx1)},{f(gy0+22)}V{f(gy1)}{wave}Z"
eyes="M45,47m-4.5,0a4.5,5.5 0 1,0 9,0a4.5,5.5 0 1,0 -9,0Z M63,47m-4.5,0a4.5,5.5 0 1,0 9,0a4.5,5.5 0 1,0 -9,0Z"
logos.append(dict(file='Logo-4.dc.html', name='4 · Призрак', desc='Отсылка к режиму «призрак»: дружелюбное привидение-облачко. Самый узнаваемый и игривый вариант.',
  bg='#6A3DE8', layers=[(ghost,'#FFFFFF',None),(eyes,'#6A3DE8',None)], mono=[(ghost,'fg',None),(eyes,'bg',None)]))

def icon(L, size, radius, mono=None):
    def lay(p, fill, stroke):
        st=f' stroke="{stroke}" stroke-width="3" paint-order="stroke"' if stroke else ''
        return f'<path d="{p}" fill="{fill}"{st}/>'
    if mono:
        bgc, fg = mono
        col={'fg':fg,'bg':bgc}
        inner=f'<rect x="0" y="0" width="108" height="108" fill="{bgc}"/>'+''.join(lay(p,col[r],col[s] if s else None) for p,r,s in L['mono'])
    else:
        inner=f'<rect x="0" y="0" width="108" height="108" fill="{L["bg"]}"/>'+''.join(lay(p,c,s) for p,c,s in L['layers'])
    return (f'<div style="width: {size}px; height: {size}px; border-radius: {radius}; overflow: hidden; flex: none">'
            f'<svg width="{size}" height="{size}" viewBox="18 18 72 72" role="img" aria-label="Иконка MGram">{inner}</svg></div>')

TPL='''<!doctype html>
<html lang="ru">
<head>
<meta charset="utf-8">
<title>Логотип MGram — {name}</title>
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
        {small}<span style="font-size: 24px; font-weight: 800; letter-spacing: -0.3px; color: {word}">MGram</span>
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
for L in logos:
    shapes=''.join([icon(L,64,'50%'), icon(L,64,'30%'), icon(L,64,'16px'), icon(L,64,'50% 50% 50% 14px')])
    html=TPL.format(name=L['name'], desc=L['desc'], big=icon(L,176,'50%'), shapes=shapes,
        monoLight=icon(L,64,'50%',mono=('#E8DEF8','#4F378A')), monoDark=icon(L,64,'50%',mono=('#2B2930','#CFBCFF')),
        small=icon(L,40,'50%'), word='#E6E0E9')
    open(os.path.join(OUT,L['file']),'w').write(html)
    print(L['file'], len(html))
