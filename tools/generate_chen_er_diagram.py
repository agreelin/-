from pathlib import Path
from PIL import Image, ImageDraw, ImageFont


ROOT = Path(__file__).resolve().parents[1]
OUT_DIR = ROOT / "PicCode"
OUT_PATH = OUT_DIR / "学迹数据库ER图_陈氏样式.png"


def font(size, bold=False):
    paths = [
        "C:/Windows/Fonts/simhei.ttf" if bold else "C:/Windows/Fonts/simsun.ttc",
        "C:/Windows/Fonts/msyh.ttc",
        "C:/Windows/Fonts/simhei.ttf",
    ]
    for path in paths:
        try:
            return ImageFont.truetype(path, size)
        except OSError:
            pass
    return ImageFont.load_default()


F_TITLE = font(42, True)
F_TEXT = font(22)
F_SMALL = font(18)
F_CAP = font(30, True)


ENTITIES = {
    "用户信息": {
        "pos": (360, 780),
        "attrs": ["用户编号", "用户名", "密码", "昵称", "邮箱", "头像", "状态", "角色"],
        "attr_pos": [(160, 590), (330, 520), (520, 560), (150, 770), (165, 950), (355, 1060), (565, 990), (600, 790)],
    },
    "邮箱验证码": {
        "pos": (290, 1280),
        "attrs": ["编号", "邮箱", "验证码", "场景", "是否使用", "过期时间"],
        "attr_pos": [(90, 1150), (255, 1090), (450, 1130), (95, 1320), (290, 1450), (490, 1350)],
    },
    "管理员备份": {
        "pos": (300, 1710),
        "attrs": ["编号", "管理员编号", "备份类型", "文件名", "文件路径", "状态"],
        "attr_pos": [(100, 1590), (270, 1530), (500, 1580), (95, 1740), (300, 1880), (515, 1760)],
    },
    "AI模板": {
        "pos": (1060, 250),
        "attrs": ["模板编号", "名称", "标识", "基础地址", "模型列表", "默认模型"],
        "attr_pos": [(850, 120), (1040, 70), (1250, 110), (835, 310), (1060, 430), (1285, 320)],
    },
    "AI配置": {
        "pos": (1050, 620),
        "attrs": ["配置编号", "用户编号", "模板编号", "别名", "API密钥", "模型", "是否默认"],
        "attr_pos": [(830, 500), (1045, 460), (1260, 500), (810, 660), (1010, 790), (1225, 760), (1325, 620)],
    },
    "登录记录": {
        "pos": (1030, 1060),
        "attrs": ["编号", "用户编号", "登录日期", "登录次数"],
        "attr_pos": [(840, 965), (1040, 930), (1240, 970), (1050, 1195)],
    },
    "操作日志": {
        "pos": (1030, 1450),
        "attrs": ["编号", "用户编号", "模块", "操作", "详情", "IP"],
        "attr_pos": [(830, 1330), (1030, 1300), (1245, 1340), (820, 1505), (1030, 1600), (1240, 1520)],
    },
    "备份记录": {
        "pos": (1020, 1830),
        "attrs": ["编号", "用户编号", "文件名", "文件大小", "笔记数量", "状态"],
        "attr_pos": [(820, 1710), (1020, 1680), (1230, 1720), (810, 1870), (1030, 1995), (1240, 1890)],
    },
    "笔记分类": {
        "pos": (1770, 260),
        "attrs": ["分类编号", "用户编号", "父分类编号", "分类名称", "图标", "排序"],
        "attr_pos": [(1540, 120), (1770, 80), (2005, 120), (1530, 320), (1770, 430), (2010, 320)],
    },
    "笔记信息": {
        "pos": (1770, 820),
        "attrs": ["笔记编号", "用户编号", "分类编号", "标题", "内容", "摘要", "封面", "状态"],
        "attr_pos": [(1510, 620), (1700, 550), (1920, 560), (2070, 680), (2070, 860), (1930, 1060), (1700, 1090), (1490, 990)],
    },
    "标签信息": {
        "pos": (1760, 1370),
        "attrs": ["标签编号", "用户编号", "标签名", "颜色"],
        "attr_pos": [(1560, 1250), (1760, 1215), (1960, 1260), (1770, 1510)],
    },
    "笔记标签关联": {
        "pos": (1760, 1710),
        "attrs": ["编号", "笔记编号", "标签编号"],
        "attr_pos": [(1560, 1630), (1760, 1580), (1970, 1640)],
    },
    "历史版本": {
        "pos": (2500, 350),
        "attrs": ["版本编号", "笔记编号", "用户编号", "标题", "版本号", "变更类型"],
        "attr_pos": [(2290, 210), (2500, 160), (2715, 210), (2280, 420), (2500, 520), (2730, 420)],
    },
    "笔记附件": {
        "pos": (2500, 820),
        "attrs": ["附件编号", "用户编号", "笔记编号", "资源类型", "文件路径", "访问地址"],
        "attr_pos": [(2290, 680), (2500, 630), (2710, 680), (2290, 900), (2500, 1020), (2720, 900)],
    },
    "AI对话": {
        "pos": (2500, 1280),
        "attrs": ["记录编号", "用户编号", "笔记编号", "角色", "内容", "会话编号"],
        "attr_pos": [(2290, 1140), (2500, 1090), (2715, 1140), (2290, 1345), (2500, 1450), (2730, 1345)],
    },
    "笔记链接": {
        "pos": (2500, 1740),
        "attrs": ["链接编号", "用户编号", "源笔记编号", "目标笔记编号", "链接文本", "链接类型"],
        "attr_pos": [(2290, 1600), (2500, 1550), (2730, 1600), (2280, 1810), (2500, 1940), (2735, 1810)],
    },
}


