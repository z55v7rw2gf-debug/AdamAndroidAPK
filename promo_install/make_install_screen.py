#!/usr/bin/env python3
"""Собирает видео «Как установить Адама на Android» в стиле записи экрана Samsung (One UI)."""

import math
import os
import subprocess
import time

from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = os.path.dirname(os.path.abspath(__file__))
REPO = os.path.dirname(ROOT)
OUT = os.path.join(REPO, "promo_install_out")
os.makedirs(OUT, exist_ok=True)

W, H = 1080, 1920
FPS = 30

FONT_DIR = "/usr/share/fonts/truetype/dejavu"
SANS = os.path.join(FONT_DIR, "DejaVuSans.ttf")
SANS_B = os.path.join(FONT_DIR, "DejaVuSans-Bold.ttf")
SERIF = os.path.join(FONT_DIR, "DejaVuSerif-Bold.ttf")

# Adam app colors
ADAM_BG = (5, 21, 16)
ADAM_PANEL = (13, 37, 27)
ADAM_TEXT = (244, 241, 234)
GOLD = (233, 195, 117)
MUTED = (150, 152, 143)

# One UI light colors
UI_BG = (247, 248, 250)
UI_CARD = (255, 255, 255)
UI_TEXT = (24, 26, 30)
UI_GREY = (116, 121, 130)
UI_LINE = (228, 231, 236)
UI_BLUE = (44, 105, 224)
UI_RED = (224, 108, 108)

SCENES = [
    {"voice": "Ассаламу алейкум! Это Адам — мусульманский помощник. Сейчас по шагам расскажу, как скачать и установить его на Андроид."},
    {"voice": "Шаг первый. Откройте ссылку в описании под роликом — она ведёт на страницу скачивания Адама. Прокрутите вниз до раздела файлов и нажмите на файл Adam точка apk."},
    {"voice": "Шаг второй. Подтвердите скачивание и дождитесь окончания загрузки. После этого файл появится в папке Загрузки или в уведомлении о загрузке."},
    {"voice": "Шаг третий. Нажмите на скачанный файл. Телефон попросит разрешить установку приложений из этого источника — включите переключатель, нажмите Назад и снова откройте файл."},
    {"voice": "Шаг четвёртый. Нажмите Установить. Если появится предупреждение об установке из неизвестного источника, выберите Всё равно установить. Когда установка завершится, нажмите Открыть."},
    {"voice": "Шаг пятый. Выберите свой город для намаза и разрешите уведомления. Тогда Адам будет напоминать о времени каждого намаза и включать азан."},
    {"voice": "Внутри Адама: время намаза, настоящий азан, дуа с транскрипцией, хадисы, тасбих, мусульманский календарь и напоминание о суре Аль-Кахф по пятницам. Всё бесплатно."},
    {"voice": "Вот и всё! Ссылка на скачивание — в описании под роликом. Баракаллаху фикум!"},
]

CACHE = {}


def F(path, size):
    return ImageFont.truetype(path, int(size))


def clamp(v, a=0.0, b=1.0):
    return max(a, min(b, v))


def ease(v):
    v = clamp(v)
    return v * v * (3 - 2 * v)


def pp(f, a, b):
    if b <= a:
        return 1.0 if f >= b else 0.0
    return clamp((f - a) / (b - a))


def lerp(a, b, k):
    return a + (b - a) * k


def lerp_color(c1, c2, k):
    return tuple(int(round(lerp(c1[i], c2[i], k))) for i in range(3))


def ctext(d, cx, y, s, font, fill):
    w = d.textlength(s, font=font)
    d.text((cx - w / 2, y), s, font=font, fill=fill)
    return w


def rtext(d, rx, y, s, font, fill):
    w = d.textlength(s, font=font)
    d.text((rx - w, y), s, font=font, fill=fill)
    return w


def wrap(d, s, font, maxw):
    lines = []
    cur = ""
    for word in s.split():
        t = (cur + " " + word).strip()
        if not cur or d.textlength(t, font=font) <= maxw:
            cur = t
        else:
            lines.append(cur)
            cur = word
    if cur:
        lines.append(cur)
    return lines


def cwrap(d, cx, y, s, font, fill, maxw, gap=8):
    lines = wrap(d, s, font, maxw)
    lh = font.size + gap
    for line in lines:
        ctext(d, cx, y, line, font, fill)
        y += lh
    return y


def lwrap(d, x, y, s, font, fill, maxw, gap=8):
    lines = wrap(d, s, font, maxw)
    lh = font.size + gap
    for line in lines:
        d.text((x, y), line, font=font, fill=fill)
        y += lh
    return y


def spaced(d, s, x, y, font, fill, spacing):
    for ch in s:
        d.text((x, y), ch, font=font, fill=fill)
        x += d.textlength(ch, font=font) + spacing


def star_points(cx, cy, outer, inner, points=8):
    pts = []
    for i in range(points * 2):
        r = outer if i % 2 == 0 else inner
        a = math.radians(-90 + i * (180.0 / points))
        pts.append((cx + r * math.cos(a), cy + r * math.sin(a)))
    return pts


def status_bar(im, dark_bg=False):
    d = ImageDraw.Draw(im)
    fg = (255, 255, 255) if dark_bg else (28, 31, 36)
    d.text((48, 22), "14:32", font=F(SANS_B, 30), fill=fg)
    x = W - 330
    for i in range(4):
        h = 12 + i * 8
        d.rounded_rectangle([x + i * 14, 62 - h, x + i * 14 + 9, 62], radius=3, fill=fg)
    wx, wy = W - 226, 58
    for r in (14, 26, 38):
        d.arc([wx - r, wy - r, wx + r, wy + r], start=225, end=315, fill=fg, width=5)
    d.ellipse([wx - 5, wy - 5, wx + 5, wy + 5], fill=fg)
    bx = W - 148
    d.rounded_rectangle([bx, 34, bx + 72, 64], radius=9, outline=fg, width=4)
    d.rounded_rectangle([bx + 8, 42, bx + 50, 56], radius=3, fill=fg)
    d.rounded_rectangle([bx + 74, 44, bx + 80, 54], radius=2, fill=fg)


def gesture_bar(im, dark_bg=False):
    d = ImageDraw.Draw(im)
    fg = (235, 239, 237) if dark_bg else (50, 54, 62)
    d.rounded_rectangle([W / 2 - 150, H - 34, W / 2 + 150, H - 24], radius=5, fill=fg)


def with_overlay(im, draw_cb):
    layer = Image.new("RGBA", im.size, (0, 0, 0, 0))
    draw_cb(ImageDraw.Draw(layer))
    return Image.alpha_composite(im.convert("RGBA"), layer).convert("RGB")


def with_touch(im, x, y, p):
    def cb(d):
        r = 46 + 26 * p
        alpha = int(170 * (1 - p * 0.6))
        d.ellipse([x - r, y - r, x + r, y + r], fill=(255, 255, 255, 60), outline=(255, 255, 255, alpha), width=6)
        d.ellipse([x - 18, y - 18, x + 18, y + 18], fill=(255, 255, 255, int(200 * (1 - p * 0.35))))
    return with_overlay(im, cb)


def dim(im, alpha=140):
    layer = Image.new("RGBA", im.size, (0, 0, 0, alpha))
    return Image.alpha_composite(im.convert("RGBA"), layer).convert("RGB")


def adam_icon(size):
    s = size * 2
    im = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    bg = (10, 40, 28)
    gold = GOLD
    d.rounded_rectangle([0, 0, s - 1, s - 1], radius=int(s * 0.22), fill=bg)
    r = int(s * 0.30)
    cx, cy = s * 0.47, s * 0.52
    d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=gold)
    ix, iy, ir = cx + r * 0.42, cy - r * 0.30, r * 0.82
    d.ellipse([ix - ir, iy - ir, ix + ir, iy + ir], fill=bg)
    pts = star_points(s * 0.70, s * 0.34, s * 0.075, s * 0.032, 5)
    d.polygon(pts, fill=gold)
    return im.resize((size, size), Image.LANCZOS)


