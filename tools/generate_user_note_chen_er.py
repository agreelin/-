from pathlib import Path
from PIL import Image, ImageDraw, ImageFont


ROOT = Path(__file__).resolve().parents[1]
OUT_DIR = ROOT / "PicCode"
OUT_PATH = OUT_DIR / "学迹用户笔记ER图_陈氏样式.png"


def font(size, bold=False):
    for path in [
        "C:/Windows/Fonts/simhei.ttf" if bold else "C:/Windows/Fonts/simsun.ttc",
        "C:/Windows/Fonts/msyh.ttc",
        "C:/Windows/Fonts/simhei.ttf",
    ]:
        try:
            return ImageFont.truetype(path, size)
        except OSError:
            pass
    return ImageFont.load_default()


F_TITLE = font(34, True)
F_TEXT = font(22)
F_ATTR = font(18)
F_CAP = font(24, True)

USER = {
    "name": "用户信息",
    "pos": (360, 430),
    "attrs": [
        ("用户编号", (120, 250)),
        ("用户名", (340, 170)),
        ("密码", (560, 250)),
        ("昵称", (115, 430)),
        ("邮箱", (145, 610)),
        ("头像", (350, 695)),
        ("AI快捷键", (565, 620)),
        ("状态", (605, 320)),
        ("角色", (555, 120)),
    ],
}

NOTE = {
    "name": "笔记信息",
    "pos": (1040, 430),
    "attrs": [
        ("笔记编号", (820, 185)),
        ("用户编号", (1040, 145)),
        ("分类编号", (1260, 185)),
        ("标题", (1370, 330)),
        ("内容", (1375, 510)),
        ("摘要", (1260, 675)),
        ("封面", (1040, 725)),
        ("是否置顶", (820, 675)),
        ("是否收藏", (760, 600)),
        ("浏览次数", (770, 300)),
        ("字数", (880, 100)),
        ("状态", (1205, 95)),
        ("创建时间", (895, 805)),
        ("更新时间", (1185, 805)),
    ],
}


def center_text(draw, box, text, f):
    x1, y1, x2, y2 = box
    bb = draw.textbbox((0, 0), text, font=f)
    w = bb[2] - bb[0]
    h = bb[3] - bb[1]
    draw.text((x1 + (x2 - x1 - w) / 2, y1 + (y2 - y1 - h) / 2), text, font=f, fill=(30, 30, 30))


def draw_entity(draw, entity):
    x, y = entity["pos"]
    box = (x - 75, y - 30, x + 75, y + 30)
    draw.rectangle(box, fill="white", outline=(25, 25, 25), width=2)
    center_text(draw, box, entity["name"], F_TEXT)
    for attr, (ax, ay) in entity["attrs"]:
        draw.line((x, y, ax, ay), fill=(70, 70, 70), width=2)
        abox = (ax - 72, ay - 30, ax + 72, ay + 30)
        draw.ellipse(abox, fill="white", outline=(80, 80, 80), width=2)
        center_text(draw, abox, attr, F_ATTR)


def draw_relation(draw):
    ux, uy = USER["pos"]
    nx, ny = NOTE["pos"]
    rx, ry = ((ux + nx) / 2, (uy + ny) / 2 + 55)
    pts = [(rx, ry - 42), (rx + 82, ry), (rx, ry + 42), (rx - 82, ry)]
    draw.polygon(pts, fill="white", outline=(25, 25, 25))
    draw.line(pts + [pts[0]], fill=(25, 25, 25), width=2)
    center_text(draw, (rx - 70, ry - 30, rx + 70, ry + 30), "撰写", F_TEXT)
    draw.line((ux + 75, uy + 15, rx - 82, ry), fill=(40, 40, 40), width=2)
    draw.line((rx + 82, ry, nx - 75, ny + 15), fill=(40, 40, 40), width=2)
    draw.text(((ux + rx) / 2 - 5, uy - 30), "1", font=F_ATTR, fill=(20, 20, 20))
    draw.text(((nx + rx) / 2 - 5, ny - 30), "N", font=F_ATTR, fill=(20, 20, 20))


def main():
    OUT_DIR.mkdir(exist_ok=True)
    img = Image.new("RGB", (1450, 900), "white")
    draw = ImageDraw.Draw(img)
    title = "学迹用户与笔记信息 ER 图"
    bb = draw.textbbox((0, 0), title, font=F_TITLE)
    draw.text(((1450 - (bb[2] - bb[0])) / 2, 28), title, font=F_TITLE, fill=(20, 20, 20))
    draw_relation(draw)
    draw_entity(draw, USER)
    draw_entity(draw, NOTE)
    caption = "图 4  用户信息与笔记信息 ER 图"
    cb = draw.textbbox((0, 0), caption, font=F_CAP)
    cw = cb[2] - cb[0]
    draw.rectangle((725 - cw / 2 - 14, 835, 725 + cw / 2 + 14, 875), fill="white", outline=(50, 50, 50), width=2)
    draw.text((725 - cw / 2, 841), caption, font=F_CAP, fill=(20, 20, 20))
    img.save(OUT_PATH)
    print(OUT_PATH)


if __name__ == "__main__":
    main()
