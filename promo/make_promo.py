#!/usr/bin/env python3
"""Собирает вертикальное промо-видео «Адам»: обложка + слайды функций + голос."""

import math
import os
import shutil
import subprocess
import time

from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.dirname(os.path.abspath(__file__))
REPO = os.path.dirname(ROOT)
OUT = os.path.join(REPO, "promo_out")
os.makedirs(OUT, exist_ok=True)

W, H = 1080, 1920
BG = (5, 21, 16)
GOLD = (233, 195, 117)
TEXT = (240, 237, 228)
MUTED = (150, 152, 143)

SERIF = "/usr/share/fonts/truetype/dejavu/DejaVuSerif-Bold.ttf"
SANS = "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"
SANS_B = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"

# Мягкий дикторский голос — локальный нейроголос Piper (Ирина);
# запасные — edge-tts (Дмитрий) и espeak-ng.
PIPER_DIR = os.path.join(REPO, "promo", "piper")
PIPER_BIN = os.path.join(PIPER_DIR, "piper")
PIPER_MODEL = os.path.join(PIPER_DIR, "ru_RU-irina-medium.onnx")
PIPER_CONFIG = PIPER_MODEL + ".json"
EDGE_VOICE = ("ru-RU-DmitryNeural", "-10%", "-3Hz")

SCENES = [
    {
        "scene": None,
        "voice": "Ассаламу алейкум! Это Адам — мусульманский помощник для телефона.",
    },
    {
        "eyebrow": "Android · iPhone",
        "title": "Намаз",
        "bullets": [
            "Время намаза по твоему городу",
            "Обратный отсчёт до ближайшего намаза",
            "Все времена на сегодня и на завтра",
            "Города России и поиск по названию",
            "Выбор города для намаза",
        ],
        "voice": "Адам знает время намаза по твоему городу: обратный отсчёт до ближайшего намаза и все времена на сегодня.",
    },
    {
        "eyebrow": "Android · iPhone",
        "title": "Хадисы и дуа",
        "bullets": [
            "Хадис дня из «Сахих аль-Бухари»",
            "Все хадисы с поиском по словам",
            "Избранное с поиском",
            "Дуа из Корана и сунны",
            "Арабский текст, перевод и источник",
        ],
        "voice": "Хадисы из «Сахих аль-Бухари» и дуа из Корана и сунны — с арабским текстом, переводом, поиском и избранным.",
    },
    {
        "eyebrow": "Android · iPhone",
        "title": "Тасбих",
        "bullets": [
            "Круглый счётчик зикра",
            "Цели 33 или 99",
            "Слова зикра меняются каждые 33 нажатия",
            "Прогресс-кольцо, вибрация и сброс",
            "Счёт и цель сохраняются",
        ],
        "voice": "Тасбих — круглый счётчик зикра с целью тридцать три или девяносто девять.",
    },
    {
        "eyebrow": "iPhone",
        "title": "Намаз и уведомления",
        "bullets": [
            "Уведомления о каждом намазе и заранее",
            "Азан в момент намаза",
            "Напоминание о пятничной молитве",
            "Виджеты на домашнем экране",
            "Виджеты на экране блокировки",
            "Выбор вида виджета",
        ],
        "voice": "На iPhone — уведомления о намазе заранее, азан в момент намаза, напоминание о пятничной молитве и виджеты на домашнем экране и экране блокировки.",
    },
    {
        "eyebrow": "iPhone",
        "title": "Голос",
        "bullets": [
            "«Адам, когда намаз» и время намаза на завтра",
            "«Адам, какая погода» и прогноз на неделю",
            "«Адам, фонарик» и яркость экрана",
            "Звонки, сообщения, встречи и умный дом",
            "Напоминания, таймер и поиск",
            "Время намаза и погода в другом городе",
        ],
        "voice": "Голосом: «Адам, когда намаз», «Адам, какая погода», «Адам, фонарик». Звонки, сообщения, встречи, умный дом, напоминания, таймер и поиск.",
    },
    {
        "eyebrow": "iPhone",
        "title": "ИИ и команды",
        "bullets": [
            "Умные ответы ИИ на любые вопросы",
            "«Адам, открой дуа / хадисы / избранное / тасбих»",
            "«Адам, прочитай избранное» — вслух",
            "«Адам, повтори» — последний ответ",
            "Выбор голоса и скорости речи",
            "iCloud: настройки и избранное",
        ],
        "voice": "Умные ответы ИИ на любые вопросы, «Адам, открой дуа», чтение избранных хадисов вслух, «Адам, повтори» и синхронизация настроек через iCloud.",
    },
    {
        "eyebrow": "Android",
        "title": "Android",
        "bullets": [
            "Вкладки: Намаз, Хадисы, Тасбих, Дуа",
            "Избранные хадисы с поиском",
            "Дуа из Корана и сунны",
            "Город намаза и времена на завтра",
            "Поддержка через СБП и спонсоры",
            "Настройки, «О Адаме» и интро при запуске",
        ],
        "voice": "На Android — экраны Намаз, Хадисы, Тасбих и Дуа, избранное с поиском, город намаза, поддержка и спонсоры.",
    },
    {
        "scene": None,
        "voice": "Адам бесплатный. Android APK — ссылка в шапке профиля. iPhone — напиши «Адам» в комментариях. Баракаллаху фикум!",
    },
]