def internet_icon(size):
    s = size * 2
    im = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.rounded_rectangle([0, 0, s - 1, s - 1], radius=int(s * 0.24), fill=(76, 88, 240))
    white = (255, 255, 255, 255)
    cx, cy, r = s * 0.5, s * 0.5, s * 0.22
    d.ellipse([cx - r, cy - r, cx + r, cy + r], outline=white, width=int(s * 0.055))
    d.ellipse([s * 0.17, s * 0.39, s * 0.83, s * 0.61], outline=white, width=int(s * 0.05))
    return im.resize((size, size), Image.LANCZOS)


def simple_icon(size, bg, kind):
    s = size * 2
    im = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.rounded_rectangle([0, 0, s - 1, s - 1], radius=int(s * 0.24), fill=bg)
    white = (255, 255, 255, 255)
    if kind == "phone":
        d.arc([s * 0.24, s * 0.18, s * 0.78, s * 0.9], start=195, end=345, fill=white, width=int(s * 0.09))
        d.ellipse([s * 0.20, s * 0.16, s * 0.36, s * 0.32], fill=white)
        d.ellipse([s * 0.66, s * 0.16, s * 0.82, s * 0.32], fill=white)
    elif kind == "message":
        d.rounded_rectangle([s * 0.18, s * 0.22, s * 0.82, s * 0.68], radius=int(s * 0.14), fill=white)
        d.polygon([(s * 0.32, s * 0.66), (s * 0.32, s * 0.84), (s * 0.5, s * 0.66)], fill=white)
        for i in range(3):
            d.ellipse([s * (0.32 + i * 0.14), s * 0.42, s * (0.40 + i * 0.14), s * 0.5], fill=bg)
    elif kind == "camera":
        d.rounded_rectangle([s * 0.14, s * 0.32, s * 0.86, s * 0.78], radius=int(s * 0.1), fill=white)
        d.rectangle([s * 0.34, s * 0.22, s * 0.62, s * 0.34], fill=white)
        d.ellipse([s * 0.36, s * 0.4, s * 0.64, s * 0.68], fill=bg)
        d.ellipse([s * 0.45, s * 0.49, s * 0.55, s * 0.59], fill=white)
    elif kind == "gallery":
        d.rectangle([s * 0.18, s * 0.24, s * 0.82, s * 0.76], fill=(255, 255, 255, 230))
        d.polygon([(s * 0.22, s * 0.72), (s * 0.42, s * 0.48), (s * 0.56, s * 0.64), (s * 0.66, s * 0.54), (s * 0.78, s * 0.72)], fill=(255, 150, 90))
        d.ellipse([s * 0.62, s * 0.32, s * 0.72, s * 0.42], fill=(255, 200, 90))
    elif kind == "settings":
        cx, cy = s * 0.5, s * 0.5
        d.ellipse([cx - s * 0.2, cy - s * 0.2, cx + s * 0.2, cy + s * 0.2], outline=white, width=int(s * 0.07))
        d.ellipse([cx - s * 0.07, cy - s * 0.07, cx + s * 0.07, cy + s * 0.07], fill=white)
        for i in range(8):
            a = math.radians(i * 45)
            x1 = cx + math.cos(a) * s * 0.24
            y1 = cy + math.sin(a) * s * 0.24
            x2 = cx + math.cos(a) * s * 0.32
            y2 = cy + math.sin(a) * s * 0.32
            d.line([(x1, y1), (x2, y2)], fill=white, width=int(s * 0.07))
    elif kind == "clock":
        cx, cy = s * 0.5, s * 0.5
        d.ellipse([cx - s * 0.28, cy - s * 0.28, cx + s * 0.28, cy + s * 0.28], outline=white, width=int(s * 0.06))
        d.line([(cx, cy), (cx, cy - s * 0.18)], fill=white, width=int(s * 0.055))
        d.line([(cx, cy), (cx + s * 0.13, cy + s * 0.06)], fill=white, width=int(s * 0.055))
    elif kind == "calendar":
        d.rounded_rectangle([s * 0.18, s * 0.22, s * 0.82, s * 0.8], radius=int(s * 0.08), fill=white)
        d.rectangle([s * 0.18, s * 0.22, s * 0.82, s * 0.36], fill=(226, 80, 80))
        ctext(d, s * 0.5, s * 0.38, "23", F(SANS_B, int(s * 0.28)), (40, 42, 46))
    elif kind == "weather":
        d.ellipse([s * 0.3, s * 0.22, s * 0.66, s * 0.58], fill=(255, 210, 80))
        d.ellipse([s * 0.22, s * 0.46, s * 0.64, s * 0.76], fill=white)
        d.ellipse([s * 0.44, s * 0.4, s * 0.82, s * 0.76], fill=white)
    return im.resize((size, size), Image.LANCZOS)


def home_base(has_adam=False):
    key = "home_adam" if has_adam else "home"
    if key in CACHE:
        return CACHE[key]
    small = Image.new("RGB", (135, 240), (10, 38, 32))
    sd = ImageDraw.Draw(small)
    sd.ellipse([55, -40, 190, 95], fill=(22, 84, 78))
    sd.ellipse([-40, 110, 80, 230], fill=(16, 62, 74))
    sd.ellipse([90, 150, 220, 280], fill=(10, 48, 44))
    sd.ellipse([40, 40, 110, 110], fill=(18, 70, 62))
    im = small.filter(ImageFilter.GaussianBlur(16)).resize((W, H), Image.BICUBIC)
    d = ImageDraw.Draw(im)

    close = lambda x: 1.0 if x < 0.6 else 0.0  # unused
    status_bar(im, dark_bg=True)

    # clock widget
    ctext(d, W / 2, 170, "14:32", F(SANS_B, 150), (255, 255, 255))
    ctext(d, W / 2, 350, "Вторник, 23 декабря", F(SANS, 40), (230, 236, 233))

    icons = [
        ("Телефон", (46, 125, 60), "phone"),
        ("Сообщения", (30, 118, 214), "message"),
        ("Камера", (52, 56, 63), "camera"),
        ("Галерея", (214, 92, 120), "gallery"),
        ("Настройки", (90, 100, 112), "settings"),
        ("Часы", (34, 40, 48), "clock"),
        ("Календарь", (240, 242, 246), "calendar"),
    ]
    cells = []
    for name, bg, kind in icons:
        cells.append((name, bg, kind))
    if has_adam:
        cells.append(("Адам", None, "adam"))
    else:
        cells.append(("Погода", (38, 126, 216), "weather"))

    for idx, (name, bg, kind) in enumerate(cells):
        col = idx % 4
        row = idx // 4
        cx = 180 + col * 240
        top = 560 + row * 300
        if kind == "adam":
            ic = adam_icon(132)
        elif kind == "weather":
            ic = simple_icon(132, bg, kind)
        else:
            ic = simple_icon(132, bg, kind)
        im.paste(ic, (int(cx - 66), top), ic)
        ctext(d, cx, top + 148, name, F(SANS, 30), (240, 244, 242))

    dock_icons = [
        ("phone", (46, 125, 60), "phone"),
        ("message", (30, 118, 214), "message"),
        ("internet", None, "internet"),
        ("camera", (52, 56, 63), "camera"),
    ]
    for i, (_, bg, kind) in enumerate(dock_icons):
        cx = 180 + i * 240
        ic = internet_icon(132) if kind == "internet" else simple_icon(132, bg, kind)
        im.paste(ic, (int(cx - 66), 1460), ic)

    gesture_bar(im, dark_bg=True)
    CACHE[key] = im
    return im


HOME_INTERNET_TAP = (660, 1526)
HOME_ADAM_TAP = (900, 926)