RELATIONS = [
    ("用户信息", "AI配置", "配置", "1", "N"),
    ("AI模板", "AI配置", "套用", "1", "N"),
    ("用户信息", "登录记录", "产生", "1", "N"),
    ("用户信息", "笔记分类", "创建", "1", "N"),
    ("笔记分类", "笔记分类", "包含", "1", "N"),
    ("用户信息", "笔记信息", "撰写", "1", "N"),
    ("笔记分类", "笔记信息", "归类", "1", "N"),
    ("用户信息", "标签信息", "创建", "1", "N"),
    ("笔记信息", "笔记标签关联", "标记", "1", "N"),
    ("标签信息", "笔记标签关联", "绑定", "1", "N"),
    ("笔记信息", "历史版本", "保存", "1", "N"),
    ("笔记信息", "笔记附件", "上传", "1", "N"),
    ("笔记信息", "AI对话", "关联", "1", "N"),
    ("用户信息", "操作日志", "记录", "1", "N"),
    ("用户信息", "备份记录", "备份", "1", "N"),
    ("用户信息", "管理员备份", "管理备份", "1", "N"),
    ("用户信息", "邮箱验证码", "验证邮箱", "1", "N"),
    ("笔记信息", "笔记链接", "引用", "1", "N"),
]


def text_center(draw, box, text, f=F_TEXT):
    x1, y1, x2, y2 = box
    bb = draw.textbbox((0, 0), text, font=f)
    w, h = bb[2] - bb[0], bb[3] - bb[1]
    draw.text((x1 + (x2 - x1 - w) / 2, y1 + (y2 - y1 - h) / 2), text, font=f, fill=(40, 40, 40))


def draw_entity(draw, name, x, y):
    w, h = 150, 55
    box = (x - w / 2, y - h / 2, x + w / 2, y + h / 2)
    draw.rectangle(box, fill=(255, 255, 255), outline=(35, 35, 35), width=2)
    text_center(draw, box, name, F_TEXT)


def draw_attr(draw, entity_xy, attr_xy, text):
    ex, ey = entity_xy
    x, y = attr_xy
    rx, ry = 78, 30
    draw.line((ex, ey, x, y), fill=(80, 80, 80), width=2)
    box = (x - rx, y - ry, x + rx, y + ry)
    draw.ellipse(box, fill=(255, 255, 255), outline=(80, 80, 80), width=2)
    text_center(draw, box, text, F_SMALL)


def draw_diamond(draw, x, y, text):
    w, h = 150, 80
    pts = [(x, y - h / 2), (x + w / 2, y), (x, y + h / 2), (x - w / 2, y)]
    draw.polygon(pts, fill=(255, 255, 255), outline=(35, 35, 35))
    draw.line(pts + [pts[0]], fill=(35, 35, 35), width=2)
    text_center(draw, (x - w / 2 + 5, y - h / 2 + 5, x + w / 2 - 5, y + h / 2 - 5), text, F_SMALL)


def entity_center(name):
    return ENTITIES[name]["pos"]


def draw_relation(draw, src, dst, rel, card1, card2):
    x1, y1 = entity_center(src)
    x2, y2 = entity_center(dst)
    if src == dst:
        dx, dy = x1 + 240, y1 - 5
        draw_diamond(draw, dx, dy, rel)
        draw.line((x1 + 75, y1 - 12, dx - 75, dy), fill=(45, 45, 45), width=2)
        draw.line((dx + 75, dy, x1 + 75, y1 + 12), fill=(45, 45, 45), width=2)
        draw.text((x1 + 100, y1 - 45), card1, font=F_SMALL, fill=(20, 20, 20))
        draw.text((x1 + 100, y1 + 20), card2, font=F_SMALL, fill=(20, 20, 20))
        return
    mx, my = (x1 + x2) / 2, (y1 + y2) / 2
    draw_diamond(draw, mx, my, rel)
    draw.line((x1, y1, mx - 75, my), fill=(45, 45, 45), width=2)
    draw.line((mx + 75, my, x2, y2), fill=(45, 45, 45), width=2)
    draw.text(((x1 + mx) / 2, (y1 + my) / 2 - 22), card1, font=F_SMALL, fill=(20, 20, 20))
    draw.text(((x2 + mx) / 2, (y2 + my) / 2 - 22), card2, font=F_SMALL, fill=(20, 20, 20))


def main():
    OUT_DIR.mkdir(exist_ok=True)
    img = Image.new("RGB", (3000, 2200), "white")
    draw = ImageDraw.Draw(img)
    title = "学迹个人笔记知识库网站 ER 图"
    bb = draw.textbbox((0, 0), title, font=F_TITLE)
    draw.text(((3000 - (bb[2] - bb[0])) / 2, 35), title, font=F_TITLE, fill=(20, 20, 20))

    for src, dst, rel, c1, c2 in RELATIONS:
        draw_relation(draw, src, dst, rel, c1, c2)

    for name, data in ENTITIES.items():
        pos = data["pos"]
        for attr, attr_pos in zip(data["attrs"], data["attr_pos"]):
            draw_attr(draw, pos, attr_pos, attr)
        draw_entity(draw, name, *pos)

    caption = "图 4  学迹数据库 ER 图"
    cb = draw.textbbox((0, 0), caption, font=F_CAP)
    cw = cb[2] - cb[0]
    draw.rectangle((1500 - cw / 2 - 16, 2110, 1500 + cw / 2 + 16, 2155), fill=(255, 255, 255), outline=(60, 60, 60), width=2)
    draw.text((1500 - cw / 2, 2115), caption, font=F_CAP, fill=(20, 20, 20))
    img.save(OUT_PATH)
    print(OUT_PATH)


if __name__ == "__main__":
    main()