def F(path, size):
    return ImageFont.truetype(path, size)


def star_points(cx, cy, outer, inner, points=8):
    pts = []
    for i in range(points * 2):
        r = outer if i % 2 == 0 else inner
        a = math.radians(-90 + i * (180.0 / points))
        pts.append((cx + r * math.cos(a), cy + r * math.sin(a)))
    return pts


def new_canvas():
    im = Image.new("RGB", (W, H), BG)
    small = 64
    glow = Image.new("L", (small, small), 0)
    px = glow.load()
    cx, cy = small * 0.5, small * 0.26
    radius = small * 0.78
    for yy in range(small):
        for xx in range(small):
            dist = math.hypot(xx - cx, yy - cy)
            v = max(0.0, 1.0 - (dist / radius) ** 1.6)
            px[xx, yy] = int(255 * v)
    mask = glow.resize((W, H), Image.LANCZOS).point(lambda v: int(v * 0.16))
    gold = Image.new("RGB", (W, H), GOLD)
    return Image.composite(gold, im, mask)


def draw_frame(im):
    layer = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    d.rounded_rectangle([46, 46, W - 46, H - 46], radius=78, outline=GOLD + (60,), width=3)
    return Image.alpha_composite(im.convert("RGBA"), layer).convert("RGB")


def draw_motif(im, cx, cy, scale=1.0):
    layer = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    r = 58 * scale
    moon = Image.new("L", (W, H), 0)
    md = ImageDraw.Draw(moon)
    md.ellipse([cx - r, cy - r, cx + r, cy + r], fill=255)
    cut_cx = cx + r * 0.50
    cut_cy = cy - r * 0.36
    cut_r = r * 0.80
    md.ellipse([cut_cx - cut_r, cut_cy - cut_r, cut_cx + cut_r, cut_cy + cut_r], fill=0)
    gold_layer = Image.new("RGBA", (W, H), GOLD + (255,))
    layer.paste(gold_layer, (0, 0), moon)

    sx = cx + r * 1.38
    sy = cy - r * 0.56
    so = 22 * scale
    pts = star_points(sx, sy, so, so * 0.42)
    d = ImageDraw.Draw(layer)
    d.line(pts + [pts[0]], fill=GOLD + (255,), width=max(2, int(4 * scale)), joint="curve")
    d.ellipse(
        [sx - so * 0.18, sy - so * 0.18, sx + so * 0.18, sy + so * 0.18],
        fill=GOLD + (255,),
    )
    return Image.alpha_composite(im.convert("RGBA"), layer).convert("RGB")


def spaced(draw, text, cx, y, font, fill, spacing):
    widths = [draw.textlength(ch, font=font) for ch in text]
    total = sum(widths) + spacing * (len(text) - 1)
    x = cx - total / 2
    for ch, w in zip(text, widths):
        draw.text((x, y), ch, font=font, fill=fill)
        x += w + spacing