# --- browser ---

PAGE_H = 1900
VIEW_TOP = 72
TOOLBAR_H = 214
VIEW_H = H - TOOLBAR_H - VIEW_TOP
SCROLL_TARGET = 255
APK_PAGE_Y = 1035


def github_page():
    if "gh_page" in CACHE:
        return CACHE["gh_page"]
    im = Image.new("RGB", (W, PAGE_H), (255, 255, 255))
    d = ImageDraw.Draw(im)
    ink = (31, 35, 40)
    grey = (101, 109, 118)
    blue = (9, 105, 218)
    line = (208, 215, 222)

    d.rectangle([0, 0, W, 110], fill=(246, 248, 250))
    d.text((40, 30), "GitHub", font=F(SANS_B, 46), fill=ink)
    for i in range(3):
        d.line([(W - 104, 44 + i * 16), (W - 44, 44 + i * 16)], fill=ink, width=6)
    d.line([(0, 110), (W, 110)], fill=line, width=2)

    d.text((40, 128), "z55v7rw2gf-debug / AdamAndroidAPK", font=F(SANS_B, 32), fill=ink)
    tabs = ["Code", "Issues", "Pull requests", "Actions"]
    x = 40
    for i, t in enumerate(tabs):
        f = F(SANS_B if i == 0 else SANS, 28)
        d.text((x, 188), t, font=f, fill=blue if i == 0 else grey)
        x += d.textlength(t, font=f) + 36
    d.line([(0, 246), (W, 246)], fill=line, width=2)
    d.line([(40, 246), (190, 246)], fill=blue, width=5)

    d.text((40, 276), "‹ Releases", font=F(SANS_B, 30), fill=blue)
    d.text((40, 336), "Adam APK 30", font=F(SANS_B, 58), fill=ink)
    d.rounded_rectangle([40, 430, 236, 482], radius=25, fill=(218, 251, 225), outline=(130, 195, 148), width=2)
    ctext(d, 138, 438, "Latest", F(SANS_B, 28), (26, 100, 48))
    d.text((262, 438), "build-30", font=F(SANS, 30), fill=grey)
    d.text((40, 506), "github-actions released this 23 Dec", font=F(SANS, 28), fill=grey)

    d.rounded_rectangle([40, 566, W - 40, 820], radius=18, fill=(246, 248, 250), outline=line, width=2)
    body = "build-30  ·  Add dua transcription, more hadiths, Friday Kahf reminder and Muslim calendar 1.19"
    lines = wrap(d, body, F(SANS, 30), W - 140)
    y = 592
    for ln in lines:
        d.text((70, y), ln, font=F(SANS, 30), fill=ink)
        y += 42

    d.line([(0, 870), (W, 870)], fill=line, width=2)
    d.text((40, 898), "Assets", font=F(SANS_B, 48), fill=ink)
    rtext(d, W - 40, 906, "4", F(SANS, 36), grey)

    assets = [
        ("Adam.apk", "15.8 MB", APK_PAGE_Y),
        ("Adam-Cover.png", "187 KB", APK_PAGE_Y + 150),
        ("Source code (zip)", "", APK_PAGE_Y + 300),
        ("Source code (tar.gz)", "", APK_PAGE_Y + 450),
    ]
    for name, size, cy in assets:
        top = cy - 75
        d.line([(40, top), (W - 40, top)], fill=line, width=2)
        d.rounded_rectangle([44, cy - 30, 100, cy + 32], radius=8, outline=grey, width=4)
        d.line([(54, cy - 8), (90, cy - 8)], fill=grey, width=4)
        d.line([(54, cy + 10), (82, cy + 10)], fill=grey, width=4)
        d.text((128, cy - 34), name, font=F(SANS_B, 40), fill=blue)
        if size:
            d.text((128, cy + 12), size, font=F(SANS, 28), fill=grey)

    d.text((40, 1630), "© 2026 GitHub, Inc.", font=F(SANS, 26), fill=grey)

    CACHE["gh_page"] = im
    return im


def browser_compose(page, scroll, full_page=True):
    im = Image.new("RGB", (W, H), (255, 255, 255))
    off = int(scroll)
    off = max(0, min(page.height - VIEW_H, off))
    im.paste(page.crop((0, off, W, off + VIEW_H)), (0, VIEW_TOP))
    d = ImageDraw.Draw(im)
    status_bar(im, dark_bg=False)
    tb = H - TOOLBAR_H
    d.line([(0, tb), (W, tb)], fill=UI_LINE, width=2)
    d.rounded_rectangle([36, tb + 14, W - 36, tb + 96], radius=41, fill=(242, 243, 245))
    # lock icon
    lx, ly = 76, tb + 55
    d.rounded_rectangle([lx - 12, ly - 4, lx + 12, ly + 20], radius=4, fill=(95, 99, 104))
    d.arc([lx - 9, ly - 20, lx + 9, ly + 4], start=180, end=360, fill=(95, 99, 104), width=4)
    d.text((112, tb + 34), "github.com/z55v7rw2gf-debug/…/releases/latest", font=F(SANS, 28), fill=(72, 76, 82))
    cy = tb + 146
    # back chevron
    d.line([(120, cy - 18), (98, cy), (120, cy + 18)], fill=(40, 44, 50), width=7, joint="curve")
    # forward chevron
    d.line([(336, cy - 18), (358, cy), (336, cy + 18)], fill=(180, 184, 190), width=7, joint="curve")
    # home
    d.line([(520, cy + 20), (520, cy - 2), (540, cy - 20), (560, cy - 2), (560, cy + 20)], fill=(40, 44, 50), width=6, joint="curve")
    d.line([(548, cy + 20), (548, cy + 4), (560, cy + 4)], fill=(40, 44, 50), width=6)
    # tabs
    d.rounded_rectangle([736, cy - 22, 782, cy + 22], radius=8, outline=(40, 44, 50), width=6)
    ctext(d, 759, cy - 18, "3", F(SANS_B, 26), (40, 44, 50))
    # menu
    for i in range(3):
        d.line([(930, cy - 16 + i * 16), (984, cy - 16 + i * 16)], fill=(40, 44, 50), width=6)
    gesture_bar(im, dark_bg=False)
    return im


def release_page_base(scroll=0):
    key = ("browser", int(scroll))
    if key not in CACHE:
        CACHE[key] = browser_compose(github_page(), scroll)
    return CACHE[key]


# --- notification card ---

CARD_Y = 96


def notification_card(im, progress, completed):
    def cb(d):
        d.rounded_rectangle([42, CARD_Y + 12, W - 30, CARD_Y + 246], radius=40, fill=(0, 0, 0, 70))
        d.rounded_rectangle([36, CARD_Y, W - 36, CARD_Y + 232], radius=36, fill=(252, 252, 253, 250))
        d.ellipse([66, CARD_Y + 52, 178, CARD_Y + 164], fill=UI_BLUE + (255,))
        cx, cy = 122, CARD_Y + 104
        d.line([(cx, cy - 26), (cx, cy + 10)], fill=(255, 255, 255, 255), width=9)
        d.line([(cx - 17, cy - 4), (cx, cy + 12)], fill=(255, 255, 255, 255), width=9)
        d.line([(cx + 17, cy - 4), (cx, cy + 12)], fill=(255, 255, 255, 255), width=9)
        d.line([(cx - 25, cy + 26), (cx + 25, cy + 26)], fill=(255, 255, 255, 255), width=8)
        d.text((200, CARD_Y + 44), "Adam.apk", font=F(SANS_B, 36), fill=(24, 26, 30, 255))
        if completed:
            sub = "Загрузка завершена · 15.8 МБ"
        else:
            sub = "Загрузка файла… %d%%" % int(progress * 100)
        d.text((200, CARD_Y + 96), sub, font=F(SANS, 27), fill=(108, 113, 122, 255))
        if not completed:
            x1, x2, yb = 200, W - 76, CARD_Y + 156
            d.rounded_rectangle([x1, yb, x2, yb + 16], radius=8, fill=(226, 230, 236, 255))
            w = int((x2 - x1) * clamp(progress))
            if w > 16:
                d.rounded_rectangle([x1, yb, x1 + w, yb + 16], radius=8, fill=UI_BLUE + (255,))
        else:
            bx1, bx2, by1, by2 = W - 262, W - 66, CARD_Y + 74, CARD_Y + 146
            d.rounded_rectangle([bx1, by1, bx2, by2], radius=36, fill=UI_BLUE + (255,))
            ctext(d, (bx1 + bx2) / 2, by1 + 18, "Открыть", F(SANS_B, 30), (255, 255, 255, 255))
    return with_overlay(im, cb)


