#!/usr/bin/env python3
"""MGram Dark: Telegram's Night theme recolored into the Material 3 palette of design B.

Neutral greys get a faint lavender tint and the darkest surfaces become #141218 / #1D1B20 / #2B2930;
blue accents turn lavender (#CFBCFF family). The key colors are then set exactly.
Run from the repository root: python3 tools/themes/generate_mgram_dark.py
"""
import colorsys

SRC = 'TMessagesProj/src/main/assets/night.attheme'
DST = 'TMessagesProj/src/main/assets/mgram_dark.attheme'

def parse(v):
    v = v.strip()
    if v.startswith('#'):
        return int(v[1:], 16) & 0xFFFFFFFF
    return int(v) & 0xFFFFFFFF

def to_signed(c):
    return c - (1 << 32) if c & 0x80000000 else c

def recolor(c):
    a = c >> 24
    r, g, b = ((c >> 16) & 255) / 255, ((c >> 8) & 255) / 255, (c & 255) / 255
    h, l, s = colorsys.rgb_to_hls(r, g, b)
    if s < 0.15 or max(r, g, b) - min(r, g, b) < 0.06:
        # neutral: tinted lavender grey; dark surfaces lifted to the M3 tones
        if l < 0.25:
            l = 0.06 + l * 0.6
        nh, ns = 270 / 360, (0.10 if l < 0.5 else 0.06)
        if l > 0.93:
            ns = 0.0
        h, s = nh, ns
    elif 0.50 <= h <= 0.66:
        # blue accents -> lavender
        h = 263 / 360
        if l > 0.5:
            l = min(0.88, l + 0.12)
        s = min(1.0, max(s, 0.55))
    nr, ng, nb = colorsys.hls_to_rgb(h, l, s)
    return (a << 24) | (round(nr * 255) << 16) | (round(ng * 255) << 8) | round(nb * 255)

EXACT = {
    'windowBackgroundWhite': 0xFF141218,
    'windowBackgroundGray': 0xFF0F0D13,
    'actionBarDefault': 0xFF141218,
    'actionBarDefaultSubmenuBackground': 0xFF2B2930,
    'actionBarActionModeDefault': 0xFF1D1B20,
    'chat_wallpaper': 0xFF141218,
    'chat_inBubble': 0xFF2B2930,
    'chat_inBubbleSelected': 0xFF36343B,
    'chat_outBubble': 0xFF4F378B,
    'chat_outBubbleGradient': 0xFF5B4397,
    'chat_outBubbleSelected': 0xFF5D4699,
    'chat_messageTextOut': 0xFFEADDFF,
    'chat_messagePanelBackground': 0xFF1D1B20,
    'chats_menuBackground': 0xFF1D1B20,
    'dialogBackground': 0xFF2B2930,
    'dialogBackgroundGray': 0xFF1D1B20,
    'chats_actionBackground': 0xFFCFBCFF,
    'chats_actionPressedBackground': 0xFFB69DF8,
    'chats_actionIcon': 0xFF381E72,
    'chats_unreadCounter': 0xFFCFBCFF,
    'chats_unreadCounterText': 0xFF381E72,
    'windowBackgroundWhiteBlueText': 0xFFCFBCFF,
    'windowBackgroundWhiteBlueHeader': 0xFFCFBCFF,
    'featuredStickers_addButton': 0xFFCFBCFF,
    'featuredStickers_buttonText': 0xFF381E72,
    'windowBackgroundWhiteBlackText': 0xFFE6E0E9,
    'chats_name': 0xFFE6E0E9,
    'chats_message': 0xFFCAC4D0,
    'chats_date': 0xFF938F99,
    'divider': 0xFF0F0D13,
}

def main():
    out = []
    keys = set()
    for line in open(SRC, encoding='utf-8'):
        line = line.rstrip('\n')
        if '=' not in line:
            continue
        k, v = line.split('=', 1)
        try:
            c = parse(v)
        except ValueError:
            continue
        keys.add(k)
        c = EXACT.get(k, recolor(c))
        out.append('%s=%d' % (k, to_signed(c)))
    for k, c in EXACT.items():
        if k not in keys:
            out.append('%s=%d' % (k, to_signed(c)))
    with open(DST, 'w', encoding='utf-8') as f:
        f.write('\n'.join(out) + '\n')
    print('wrote', DST, len(out), 'colors')

if __name__ == '__main__':
    main()
