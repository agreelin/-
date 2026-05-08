from pathlib import Path
from PIL import Image, ImageDraw, ImageFont


ROOT = Path(__file__).resolve().parents[1]
OUT_DIR = ROOT / "PicCode"
OUT_PATH = OUT_DIR / "学迹核心ER图_陈氏样式.png"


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
F_TEXT = font(20)
F_SMALL = font(17)
F_CAP = font(24, True)


ENT = {
    "用户信息": ((260, 650), ["用户编号", "用户名", "密码", "邮箱", "角色"], [(95, 500), (260, 430), (430, 500), (95, 800), (430, 800)]),
    "AI配置": ((650, 260), ["配置编号", "用户编号", "模型", "API密钥"], [(500, 130), (650, 90), (800, 130), (650, 420)]),
    "AI模板": ((1050, 260), ["模板编号", "名称", "基础地址", "默认模型"], [(900, 130), (1050, 90), (1200, 130), (1050, 420)]),
    "笔记分类": ((1050, 620), ["分类编号", "用户编号", "父分类编号", "分类名称"], [(900, 500), (1050, 455), (1210, 500), (1050, 780)]),
    "笔记信息": ((1450, 650), ["笔记编号", "用户编号", "分类编号", "标题", "内容", "摘要"], [(1280, 470), (1450, 420), (1620, 470), (1700, 650), (1620, 830), (1280, 830)]),
    "标签信息": ((1050, 1030), ["标签编号", "用户编号", "标签名", "颜色"], [(900, 900), (1050, 860), (1200, 900), (1050, 1190)]),
    "笔记标签关联": ((1450, 1030), ["编号", "笔记编号", "标签编号"], [(1320, 1190), (1450, 1225), (1580, 1190)]),
    "笔记附件": ((1850, 650), ["附件编号", "用户编号", "笔记编号", "资源类型", "文件路径"], [(1720, 500), (1850, 435), (1980, 500), (2020, 770), (1850, 860)]),
    "AI对话": ((1850, 1030), ["记录编号", "用户编号", "笔记编号", "内容"], [(1710, 900), (1850, 855), (1990, 900), (1850, 1190)]),
    "备份记录": ((650, 1030), ["编号", "用户编号", "文件名", "状态"], [(500, 900), (650, 855), (800, 900), (650, 1190)]),
}


REL = [
    ("用户信息", "AI配置", "配置", "1", "N"),
    ("AI模板", "AI配置", "套用", "1", "N"),
    ("用户信息", "笔记分类", "创建", "1", "N"),
    ("笔记分类", "笔记分类", "包含", "1", "N"),
    ("用户信息", "笔记信息", "撰写", "1", "N"),
    ("笔记分类", "笔记信息", "归类", "1", "N"),
    ("用户信息", "标签信息", "创建", "1", "N"),
    ("标签信息", "笔记标签关联", "绑定", "1", "N"),
    ("笔记信息", "笔记标签关联", "标记", "1", "N"),
    ("笔记信息", "笔记附件", "上传", "1", "N"),
    ("笔记信息", "AI对话", "关联", "1", "N"),
    ("用户信息", "备份记录", "备份", "1", "N"),
]


def center_text(draw, box, text, f):
    x1, y1, x2, y2 = box
    bb = draw.textbbox((0, 0), text, font=f)
    draw.text((x1 + (x2 - x1 - (bb[2] - bb[0])) / 2, y1 + (y2 - y1 - (bb[3] - bb[1])) / 2), text, font=f, fill=(30, 30, 30))


def draw_entity(draw, name):
    (x, y), attrs, attr_pos = ENT[name]
    box = (x - 70, y - 28, x + 70, y + 28)
    draw.rectangle(box, fill="white", outline=(20, 20, 20), width=2)
    center_text(draw, box, name, F_TEXT)
    for attr, (ax, ay) in zip(attrs, attr_pos):
        draw.line((x, y, ax, ay), fill=(70, 70, 70), width=2)
        abox = (ax - 65, ay - 28, ax + 65, ay + 28)
        draw.ellipse(abox, fill="white", outline=(75, 75, 75), width=2)
        center_text(draw, abox, attr, F_SMALL)


def draw_diamond(draw, x, y, text):
    pts = [(x, y - 38), (x + 70, y), (x, y + 38), (x - 70, y)]
    draw.polygon(pts, fill="white", outline=(25, 25, 25))
    draw.line(pts + [pts[0]], fill=(25, 25, 25), width=2)
    center_text(draw, (x - 62, y - 28, x + 62, y + 28), text, F_SMALL)


def draw_relation(draw, a, b, name, c1, c2):
    x1, y1 = ENT[a][0]
    x2, y2 = ENT[b][0]
    if a == b:
        dx, dy = x1 + 220, y1 - 5
        draw_diamond(draw, dx, dy, name)
        draw.line((x1 + 70, y1 - 12, dx - 70, dy), fill=(35, 35, 35), width=2)
        draw.line((dx + 70, dy, x1 + 70, y1 + 12), fill=(35, 35, 35), width=2)
        draw.text((x1 + 90, y1 - 42), c1, font=F_SMALL, fill=(20, 20, 20))
        draw.text((x1 + 90, y1 + 20), c2, font=F_SMALL, fill=(20, 20, 20))
        return
    mx, my = (x1 + x2) / 2, (y1 + y2) / 2
    draw_diamond(draw, mx, my, name)
    draw.line((x1, y1, mx - 70, my), fill=(35, 35, 35), width=2)
    draw.line((mx + 70, my, x2, y2), fill=(35, 35, 35), width=2)
    draw.text(((x1 + mx) / 2, (y1 + my) / 2 - 22), c1, font=F_SMALL, fill=(20, 20, 20))
    draw.text(((x2 + mx) / 2, (y2 + my) / 2 - 22), c2, font=F_SMALL, fill=(20, 20, 20))


def main():
    OUT_DIR.mkdir(exist_ok=True)
    img = Image.new("RGB", (2200, 1350), "white")
    draw = ImageDraw.Draw(img)
    title = "学迹个人笔记知识库网站核心 ER 图"
    bb = draw.textbbox((0, 0), title, font=F_TITLE)
    draw.text(((2200 - (bb[2] - bb[0])) / 2, 28), title, font=F_TITLE, fill=(20, 20, 20))
    for rel in REL:
        draw_relation(draw, *rel)
    for name in ENT:
        draw_entity(draw, name)
    caption = "图 4  学迹核心 ER 图"
    cb = draw.textbbox((0, 0), caption, font=F_CAP)
    cw = cb[2] - cb[0]
    draw.rectangle((1100 - cw / 2 - 14, 1270, 1100 + cw / 2 + 14, 1310), fill="white", outline=(50, 50, 50), width=2)
    draw.text((1100 - cw / 2, 1276), caption, font=F_CAP, fill=(20, 20, 20))
    img.save(OUT_PATH)
    print(OUT_PATH)


if __name__ == "__main__":
    main()