OPEN_BTN = (W - 164, CARD_Y + 110)


def browser_completed_base():
    if "browser_done" in CACHE:
        return CACHE["browser_done"]
    base = release_page_base(SCROLL_TARGET)
    done = notification_card(base, 1.0, True)
    CACHE["browser_done"] = done
    return done


# --- installer / permission screens ---

TOGGLE_TAP = (958, 360)
BACK_TAP = (76, 152)


def permission_screen_base(on):
    key = "permission_on" if on else "permission_off"
    if key in CACHE:
        return CACHE[key]
    im = Image.new("RGB", (W, H), UI_BG)
    d = ImageDraw.Draw(im)
    status_bar(im, dark_bg=False)
    d.line([(86, 132), (60, 158), (86, 184)], fill=UI_TEXT, width=8, joint="curve")
    d.text((126, 132), "Установка неизвестных приложений", font=F(SANS_B, 36), fill=UI_TEXT)

    d.rounded_rectangle([32, 252, W - 32, 472], radius=32, fill=UI_CARD)
    ic = internet_icon(104)
    im.paste(ic, (66, 310), ic)
    d.text((196, 316), "Интернет", font=F(SANS_B, 34), fill=UI_TEXT)
    d.text((196, 368), "Samsung Internet", font=F(SANS, 26), fill=UI_GREY)

    x1, y1, x2, y2 = 892, 328, 1016, 392
    d.rounded_rectangle([x1, y1, x2, y2], radius=32, fill=UI_BLUE if on else (198, 203, 210))
    kn = 56
    kx = (x2 - kn - 4) if on else (x1 + 4)
    ky = (y1 + y2 - kn) // 2
    d.ellipse([kx, ky, kx + kn, ky + kn], fill=(255, 255, 255))

    d.text((64, 530), "Разрешить установку приложений из этого источника", font=F(SANS, 30), fill=(104, 110, 118))
    d.text((64, 590), "Приложения из этого источника будут устанавливаться", font=F(SANS, 27), fill=UI_GREY)
    d.text((64, 632), "на ваш телефон без дополнительной проверки.", font=F(SANS, 27), fill=UI_GREY)
    gesture_bar(im, dark_bg=False)
    CACHE[key] = im
    return im


def install_prompt_base():
    if "prompt" in CACHE:
        return CACHE["prompt"]
    base = dim(browser_completed_base(), 130)
    d = ImageDraw.Draw(base)
    d.rounded_rectangle([0, 1150, W, H], radius=56, fill=(250, 250, 252))
    ic = adam_icon(156)
    base.paste(ic, (int(W / 2 - 78), 1198), ic)
    ctext(d, W / 2, 1376, "Adam", F(SANS_B, 44), UI_TEXT)
    ctext(d, W / 2, 1440, "Установить приложение?", F(SANS, 34), UI_GREY)
    ctext(d, W / 2, 1492, "Приложение из неизвестного источника", F(SANS, 26), (150, 154, 162))
    d.text((540, 1640), "Отмена", font=F(SANS_B, 34), fill=UI_BLUE)
    d.text((792, 1640), "Установить", font=F(SANS_B, 34), fill=UI_BLUE)
    gesture_bar(base, dark_bg=False)
    CACHE["prompt"] = base
    return base


PROMPT_INSTALL_TAP = (868, 1660)
PROMPT_CANCEL_TAP = (604, 1660)


def warning_base():
    if "warning" in CACHE:
        return CACHE["warning"]
    base = dim(browser_completed_base(), 140)
    im = base
    d = ImageDraw.Draw(im)
    d.rounded_rectangle([90, 620, W - 90, 1220], radius=44, fill=(252, 252, 253))
    y = cwrap(d, W / 2, 682, "Установить приложение из неизвестного источника?", F(SANS_B, 36), UI_TEXT, W - 180 - 110, 10)
    y = cwrap(d, W / 2, y + 18, "Приложение Adam не проверено в Play Маркете. Всё равно установить?", F(SANS, 29), UI_GREY, W - 180 - 110, 10)
    d.text((408, 1128), "Отмена", font=F(SANS_B, 32), fill=UI_BLUE)
    d.text((614, 1128), "Всё равно установить", font=F(SANS_B, 32), fill=UI_BLUE)
    gesture_bar(im, dark_bg=False)
    CACHE["warning"] = im
    return im


WARN_TAP = (790, 1147)


def installing_base():
    if "installing" in CACHE:
        return CACHE["installing"]
    im = Image.new("RGB", (W, H), UI_BG)
    d = ImageDraw.Draw(im)
    status_bar(im, dark_bg=False)
    ic = adam_icon(220)
    im.paste(ic, (int(W / 2 - 110), 590), ic)
    ctext(d, W / 2, 846, "Adam", F(SANS_B, 46), UI_TEXT)
    ctext(d, W / 2, 920, "Установка…", F(SANS, 32), UI_GREY)
    d.rounded_rectangle([240, 1020, W - 240, 1048], radius=14, fill=(225, 228, 232))
    gesture_bar(im, dark_bg=False)
    CACHE["installing"] = im
    return im


def installing_frame(f, a=0.26, b=0.62):
    im = installing_base().copy()
    d = ImageDraw.Draw(im)
    p = ease(pp(f, a, b))
    x1, x2 = 240, W - 240
    d.rounded_rectangle([x1, 1020, x2, 1048], radius=14, fill=(225, 228, 232))
    w = int((x2 - x1) * p)
    if w > 28:
        d.rounded_rectangle([x1, 1020, x1 + w, 1048], radius=14, fill=UI_BLUE)
    ctext(d, W / 2, 1082, "%d%%" % int(p * 100), F(SANS_B, 30), UI_GREY)
    return im


def installed_base():
    if "installed" in CACHE:
        return CACHE["installed"]
    im = Image.new("RGB", (W, H), UI_BG)
    d = ImageDraw.Draw(im)
    status_bar(im, dark_bg=False)
    ic = adam_icon(220)
    im.paste(ic, (int(W / 2 - 110), 560), ic)
    ctext(d, W / 2, 824, "Приложение установлено", F(SANS_B, 42), UI_TEXT)
    ctext(d, W / 2, 890, "Adam", F(SANS, 30), UI_GREY)
    d.rounded_rectangle([110, 1530, 510, 1640], radius=55, outline=UI_BLUE, width=4)
    ctext(d, 310, 1558, "Готово", F(SANS_B, 34), UI_BLUE)
    d.rounded_rectangle([570, 1530, 970, 1640], radius=55, fill=UI_BLUE)
    ctext(d, 770, 1558, "Открыть", F(SANS_B, 34), (255, 255, 255))
    gesture_bar(im, dark_bg=False)
    CACHE["installed"] = im
    return im


INSTALLED_OPEN_TAP = (770, 1585)


# --- Adam app screens ---

TAB_TITLES = ["Намаз", "Хадисы", "Тасбих", "Дуа"]
TAB_X = [135, 405, 675, 945]
TAB_ICON_Y = 1752
TAB_LABEL_Y = 1808