def wrap_lines(draw, text, font, max_width):
    lines, cur = [], ""
    for word in text.split():
        test = (cur + " " + word).strip()
        if not cur or draw.textlength(test, font=font) <= max_width:
            cur = test
        else:
            lines.append(cur)
            cur = word
    if cur:
        lines.append(cur)
    return lines


def draw_wrapped(draw, text, x, y, max_width, font, fill, gap=14):
    box = draw.textbbox((0, 0), "Абвгд", font=font)
    lh = box[3] - box[1] + 8
    for line in wrap_lines(draw, text, font, max_width):
        draw.text((x, y), line, font=font, fill=fill)
        y += lh + gap
    return y


def feature_scene(scene):
    im = new_canvas()
    im = draw_frame(im)
    im = draw_motif(im, W / 2 - 46, 252, 1.1)
    d = ImageDraw.Draw(im)

    spaced(d, "АДАМ", W / 2, 336, F(SERIF, 30), GOLD, 13)
    spaced(d, scene["eyebrow"].upper(), W / 2, 446, F(SANS_B, 25), GOLD, 5)

    title = scene["title"]
    size = 100
    if len(title) > 14:
        size = 68
    elif len(title) > 10:
        size = 84
    tfont = F(SERIF, size)
    tw = d.textlength(title, font=tfont)
    d.text(((W - tw) / 2, 498), title, font=tfont, fill=GOLD)

    line_y = 664
    d.line([(W / 2 - 180, line_y), (W / 2 - 28, line_y)], fill=GOLD, width=2)
    d.line([(W / 2 + 28, line_y), (W / 2 + 180, line_y)], fill=GOLD, width=2)
    d.polygon(star_points(W / 2, line_y, 14, 6), outline=GOLD, width=2)

    bfont = F(SANS, 40)
    y = 742
    for bullet in scene["bullets"]:
        d.polygon(star_points(104, y + 26, 11, 5), fill=GOLD)
        y = draw_wrapped(d, bullet, 148, y, W - 148 - 80, bfont, TEXT)
        y += 28

    footer = "намаз · хадисы · дуа · тасбих"
    ffont = F(SANS, 26)
    fw = d.textlength(footer, font=ffont)
    d.text(((W - fw) / 2, 1792), footer, font=ffont, fill=MUTED)
    return im


def synth_piper(text, out_wav):
    if not (os.path.exists(PIPER_BIN) and os.path.exists(PIPER_MODEL)):
        print("piper: нет бинарника или модели")
        return False
    try:
        result = subprocess.run(
            [
                PIPER_BIN, "--model", PIPER_MODEL, "--config", PIPER_CONFIG,
                "--output_file", out_wav,
                "--length_scale", "1.08", "--sentence_silence", "0.35",
            ],
            input=text + "\n",
            text=True,
            cwd=PIPER_DIR,
            timeout=120,
            capture_output=True,
        )
        ok = (
            result.returncode == 0
            and os.path.exists(out_wav)
            and os.path.getsize(out_wav) > 6000
        )
        if not ok:
            print(f"piper fail (код {result.returncode}): {(result.stderr or '')[-400:]}")
        return ok
    except Exception as error:
        print(f"piper error: {error}")
        return False


def synth_edge(text, out_mp3):
    try:
        result = subprocess.run(
            [
                "edge-tts", "--voice", EDGE_VOICE[0],
                f"--rate={EDGE_VOICE[1]}", f"--pitch={EDGE_VOICE[2]}",
                "--text", text, "--write-media", out_mp3,
            ],
            timeout=40,
            capture_output=True,
        )
        return (
            result.returncode == 0
            and os.path.exists(out_mp3)
            and os.path.getsize(out_mp3) > 2000
        )
    except Exception:
        return False


