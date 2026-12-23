#!/usr/bin/env python3
"""Собирает вертикальный видео-ролик «Как установить Адама на Android»: слайды шагов + голос."""

import math
import os
import subprocess
import time

from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.dirname(os.path.abspath(__file__))
REPO = os.path.dirname(ROOT)
OUT = os.path.join(REPO, "promo_install_out")
os.makedirs(OUT, exist_ok=True)

W, H = 1080, 1920
BG = (5, 21, 16)
GOLD = (233, 195, 117)
TEXT = (240, 237, 228)
MUTED = (150, 152, 143)

SERIF = "/usr/share/fonts/truetype/dejavu/DejaVuSerif-Bold.ttf"
SANS = "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"
SANS_B = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"

GOOGLE_LANG = "ru"

SCENES = [
    {
        "kind": "hero",
        "eyebrow": "подробная инструкция",
        "title": "Как установить",
        "sub": "Адама на Android",
        "bullets": [
            "5 простых шагов",
            "Ссылка в описании под роликом",
            "Бесплатно",
        ],
        "note": "намаз · хадисы · дуа · тасбих",
        "voice": "Ассаламу алейкум! Это Адам — мусульманский помощник. Сейчас по шагам расскажу, как скачать и установить его на Андроид.",
    },
    {
        "kind": "feature",
        "eyebrow": "Шаг 1 из 5",
        "title": "Ссылка",
        "bullets": [
            "Ссылка в описании под роликом",
            "Откроется страница скачивания Адама",
            "Прокрутите до раздела файлов",
            "Нажмите на файл Adam.apk",
        ],
        "voice": "Шаг первый. Откройте ссылку в описании под роликом — она ведёт на страницу скачивания Адама. Прокрутите вниз до раздела файлов и нажмите на файл Adam точка apk.",
    },
    {
        "kind": "feature",
        "eyebrow": "Шаг 2 из 5",
        "title": "Скачивание",
        "bullets": [
            "Подтвердите скачивание",
            "Дождитесь окончания загрузки",
            "Файл появится в «Загрузки» или в уведомлении",
            "Имя файла — Adam.apk",
        ],
        "voice": "Шаг второй. Подтвердите скачивание и дождитесь окончания загрузки. После этого файл появится в папке Загрузки или в уведомлении о загрузке.",
    },
    {
        "kind": "feature",
        "eyebrow": "Шаг 3 из 5",
        "title": "Разрешение",
        "bullets": [
            "Нажмите на скачанный файл",
            "Телефон попросит разрешить установку из этого источника",
            "Включите переключатель",
            "Нажмите «Назад» и снова откройте файл",
        ],
        "voice": "Шаг третий. Нажмите на скачанный файл. Телефон попросит разрешить установку приложений из этого источника — включите переключатель, нажмите Назад и снова откройте файл.",
    },
    {
        "kind": "feature",
        "eyebrow": "Шаг 4 из 5",
        "title": "Установка",
        "bullets": [
            "Нажмите «Установить»",
            "Если появится предупреждение — «Всё равно установить»",
            "Дождитесь надписи «Установлено»",
            "Нажмите «Открыть»",
        ],
        "voice": "Шаг четвёртый. Нажмите Установить. Если появится предупреждение об установке из неизвестного источника, выберите Всё равно установить. Когда установка завершится, нажмите Открыть.",
    },
    {
        "kind": "feature",
        "eyebrow": "Шаг 5 из 5",
        "title": "Первый запуск",
        "bullets": [
            "Выберите свой город для намаза",
            "Разрешите уведомления",
            "Адам напомнит о намазе и включит азан",
            "Проверьте время намаза",
        ],
        "voice": "Шаг пятый. Выберите свой город для намаза и разрешите уведомления. Тогда Адам будет напоминать о времени каждого намаза и включать азан.",
    },
    {
        "kind": "feature",
        "eyebrow": "Android",
        "title": "В Адаме",
        "bullets": [
            "Время намаза и настоящий азан",
            "Дуа с транскрипцией",
            "Хадисы, избранное и поиск",
            "Тасбих и мусульманский календарь",
            "Напоминание о суре «Аль-Кахф» по пятницам",
            "Бесплатно",
        ],
        "voice": "Внутри Адама: время намаза, настоящий азан, дуа с транскрипцией, хадисы, тасбих, мусульманский календарь и напоминание о суре Аль-Кахф по пятницам. Всё бесплатно.",
    },
    {
        "kind": "hero",
        "eyebrow": "Адам установлен",
        "title": "Готово!",
        "sub": "Ссылка — в описании",
        "bullets": [
            "Приятного использования",
            "Баракаллаху фикум",
        ],
        "note": "намаз · хадисы · дуа · тасбих",
        "voice": "Вот и всё! Ссылка на скачивание — в описании под роликом. Баракаллаху фикум!",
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


def divider(d, y):
    d.line([(W / 2 - 180, y), (W / 2 - 28, y)], fill=GOLD, width=2)
    d.line([(W / 2 + 28, y), (W / 2 + 180, y)], fill=GOLD, width=2)
    d.polygon(star_points(W / 2, y, 14, 6), outline=GOLD, width=2)


def footer(d, text):
    ffont = F(SANS, 26)
    fw = d.textlength(text, font=ffont)
    d.text(((W - fw) / 2, 1792), text, font=ffont, fill=MUTED)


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

    divider(d, 664)

    bfont = F(SANS, 40)
    y = 742
    for bullet in scene["bullets"]:
        d.polygon(star_points(104, y + 26, 11, 5), fill=GOLD)
        y = draw_wrapped(d, bullet, 148, y, W - 148 - 80, bfont, TEXT)
        y += 28

    footer(d, "ссылка в описании под роликом")
    return im


def hero_scene(scene):
    im = new_canvas()
    im = draw_frame(im)
    im = draw_motif(im, W / 2 - 46, 252, 1.1)
    d = ImageDraw.Draw(im)

    spaced(d, "АДАМ", W / 2, 336, F(SERIF, 30), GOLD, 13)
    spaced(d, scene["eyebrow"].upper(), W / 2, 446, F(SANS_B, 25), GOLD, 5)

    title = scene["title"]
    size = 96
    if len(title) > 14:
        size = 74
    tfont = F(SERIF, size)
    tw = d.textlength(title, font=tfont)
    d.text(((W - tw) / 2, 506), title, font=tfont, fill=GOLD)

    sub = scene.get("sub")
    if sub:
        sfont = F(SANS_B, 46)
        sw = d.textlength(sub, font=sfont)
        d.text(((W - sw) / 2, 650), sub, font=sfont, fill=TEXT)

    divider(d, 760)

    bfont = F(SANS, 40)
    y = 830
    for bullet in scene.get("bullets", []):
        d.polygon(star_points(104, y + 26, 11, 5), fill=GOLD)
        y = draw_wrapped(d, bullet, 148, y, W - 148 - 80, bfont, TEXT)
        y += 28

    footer(d, scene.get("note", "намаз · хадисы · дуа · тасбих"))
    return im


def scene_image(scene):
    if scene.get("kind") == "feature":
        return feature_scene(scene)
    return hero_scene(scene)


def synth_google(text, out_mp3):
    try:
        from gtts import gTTS

        tts = gTTS(text=text, lang=GOOGLE_LANG, slow=False)
        tts.save(out_mp3)
        ok = os.path.exists(out_mp3) and os.path.getsize(out_mp3) > 4000
        if not ok:
            print("google tts: пустой файл")
        return ok
    except Exception as error:
        print(f"google tts error: {error}")
        return False


def make_audio(text, index):
    raw_mp3 = os.path.join(OUT, f"line_{index}.raw.mp3")
    raw_wav = os.path.join(OUT, f"line_{index}.raw.wav")
    mp3 = os.path.join(OUT, f"line_{index}.mp3")

    preset = os.path.join(REPO, "promo_install", "audio", f"line_{index}.mp3")
    source = None
    used_voice = None

    if os.path.exists(preset) and os.path.getsize(preset) > 4000:
        source = preset
        used_voice = "elevenlabs-ivan"

    if source is None and synth_google(text, raw_mp3):
        source = raw_mp3
        used_voice = "google-ru"

    if source is None:
        subprocess.run(
            ["espeak-ng", "-v", "ru", "-s", "150", "-p", "35", "-w", raw_wav, text],
            check=True,
            timeout=90,
        )
        source = raw_wav
        used_voice = "espeak-ng"

    print(f"Голос {index}: {used_voice}")

    subprocess.run(
        [
            "ffmpeg", "-y", "-loglevel", "error", "-i", source,
            "-af", "apad=pad_dur=0.8,aresample=44100",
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
    scenes = []
    for i, scene in enumerate(SCENES, start=1):
        path = os.path.join(OUT, f"scene_{i}.png")
        scene_image(scene).save(path)
        scenes.append(path)

    segments = []
    audios = []
    for i, (scene, scene_path) in enumerate(zip(SCENES, scenes), start=1):
        audio = make_audio(scene["voice"], i)
        seg, dur = make_segment(scene_path, audio, i)
        segments.append(seg)
        audios.append(audio)
        print(f"Сцена {i}: {dur:.1f} с")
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