def app_header(im, city="Назрань"):
    d = ImageDraw.Draw(im)
    status_bar(im, dark_bg=True)
    # small crescent + star
    cx, cy, r = 80, 142, 24
    d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=GOLD)
    ir = r * 0.82
    ix, iy = cx + r * 0.42, cy - r * 0.30
    d.ellipse([ix - ir, iy - ir, ix + ir, iy + ir], fill=ADAM_BG)
    d.polygon(star_points(cx + r * 1.5, cy - r * 0.8, 10, 4, 5), fill=GOLD)
    spaced(d, "АДАМ", 140, 122, F(SANS_B, 30), GOLD, 9)
    rtext(d, W - 150, 124, city, F(SANS, 28), ADAM_TEXT)
    gx, gy = W - 80, 142
    d.ellipse([gx - 34, gy - 34, gx + 34, gy + 34], fill=ADAM_PANEL)
    d.ellipse([gx - 13, gy - 13, gx + 13, gy + 13], outline=GOLD, width=5)
    for i in range(8):
        a = math.radians(i * 45)
        d.line(
            [(gx + math.cos(a) * 17, gy + math.sin(a) * 17), (gx + math.cos(a) * 25, gy + math.sin(a) * 25)],
            fill=GOLD,
            width=5,
        )


def app_tabbar(im, active):
    d = ImageDraw.Draw(im)
    d.rectangle([0, 1700, W, 1880], fill=(8, 28, 21))
    d.line([(0, 1700), (W, 1700)], fill=(30, 56, 44), width=2)
    for i, title in enumerate(TAB_TITLES):
        cx = TAB_X[i]
        color = GOLD if i == active else (150, 154, 148)
        pts = star_points(cx, TAB_ICON_Y, 17, 7, 8)
        if i == active:
            d.polygon(pts, fill=GOLD)
        else:
            d.line(pts + [pts[0]], fill=color, width=4)
        ctext(d, cx, TAB_LABEL_Y, title, F(SANS_B if i == active else SANS, 26), color)
    gesture_bar(im, dark_bg=True)


def prayer_base(city="Назрань"):
    key = "prayer_" + city
    if key in CACHE:
        return CACHE[key]
    im = Image.new("RGB", (W, H), ADAM_BG)
    app_header(im, city)
    d = ImageDraw.Draw(im)
    d.rounded_rectangle([40, 236, W - 40, 596], radius=32, fill=ADAM_PANEL)
    ctext(d, W / 2, 282, "До намаза «Магриб»", F(SANS, 30), (170, 176, 170))
    ctext(d, W / 2, 356, "02:14:37", F(SANS_B, 104), GOLD)
    ctext(d, W / 2, 500, "Магриб · 19:24", F(SANS_B, 38), ADAM_TEXT)

    d.rounded_rectangle([40, 628, W - 40, 1508], radius=32, fill=ADAM_PANEL)
    times = [
        ("Фаджр", "05:12"),
        ("Зухр", "12:45"),
        ("Аср", "16:02"),
        ("Магриб", "19:24"),
        ("Иша", "20:58"),
    ]
    for i, (name, tm) in enumerate(times):
        y = 664 + i * 162
        if i == 3:
            d.rounded_rectangle([64, y - 12, W - 64, y + 126], radius=22, fill=(20, 54, 38))
        d.text((100, y + 20), name, font=F(SANS_B, 34), fill=ADAM_TEXT)
        rtext(d, W - 100, y + 20, tm, font=F(SANS_B, 36), fill=GOLD)
        if i < len(times) - 1:
            d.line([(100, y + 138), (W - 100, y + 138)], fill=(28, 54, 42), width=2)

    app_tabbar(im, 0)
    CACHE[key] = im
    return im


HADITHS = [
    "Поистине, дела оцениваются по намерениям, и каждому человеку достанется лишь то, что он намеревался обрести.",
    "Никто из вас по-настоящему не уверует, пока не полюбит для своего брата того же, что любит для себя.",
    "Мусульманин — тот, от языка и рук которого не страдают другие мусульмане.",
    "Самые любимые для Аллаха дела — те, что совершаются постоянно, даже если их немного.",
]


def hadiths_base():
    if "hadiths" in CACHE:
        return CACHE["hadiths"]
    im = Image.new("RGB", (W, H), ADAM_BG)
    app_header(im)
    d = ImageDraw.Draw(im)
    ctext(d, W / 2, 236, "ХАДИС ДНЯ", F(SANS_B, 26), GOLD)
    d.rounded_rectangle([40, 286, W - 40, 634], radius=28, fill=ADAM_PANEL)
    y = cwrap(d, W / 2, 326, HADITHS[0], F(SANS, 38), ADAM_TEXT, W - 160, 12)
    ctext(d, W / 2, 574, "Сахих аль-Бухари", F(SANS, 26), (170, 176, 170))

    y = 674
    for text in HADITHS[1:]:
        lines = wrap(d, text, F(SANS, 30), W - 160)
        h = 44 + len(lines) * 40 + 64
        if y + h > 1660:
            break
        d.rounded_rectangle([40, y, W - 40, y + h], radius=26, fill=ADAM_PANEL)
        yy = y + 32
        for ln in lines:
            d.text((84, yy), ln, font=F(SANS, 30), fill=(230, 228, 220))
            yy += 40
        d.text((84, y + h - 54), "Сахих аль-Бухари", font=F(SANS, 22), fill=(150, 154, 148))
        d.text((W - 120, y + h - 62), "♡", font=F(SANS, 40), fill=GOLD)
        y += h + 22

    app_tabbar(im, 1)
    CACHE["hadiths"] = im
    return im


def dua_base():
    if "dua" in CACHE:
        return CACHE["dua"]
    im = Image.new("RGB", (W, H), ADAM_BG)
    app_header(im)
    d = ImageDraw.Draw(im)
    d.rounded_rectangle([40, 236, W - 40, 322], radius=43, fill=ADAM_PANEL)
    d.text((84, 258), "Поиск по дуа…", font=F(SANS, 30), fill=(130, 136, 130))

    cards = [
        (
            "Раббана атина фи-д-дунья хасанатан ва филь-ахирати хасанатан ва кына 'азабан-нар",
            "Господь наш! Даруй нам благо в этом мире и благо в Последней жизни и защити нас от мучений Огня.",
            "Коран, 2:201",
        ),
        (
            "Рабби зидни 'ильма",
            "Господь мой! Умножь мои знания.",
            "Коран, 20:114",
        ),
    ]
    y = 350
    for transcr, translation, source in cards:
        tl = wrap(d, translation, F(SANS, 30), W - 170)
        h = 330 + len(tl) * 40
        d.rounded_rectangle([40, y, W - 40, y + h], radius=28, fill=ADAM_PANEL)
        d.text((84, y + 30), "КАК ЧИТАТЬ", font=F(SANS_B, 22), fill=GOLD)
        ty = y + 68
        for ln in wrap(d, transcr, F(SANS, 32), W - 170):
            d.text((84, ty), ln, font=F(SANS, 32), fill=(226, 222, 212))
            ty += 44
        d.line([(84, ty + 18), (W - 84, ty + 18)], fill=(40, 66, 52), width=2)
        ty += 42
        for ln in tl:
            d.text((84, ty), ln, font=F(SANS, 30), fill=(224, 221, 212))
            ty += 40
        d.text((84, y + h - 64), source, font=F(SANS, 24), fill=(150, 154, 148))
        d.text((W - 190, y + h - 72), "♥", font=F(SANS, 38), fill=GOLD)
        d.text((W - 130, y + h - 66), "Поделиться", font=F(SANS_B, 24), fill=GOLD)
        y += h + 24

    app_tabbar(im, 3)
    CACHE["dua"] = im
    return im