def make_audio(text, index, state):
    raw_mp3 = os.path.join(OUT, f"voice_{index}.raw.mp3")
    raw_wav = os.path.join(OUT, f"voice_{index}.raw.wav")
    mp3 = os.path.join(OUT, f"voice_{index}.mp3")

    source = None
    used_voice = None

    if not state["piper_dead"] and synth_piper(text, raw_wav):
        source = raw_wav
        used_voice = "piper-irina"
    else:
        if os.path.exists(raw_wav):
            os.remove(raw_wav)
        if os.path.exists(PIPER_BIN):
            state["piper_dead"] = True

    if source is None and not state["edge_dead"] and shutil.which("edge-tts"):
        if synth_edge(text, raw_mp3):
            source = raw_mp3
            used_voice = EDGE_VOICE[0]
        else:
            state["edge_dead"] = True

    if source is None:
        subprocess.run(
            ["espeak-ng", "-v", "ru", "-s", "150", "-p", "35", "-w", raw_wav, text],
            check=True,
            timeout=90,
        )
        source = raw_wav
        used_voice = "espeak-ng"

    with open(os.path.join(OUT, "voice_used.txt"), "w", encoding="utf-8") as f:
        f.write(used_voice + "\n")
    print(f"Голос {index}: {used_voice}")

    # Мягче высокие, чуть теплее середина — дикторская подача.
    subprocess.run(
        [
            "ffmpeg", "-y", "-loglevel", "error", "-i", source,
            "-af",
            "equalizer=f=3500:t=q:w=1.5:g=-2.5,equalizer=f=250:t=q:w=1.0:g=1.2,"
            "lowpass=f=9500,apad=pad_dur=0.9,aresample=44100",
            "-ac", "2", "-c:a", "libmp3lame", "-q:a", "2", mp3,
        ],
        check=True,
    )
    for temp in (raw_mp3, raw_wav):
        if os.path.exists(temp):
            os.remove(temp)
    return mp3


def probe_duration(path):
    out = subprocess.check_output(
        [
            "ffprobe", "-v", "error", "-show_entries", "format=duration",
            "-of", "default=nw=1:nk=1", path,
        ],
        text=True,
    ).strip()
    return float(out)


def make_segment(scene_path, audio_path, index):
    audio_dur = probe_duration(audio_path)
    dur = audio_dur + 0.35
    seg = os.path.join(OUT, f"seg_{index}.mp4")
    vf = (
        "zoompan=z='min(1+0.00045*on,1.045)':"
        "x='iw/2-(iw/zoom/2)':y='ih/2-(ih/zoom/2)':d=1:s=1080x1920:fps=30,"
        "format=yuv420p,"
        "fade=t=in:st=0:d=0.35:color=0x051510,"
        f"fade=t=out:st={max(0.0, dur - 0.35):.3f}:d=0.35:color=0x051510"
    )
    subprocess.run(
        [
            "ffmpeg", "-y", "-loglevel", "error",
            "-loop", "1", "-framerate", "30", "-i", scene_path,
            "-t", f"{dur:.3f}",
            "-vf", vf,
            "-c:v", "libx264", "-preset", "medium", "-crf", "20",
            "-pix_fmt", "yuv420p", "-r", "30", seg,
        ],
        check=True,
    )
    return seg, dur


def main():
    cover = os.path.join(OUT, "cover.png")
    if not os.path.exists(cover):
        raise SystemExit("cover.png не найден — сначала отрендерь cover.svg")

    scenes = []
    for i, scene in enumerate(SCENES, start=1):
        path = os.path.join(OUT, f"scene_{i}.png")
        if not scene.get("title"):
            shutil.copyfile(cover, path)
        else:
            feature_scene(scene).save(path)
        scenes.append(path)

    segments = []
    audios = []
    state = {"piper_dead": False, "edge_dead": False}
    for i, (scene, scene_path) in enumerate(zip(SCENES, scenes), start=1):
        audio = make_audio(scene["voice"], i, state)
        seg, dur = make_segment(scene_path, audio, i)
        segments.append(seg)
        audios.append(audio)
        print(f"Сцена {i}: {dur:.1f} с")
        time.sleep(0.4)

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

    final = os.path.join(OUT, "Adam-Reel.mp4")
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