def tasbih_base():
    if "tasbih" in CACHE:
        return CACHE["tasbih"]
    im = Image.new("RGB", (W, H), ADAM_BG)
    app_header(im)
    d = ImageDraw.Draw(im)
    ctext(d, W / 2, 300, "Субханаллах", F(SANS_B, 44), GOLD)
    cx, cy, r = W / 2, 830, 250
    d.ellipse([cx - r, cy - r, cx + r, cy + r], outline=(26, 58, 44), width=30)
    d.arc([cx - r, cy - r, cx + r, cy + r], start=-90, end=270, fill=GOLD, width=30)
    ctext(d, cx, cy - 104, "33", F(SANS_B, 132), GOLD)
    ctext(d, cx, cy + 62, "из 33", F(SANS, 34), (170, 176, 170))
    d.rounded_rectangle([278, 1210, 502, 1314], radius=52, fill=GOLD)
    ctext(d, 390, 1236, "Цель 33", F(SANS_B, 34), (10, 34, 24))
    d.rounded_rectangle([578, 1210, 802, 1314], radius=52, outline=GOLD, width=3)
    ctext(d, 690, 1236, "Цель 99", F(SANS_B, 34), GOLD)
    ctext(d, W / 2, 1400, "Сброс", F(SANS_B, 32), (170, 176, 170))
    app_tabbar(im, 2)
    CACHE["tasbih"] = im
    return im


def calendar_base():
    if "calendar" in CACHE:
        return CACHE["calendar"]
    im = Image.new("RGB", (W, H), ADAM_BG)
    d = ImageDraw.Draw(im)
    status_bar(im, dark_bg=True)
    d.line([(72, 122), (48, 146), (72, 170)], fill=GOLD, width=7, joint="curve")
    ctext(d, W / 2, 124, "Мусульманский календарь", F(SANS_B, 34), ADAM_TEXT)
    rtext(d, W - 48, 128, "Готово", F(SANS_B, 28), GOLD)

    d.text((90, 228), "‹", font=F(SANS_B, 52), fill=GOLD)
    d.text((966, 228), "›", font=F(SANS_B, 52), fill=GOLD)
    ctext(d, W / 2, 222, "Раджаб 1447", F(SANS_B, 40), ADAM_TEXT)
    ctext(d, W / 2, 276, "по хиджре", F(SANS, 26), (150, 154, 148))

    px1, py1, px2, py2 = 36, 330, W - 36, 1010
    d.rounded_rectangle([px1, py1, px2, py2], radius=28, fill=ADAM_PANEL)
    days = ["Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс"]
    cell_w = (px2 - px1 - 28) / 7
    for i, day in enumerate(days):
        ctext(d, px1 + 14 + cell_w * i + cell_w / 2, py1 + 24, day, F(SANS, 24), (140, 146, 140))

    holidays = {27: "Исра и Мирадж"}
    grid_top = py1 + 82
    row_h = 126
    start_col = 3
    for day in range(1, 31):
        pos = start_col + day - 1
        col = pos // 7
        rowi = pos % 7
        cx = px1 + 14 + cell_w * rowi + cell_w / 2
        cy = grid_top + col * row_h + row_h / 2 - 16
        if cy + 30 > py2:
            break
        color = UI_RED if day in holidays else ADAM_TEXT
        if day == 27:
            d.rounded_rectangle([cx - 42, cy - 34, cx + 42, cy + 58], radius=20, fill=(30, 58, 44), outline=GOLD, width=2)
        ctext(d, cx, cy - 26, str(day), F(SANS_B if day in holidays or day == 27 else SANS, 34), GOLD if day == 27 else color)

    d.rounded_rectangle([36, 1042, W - 36, 1844], radius=28, fill=ADAM_PANEL)
    d.text((76, 1078), "27 Раджаб 1447 г. по хиджре", font=F(SANS_B, 28), fill=GOLD)
    d.text((76, 1126), "Ночь Исра и Мирадж", font=F(SANS_B, 34), fill=UI_RED)
    y = lwrap(
        d,
        76,
        1180,
        "Ночь перенесения и вознесения Пророка: из Заповедной мечети в Мекке он был перенесён в Иерусалим и вознесён на небеса. В эту ночь были предписаны пять ежедневных намазов.",
        F(SANS, 26),
        (226, 224, 216),
        W - 160,
        8,
    )
    d.rounded_rectangle([76, y + 16, W - 76, y + 172], radius=22, fill=(7, 28, 20))
    d.text((104, y + 34), "ХАДИС", font=F(SANS_B, 20), fill=GOLD)
    lwrap(
        d,
        104,
        y + 66,
        "В ночь Исра и Мирадж намазы были предписаны пятьдесят раз, а затем облегчены до пяти с наградой за пятьдесят. (Аль-Бухари, Муслим)",
        F(SANS, 24),
        (222, 220, 212),
        W - 220,
        6,
    )
    gesture_bar(im, dark_bg=True)
    CACHE["calendar"] = im
    return im


CITY_TAP = (300, 620)
CITY_HEADER_TAP = (850, 142)


def city_modal_base():
    if "city_modal" in CACHE:
        return CACHE["city_modal"]
    im = dim(prayer_base(), 150)
    d = ImageDraw.Draw(im)
    d.rounded_rectangle([70, 430, W - 70, 1460], radius=40, fill=ADAM_PANEL)
    ctext(d, W / 2, 482, "Город для намаза", F(SANS_B, 36), GOLD)
    cities = ["Назрань", "Грозный", "Махачкала", "Нальчик", "Владикавказ", "Москва", "Санкт-Петербург"]
    for i, name in enumerate(cities):
        cy = 560 + i * 120
        if i == 0:
            d.rounded_rectangle([100, cy, W - 100, cy + 108], radius=20, fill=(20, 54, 38))
        d.text((130, cy + 30), name, font=F(SANS_B if i == 0 else SANS, 32), fill=ADAM_TEXT if i == 0 else (206, 206, 198))
        if i == 0:
            d.line([(W - 178, cy + 56), (W - 154, cy + 82), (W - 106, cy + 28)], fill=GOLD, width=8, joint="curve")
    gesture_bar(im, dark_bg=True)
    CACHE["city_modal"] = im
    return im


PERM_ALLOW_TAP = (760, 1140)


def notif_perm_base():
    if "notif_perm" in CACHE:
        return CACHE["notif_perm"]
    im = dim(prayer_base(), 140)
    d = ImageDraw.Draw(im)
    d.rounded_rectangle([80, 660, W - 80, 1240], radius=44, fill=(250, 250, 252))
    ic = adam_icon(96)
    im.paste(ic, (int(W / 2 - 48), 706), ic)
    y = cwrap(d, W / 2, 838, "Разрешить приложению «Adam» отправлять уведомления?", F(SANS_B, 34), UI_TEXT, W - 160 - 100, 8)
    cwrap(
        d,
        W / 2,
        y + 14,
        "Адам будет напоминать о времени намаза, азане, дуа после азана и суре «Аль-Кахф» по пятницам.",
        F(SANS, 27),
        UI_GREY,
        W - 160 - 90,
        8,
    )
    d.text((300, 1120), "Не разрешать", font=F(SANS_B, 32), fill=UI_BLUE)
    d.text((668, 1120), "Разрешить", font=F(SANS_B, 32), fill=UI_BLUE)
    gesture_bar(im, dark_bg=False)
    CACHE["notif_perm"] = im
    return im


def intro_base():
    if "intro" in CACHE:
        return CACHE["intro"]
    small = Image.new("RGB", (135, 240), ADAM_BG)
    sd = ImageDraw.Draw(small)
    sd.ellipse([30, 20, 190, 180], outline=(30, 60, 44), width=20)
    im = small.filter(ImageFilter.GaussianBlur(16)).resize((W, H), Image.BICUBIC)
    d = ImageDraw.Draw(im)
    status_bar(im, dark_bg=True)
    # crescent + star motif
    cx, cy, r = 500, 760, 200
    d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=GOLD)
    ir = r * 0.8
    ix, iy = cx + r * 0.5, cy - r * 0.36
    d.ellipse([ix - ir, iy - ir, ix + ir, iy + ir], fill=ADAM_BG)
    oct_pts = star_points(cx + r * 1.38, cy - r * 0.56, 34, 14, 8)
    d.line(oct_pts + [oct_pts[0]], fill=GOLD, width=6, joint="curve")
    d.ellipse([cx + r * 1.38 - 7, cy - r * 0.56 - 7, cx + r * 1.38 + 7, cy - r * 0.56 + 7], fill=GOLD)

    spaced(d, "АДАМ", 246, 1086, F(SERIF, 126), GOLD, 46)
    ctext(d, W / 2, 1278, "МУСУЛЬМАНСКИЙ ПОМОЩНИК", F(SANS, 36), (170, 176, 170))
    d.line([(360, 1372), (500, 1372)], fill=GOLD, width=3)
    d.line([(580, 1372), (720, 1372)], fill=GOLD, width=3)
    star_pts = star_points(540, 1372, 16, 7)
    d.line(star_pts + [star_pts[0]], fill=GOLD, width=3, joint="curve")
    ctext(d, W / 2, 1432, "намаз · хадисы · дуа · тасбих", F(SANS, 32), GOLD)
    gesture_bar(im, dark_bg=True)
    CACHE["intro"] = im
    return im


# --- scenes ---

def scene_1(f):
    if f < 0.42:
        return home_base().copy()
    if f < 0.58:
        im = home_base().copy()
        p = pp(f, 0.42, 0.54)
        im = with_touch(im, HOME_INTERNET_TAP[0], HOME_INTERNET_TAP[1], p)
        if f > 0.52:
            k = ease(pp(f, 0.52, 0.58))
            im = Image.blend(im, release_page_base(0), k)
        return im
    return release_page_base(0)


def scene_2(f):
    page = github_page()
    if f < 0.10:
        off = 0
    elif f < 0.48:
        off = int(round(SCROLL_TARGET * ease(pp(f, 0.10, 0.48))))
    else:
        off = SCROLL_TARGET
    im = browser_compose(page, off)
    if 0.74 <= f <= 0.94:
        p = pp(f, 0.74, 0.94)
        tap_y = VIEW_TOP + APK_PAGE_Y - off
        if p < 0.6:
            k = int(90 * (1 - p / 0.6))
            im = with_overlay(im, lambda d: d.rounded_rectangle([36, tap_y - 68, W - 36, tap_y + 72], radius=18, fill=(9, 105, 218, k)))
        im = with_touch(im, 520, tap_y, p)
    return im


def scene_3(f):
    base = release_page_base(SCROLL_TARGET)
    prog = ease(pp(f, 0.06, 0.36))
    completed = f >= 0.40
    return notification_card(base, prog, completed)


def scene_4(f):
    off_im = permission_screen_base(False)
    on_im = permission_screen_base(True)
    done = browser_completed_base()
    if f < 0.08:
        im = done.copy()
        return with_touch(im, OPEN_BTN[0], OPEN_BTN[1], pp(f, 0.02, 0.12))
    if f < 0.14:
        return Image.blend(done, off_im, ease(pp(f, 0.08, 0.14)))
    if f < 0.30:
        return off_im.copy()
    if f < 0.46:
        k = ease(pp(f, 0.30, 0.38))
        im = Image.blend(off_im, on_im, k) if k < 1 else on_im.copy()
        if f <= 0.44:
            im = with_touch(im, TOGGLE_TAP[0], TOGGLE_TAP[1], pp(f, 0.28, 0.44))
        return im
    if f < 0.60:
        return on_im.copy()
    if f < 0.70:
        im = on_im.copy()
        if f <= 0.68:
            im = with_touch(im, BACK_TAP[0], BACK_TAP[1], pp(f, 0.56, 0.68))
        return im
    if f < 0.76:
        return Image.blend(on_im, done, ease(pp(f, 0.68, 0.76)))
    if f < 0.92:
        im = done.copy()
        if 0.76 <= f <= 0.90:
            im = with_touch(im, OPEN_BTN[0], OPEN_BTN[1], pp(f, 0.76, 0.90))
        return im
    if f < 0.97:
        return Image.blend(done, install_prompt_base(), ease(pp(f, 0.90, 0.97)))
    return install_prompt_base().copy()


def scene_5(f):
    if f < 0.10:
        im = install_prompt_base().copy()
        if f >= 0.02:
            im = with_touch(im, PROMPT_INSTALL_TAP[0], PROMPT_INSTALL_TAP[1], pp(f, 0.02, 0.12))
        return im
    if f < 0.16:
        return Image.blend(install_prompt_base(), warning_base(), ease(pp(f, 0.10, 0.16)))
    if f < 0.52:
        im = warning_base().copy()
        if f >= 0.36:
            im = with_touch(im, WARN_TAP[0], WARN_TAP[1], pp(f, 0.36, 0.50))
        return im
    if f < 0.56:
        return Image.blend(warning_base(), installing_base(), ease(pp(f, 0.52, 0.56)))
    if f < 0.82:
        return installing_frame(f, 0.56, 0.82)
    if f < 0.86:
        return Image.blend(installing_frame(1.0, 0.56, 0.82), installed_base(), ease(pp(f, 0.82, 0.86)))
    im = installed_base().copy()
    if f >= 0.88:
        im = with_touch(im, INSTALLED_OPEN_TAP[0], INSTALLED_OPEN_TAP[1], pp(f, 0.88, 1.02))
    return im


def scene_6(f):
    if f < 0.08:
        return intro_base().copy()
    if f < 0.12:
        return Image.blend(intro_base(), prayer_base(), ease(pp(f, 0.08, 0.12)))
    if f < 0.24:
        im = prayer_base().copy()
        if f >= 0.14:
            im = with_touch(im, CITY_HEADER_TAP[0], CITY_HEADER_TAP[1], pp(f, 0.14, 0.26))
        return im
    if f < 0.28:
        return Image.blend(prayer_base(), city_modal_base(), ease(pp(f, 0.24, 0.28)))
    if f < 0.44:
        im = city_modal_base().copy()
        if f >= 0.34:
            im = with_touch(im, CITY_TAP[0], CITY_TAP[1], pp(f, 0.34, 0.46))
        return im
    if f < 0.48:
        return Image.blend(city_modal_base(), prayer_base(), ease(pp(f, 0.44, 0.48)))
    if f < 0.54:
        return prayer_base().copy()
    if f < 0.60:
        return Image.blend(prayer_base(), notif_perm_base(), ease(pp(f, 0.54, 0.60)))
    if f < 0.88:
        im = notif_perm_base().copy()
        if f >= 0.74:
            im = with_touch(im, PERM_ALLOW_TAP[0], PERM_ALLOW_TAP[1], pp(f, 0.74, 0.88))
        return im
    if f < 0.92:
        return Image.blend(notif_perm_base(), prayer_base(), ease(pp(f, 0.88, 0.92)))
    return prayer_base().copy()


def scene_7(f):
    screens = [
        ("prayer", prayer_base()),
        ("hadiths", hadiths_base()),
        ("dua", dua_base()),
        ("tasbih", tasbih_base()),
        ("calendar", calendar_base()),
    ]
    if f < 0.08:
        return screens[0][1].copy()
    if f < 0.20:
        im = screens[0][1].copy()
        if f < 0.15:
            im = with_touch(im, TAB_X[1], TAB_Y_TAP, pp(f, 0.07, 0.15))
        if f > 0.14:
            k = ease(pp(f, 0.14, 0.20))
            im = Image.blend(im, screens[1][1], k)
        return im
    if f < 0.34:
        im = screens[1][1].copy()
        if f < 0.30:
            im = with_touch(im, TAB_X[3], TAB_Y_TAP, pp(f, 0.22, 0.30))
        if f > 0.28:
            k = ease(pp(f, 0.28, 0.34))
            im = Image.blend(im, screens[2][1], k)
        return im
    if f < 0.48:
        im = screens[2][1].copy()
        if f < 0.44:
            im = with_touch(im, TAB_X[2], TAB_Y_TAP, pp(f, 0.36, 0.44))
        if f > 0.42:
            k = ease(pp(f, 0.42, 0.48))
            im = Image.blend(im, screens[3][1], k)
        return im
    if f < 0.58:
        im = screens[3][1].copy()
        if f > 0.52:
            k = ease(pp(f, 0.52, 0.58))
            im = Image.blend(im, screens[4][1], k)
        return im
    if f < 0.90:
        return screens[4][1].copy()
    k = ease(pp(f, 0.90, 1.0))
    return Image.blend(screens[4][1], screens[0][1], k)


TAB_Y_TAP = 1756


def scene_8(f):
    home = home_base(has_adam=True)
    if f < 0.36:
        im = home.copy()
        # caption
        def cb(d):
            d.rounded_rectangle([120, 1280, W - 120, 1400], radius=60, fill=(0, 0, 0, 150), outline=GOLD + (200,), width=3)
            ctext(d, W / 2, 1316, "Ссылка — в описании под роликом", F(SANS_B, 36), GOLD + (255,))
        return with_overlay(im, cb)
    if f < 0.46:
        im = home.copy()
        return with_touch(im, HOME_ADAM_TAP[0], HOME_ADAM_TAP[1], pp(f, 0.36, 0.44))
    if f < 0.54:
        return Image.blend(home, intro_base(), ease(pp(f, 0.46, 0.54)))
    if f < 0.64:
        return intro_base().copy()
    if f < 0.72:
        return Image.blend(intro_base(), prayer_base(), ease(pp(f, 0.64, 0.72)))
    im = prayer_base().copy()
    return im


SCENE_FUNCS = [scene_1, scene_2, scene_3, scene_4, scene_5, scene_6, scene_7, scene_8]


# --- audio and video assembly ---

def synth_google(text, out_mp3):
    try:
        from gtts import gTTS
        gTTS(text=text, lang="ru", slow=False).save(out_mp3)
        return os.path.exists(out_mp3) and os.path.getsize(out_mp3) > 4000
    except Exception as error:
        print("google tts error:", error)
        return False


def make_audio(text, index):
    raw_mp3 = os.path.join(OUT, f"line_{index}.raw.mp3")
    raw_wav = os.path.join(OUT, f"line_{index}.raw.wav")
    mp3 = os.path.join(OUT, f"line_{index}.mp3")
    preset = os.path.join(REPO, "promo_install", "audio", f"line_{index}.mp3")
    source = None
    used = None
    if os.path.exists(preset) and os.path.getsize(preset) > 4000:
        source = preset
        used = "elevenlabs-ivan"
    if source is None and synth_google(text, raw_mp3):
        source = raw_mp3
        used = "google-ru"
    if source is None:
        subprocess.run(["espeak-ng", "-v", "ru", "-s", "150", "-p", "35", "-w", raw_wav, text], check=True, timeout=90)
        source = raw_wav
        used = "espeak-ng"
    print(f"Голос {index}: {used}")
    subprocess.run(
        [
            "ffmpeg", "-y", "-loglevel", "error", "-i", source,
            "-af", "apad=pad_dur=0.3,aresample=44100",
            "-ac", "2", "-c:a", "libmp3lame", "-q:a", "2", mp3,
        ],
        check=True,
    )
    for tmp in (raw_mp3, raw_wav):
        if os.path.exists(tmp):
            os.remove(tmp)
    return mp3


def probe_duration(path):
    out = subprocess.check_output(
        ["ffprobe", "-v", "error", "-show_entries", "format=duration", "-of", "default=nw=1:nk=1", path],
        text=True,
    ).strip()
    return float(out)


def render_scene(index, scene_fn, audio_path):
    audio_dur = probe_duration(audio_path)
    dur = audio_dur + 0.35
    frames = max(2, int(round(dur * FPS)))
    seg = os.path.join(OUT, f"seg_{index}.mp4")
    proc = subprocess.Popen(
        [
            "ffmpeg", "-y", "-loglevel", "error",
            "-f", "rawvideo", "-pix_fmt", "rgb24", "-s", f"{W}x{H}", "-r", str(FPS), "-i", "-",
            "-c:v", "libx264", "-preset", "medium", "-crf", "20",
            "-pix_fmt", "yuv420p", "-r", str(FPS), seg,
        ],
        stdin=subprocess.PIPE,
    )
    for i in range(frames):
        f = i / (frames - 1)
        try:
            frame = scene_fn(f)
        except Exception as error:
            print(f"ошибка кадра {i} сцены {index}: {error}")
            raise
        if frame.size != (W, H):
            frame = frame.resize((W, H))
        if frame.mode != "RGB":
            frame = frame.convert("RGB")
        proc.stdin.write(frame.tobytes())
    proc.stdin.close()
    code = proc.wait()
    if code != 0:
        raise SystemExit(f"ffmpeg вернул код {code} на сцене {index}")
    print(f"Сцена {index}: {dur:.1f} с, {frames} кадров")
    return seg, dur


PREVIEW_SHEETS = [
    [(1, 0.15), (2, 0.85), (3, 0.90), (4, 0.40), (4, 0.95), (5, 0.65)],
    [(5, 0.95), (6, 0.06), (6, 0.80), (7, 0.24), (7, 0.40), (7, 0.55)],
    [(7, 0.72), (8, 0.20), (1, 0.50), (6, 0.52)],
]


def save_previews():
    tw, th = 360, 640
    for sheet_index, items in enumerate(PREVIEW_SHEETS, start=1):
        sheet = Image.new("RGB", (tw * 3, th * 2), (0, 0, 0))
        for idx, (scene_no, f) in enumerate(items):
            frame = SCENE_FUNCS[scene_no - 1](f)
            thumb = frame.convert("RGB").resize((tw, th), Image.LANCZOS)
            sheet.paste(thumb, ((idx % 3) * tw, (idx // 3) * th))
        path = os.path.join(OUT, f"preview_{sheet_index}.png")
        sheet.save(path)
        print("Превью:", path)


def main():
    save_previews()
    segments = []
    audios = []
    for i, scene in enumerate(SCENES, start=1):
        audio = make_audio(scene["voice"], i)
        seg, _ = render_scene(i, SCENE_FUNCS[i - 1], audio)
        segments.append(seg)
        audios.append(audio)
        time.sleep(0.2)

    video_list = os.path.join(OUT, "video_list.txt")
    with open(video_list, "w", encoding="utf-8") as f:
        for seg in segments:
            f.write(f"file '{seg}'\n")

    audio_list = os.path.join(OUT, "audio_list.txt")
    with open(audio_list, "w", encoding="utf-8") as f:
        for audio in audios:
            f.write(f"file '{audio}'\n")

    voice_track = os.path.join(OUT, "voice_track.mp3")
    subprocess.run(
        [
            "ffmpeg", "-y", "-loglevel", "error",
            "-f", "concat", "-safe", "0", "-i", audio_list,
            "-c:a", "libmp3lame", "-q:a", "2", voice_track,
        ],
        check=True,
    )

    final = os.path.join(OUT, "Adam-Install.mp4")
    subprocess.run(
        [
            "ffmpeg", "-y", "-loglevel", "error",
            "-f", "concat", "-safe", "0", "-i", video_list,
            "-i", voice_track,
            "-map", "0:v:0", "-map", "1:a:0",
            "-c:v", "copy", "-c:a", "aac", "-b:a", "192k",
            "-shortest", "-movflags", "+faststart", final,
        ],
        check=True,
    )

    print(f"Готово: {final} ({probe_duration(final):.1f} с)")


if __name__ == "__main__":
    main()
