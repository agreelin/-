from pathlib import Path
from PIL import Image, ImageDraw, ImageFont


ROOT = Path(__file__).resolve().parents[1]
OUT_DIR = ROOT / "PicCode"
OUT_PATH = OUT_DIR / "学迹数据库全表ER图.png"


def load_font(size, bold=False):
    candidates = [
        "C:/Windows/Fonts/simhei.ttf" if bold else "C:/Windows/Fonts/msyh.ttc",
        "C:/Windows/Fonts/simsun.ttc",
        "C:/Windows/Fonts/simhei.ttf",
    ]
    for candidate in candidates:
        try:
            return ImageFont.truetype(candidate, size)
        except OSError:
            continue
    return ImageFont.load_default()


TITLE_FONT = load_font(42, True)
CAPTION_FONT = load_font(30, True)
TABLE_FONT = load_font(18)
TABLE_BOLD = load_font(19, True)
SMALL_FONT = load_font(16)


TABLES = {
    "sys_user": {
        "cn": "用户表",
        "fields": [
            "PK id",
            "username",
            "password",
            "nickname",
            "email",
            "avatar",
            "ai_shortcut",
            "FK active_provider_id",
            "status",
            "role",
            "deleted",
            "create_time",
            "update_time",
        ],
    },
    "email_verification_code": {
        "cn": "邮箱验证码表",
        "fields": [
            "PK id",
            "email",
            "code",
            "scene",
            "used",
            "send_ip",
            "expire_time",
            "verify_time",
            "create_time",
            "update_time",
        ],
    },
    "ai_provider_template": {
        "cn": "AI提供商模板表",
        "fields": [
            "PK id",
            "name",
            "slug",
            "base_url",
            "models",
            "default_model",
            "auth_header",
            "auth_prefix",
            "api_doc_url",
            "logo_url",
            "sort_order",
            "is_active",
            "create_time",
            "update_time",
        ],
    },
    "ai_provider_config": {
        "cn": "用户AI配置表",
        "fields": [
            "PK id",
            "FK user_id",
            "FK template_id",
            "alias",
            "base_url",
            "api_key",
            "model",
            "is_default",
            "deleted",
            "create_time",
            "update_time",
        ],
    },
    "user_login_log": {
        "cn": "用户登录记录表",
        "fields": ["PK id", "FK user_id", "login_date", "login_count"],
    },
    "note_category": {
        "cn": "笔记分类表",
        "fields": [
            "PK id",
            "FK user_id",
            "FK parent_id",
            "name",
            "icon",
            "sort_order",
            "deleted",
            "create_time",
            "update_time",
        ],
    },
    "note_tag": {
        "cn": "标签表",
        "fields": [
            "PK id",
            "FK user_id",
            "name",
            "color",
            "deleted",
            "create_time",
            "update_time",
        ],
    },
    "note_info": {
        "cn": "笔记主表",
        "fields": [
            "PK id",
            "FK user_id",
            "FK category_id",
            "title",
            "content",
            "summary",
            "cover",
            "is_top",
            "is_starred",
            "view_count",
            "word_count",
            "status",
            "deleted",
            "delete_time",
            "create_time",
            "update_time",
        ],
    },
    "note_version": {
        "cn": "笔记历史版本表",
        "fields": [
            "PK id",
            "FK note_id",
            "FK user_id",
            "title",
            "content",
            "category_id",
            "cover",
            "status",
            "is_top",
            "is_starred",
            "word_count",
            "summary",
            "version_no",
            "change_type",
            "create_time",
        ],
    },
    "note_tag_relation": {
        "cn": "笔记标签关联表",
        "fields": ["PK id", "FK note_id", "FK tag_id"],
    },
    "note_link": {
        "cn": "笔记链接表",
        "fields": [
            "PK id",
            "FK user_id",
            "FK source_note_id",
            "FK target_note_id",
            "link_text",
            "link_type",
            "create_time",
        ],
    },
    "ai_chat_record": {
        "cn": "AI对话记录表",
        "fields": [
            "PK id",
            "FK user_id",
            "FK note_id",
            "role",
            "content",
            "tokens",
            "session_id",
            "create_time",
        ],
    },
    "backup_record": {
        "cn": "用户备份记录表",
        "fields": [
            "PK id",
            "FK user_id",
            "file_name",
            "file_size",
            "note_count",
            "backup_type",
            "status",
            "create_time",
        ],
    },
    "operation_log": {
        "cn": "操作日志表",
        "fields": [
            "PK id",
            "FK user_id",
            "module",
            "operation",
            "detail",
            "ip",
            "create_time",
        ],
    },
    "admin_backup_record": {
        "cn": "管理员备份记录表",
        "fields": [
            "PK id",
            "FK admin_user_id",
            "backup_type",
            "file_name",
            "file_path",
            "file_size",
            "status",
            "create_time",
        ],
    },
    "note_asset": {
        "cn": "笔记附件表",
        "fields": [
            "PK id",
            "FK user_id",
            "FK note_id",
            "asset_type",
            "origin_name",
            "mime_type",
            "file_ext",
            "file_size",
            "file_path",
            "access_url",
            "sha256",
            "storage_type",
            "deleted",
            "create_time",
            "update_time",
        ],
    },
}


POSITIONS = {
    "sys_user": (80, 430),
    "email_verification_code": (80, 1050),
    "admin_backup_record": (80, 1460),
    "ai_provider_template": (790, 90),
    "ai_provider_config": (790, 520),
    "user_login_log": (790, 1000),
    "operation_log": (790, 1330),
    "backup_record": (790, 1690),
    "note_category": (1510, 120),
    "note_info": (1510, 560),
    "note_tag": (1510, 1290),
    "note_tag_relation": (1510, 1630),
    "note_version": (2230, 150),
    "note_asset": (2230, 740),
    "ai_chat_record": (2230, 1370),
    "note_link": (2230, 1740),
}


RELATIONS = [
    ("sys_user", "ai_provider_config", "1", "N", "user_id"),
    ("ai_provider_template", "ai_provider_config", "1", "N", "template_id"),
    ("ai_provider_config", "sys_user", "1", "N", "active_provider_id"),
    ("sys_user", "user_login_log", "1", "N", "user_id"),
    ("sys_user", "note_category", "1", "N", "user_id"),
    ("note_category", "note_category", "1", "N", "parent_id"),
    ("sys_user", "note_info", "1", "N", "user_id"),
    ("note_category", "note_info", "1", "N", "category_id"),
    ("sys_user", "note_tag", "1", "N", "user_id"),
    ("note_info", "note_tag_relation", "1", "N", "note_id"),
    ("note_tag", "note_tag_relation", "1", "N", "tag_id"),
    ("note_info", "note_version", "1", "N", "note_id"),
    ("sys_user", "note_version", "1", "N", "user_id"),
    ("note_info", "note_asset", "1", "N", "note_id"),
    ("sys_user", "note_asset", "1", "N", "user_id"),
    ("note_info", "ai_chat_record", "1", "N", "note_id"),
    ("sys_user", "ai_chat_record", "1", "N", "user_id"),
    ("sys_user", "backup_record", "1", "N", "user_id"),
    ("sys_user", "operation_log", "1", "N", "user_id"),
    ("sys_user", "admin_backup_record", "1", "N", "admin_user_id"),
    ("sys_user", "note_link", "1", "N", "user_id"),
    ("note_info", "note_link", "1", "N", "source_note_id"),
    ("note_info", "note_link", "1", "N", "target_note_id"),
]


CUSTOM_PATHS = {
    ("sys_user", "admin_backup_record", "admin_user_id"): [(530, 690), (650, 690), (650, 1910), (80, 1910)],
    ("sys_user", "backup_record", "user_id"): [(530, 760), (660, 760), (660, 2045), (790, 2045)],
    ("sys_user", "operation_log", "user_id"): [(530, 735), (675, 735), (675, 1550), (790, 1550)],
    ("sys_user", "user_login_log", "user_id"): [(530, 620), (680, 620), (680, 1100), (790, 1100)],
    ("sys_user", "ai_provider_config", "user_id"): [(530, 590), (710, 590), (710, 690), (790, 690)],
}


def text_box(draw, xy, text, font, fill=(48, 48, 48), anchor=None):
    draw.text(xy, text, font=font, fill=fill, anchor=anchor)


def table_size(table):
    width = 450
    height = 46 + len(table["fields"]) * 26 + 20
    return width, height


def draw_table(draw, name):
    table = TABLES[name]
    x, y = POSITIONS[name]
    w, h = table_size(table)
    draw.rounded_rectangle((x + 6, y + 6, x + w + 6, y + h + 6), radius=8, fill=(225, 225, 225))
    draw.rounded_rectangle((x, y, x + w, y + h), radius=8, fill=(255, 255, 255), outline=(70, 70, 70), width=2)
    draw.rounded_rectangle((x, y, x + w, y + 46), radius=8, fill=(242, 242, 242), outline=(70, 70, 70), width=2)
    draw.line((x, y + 46, x + w, y + 46), fill=(70, 70, 70), width=2)
    text_box(draw, (x + w / 2, y + 14), f"{name}（{table['cn']}）", TABLE_BOLD, anchor="ma")
    fy = y + 58
    for field in table["fields"]:
        color = (20, 20, 20) if field.startswith("PK ") else (60, 60, 60)
        if field.startswith("FK "):
            color = (35, 80, 120)
        text_box(draw, (x + 24, fy), field, TABLE_FONT, fill=color)
        fy += 26
    return (x, y, x + w, y + h)


def center_of(name):
    x, y = POSITIONS[name]
    w, h = table_size(TABLES[name])
    return x + w / 2, y + h / 2


def side_point(name, toward):
    x, y = POSITIONS[name]
    w, h = table_size(TABLES[name])
    cx, cy = x + w / 2, y + h / 2
    tx, ty = toward
    dx, dy = tx - cx, ty - cy
    if abs(dx) / w > abs(dy) / h:
        return (x + w if dx > 0 else x, cy)
    return (cx, y + h if dy > 0 else y)


def draw_relation(draw, src, dst, left_card, right_card, label):
    sc = center_of(src)
    dc = center_of(dst)
    start = side_point(src, dc)
    end = side_point(dst, sc)
    color = (75, 75, 75)

    if (src, dst, label) in CUSTOM_PATHS:
        pts = CUSTOM_PATHS[(src, dst, label)]
    elif src == dst:
        x, y = POSITIONS[src]
        w, h = table_size(TABLES[src])
        pts = [(x + w, y + 80), (x + w + 90, y + 80), (x + w + 90, y + h - 40), (x + w, y + h - 40)]
    else:
        midx = (start[0] + end[0]) / 2
        if abs(start[0] - end[0]) > 80 and abs(start[1] - end[1]) > 80:
            pts = [start, (midx, start[1]), (midx, end[1]), end]
        else:
            pts = [start, end]

    for a, b in zip(pts[:-1], pts[1:]):
        draw.line((a, b), fill=color, width=2)

    def small_label(point, text, ox=0, oy=0):
        x, y = point
        bbox = draw.textbbox((x + ox, y + oy), text, font=SMALL_FONT)
        pad = 3
        draw.rectangle((bbox[0] - pad, bbox[1] - pad, bbox[2] + pad, bbox[3] + pad), fill=(255, 255, 255))
        draw.text((x + ox, y + oy), text, font=SMALL_FONT, fill=(20, 20, 20))

    small_label(start, left_card, 4, -20)
    small_label(end, right_card, -22, -20)
    if label:
        lx = sum(p[0] for p in pts) / len(pts)
        ly = sum(p[1] for p in pts) / len(pts)
        bbox = draw.textbbox((lx, ly), label, font=SMALL_FONT)
        draw.rounded_rectangle((bbox[0] - 5, bbox[1] - 3, bbox[2] + 5, bbox[3] + 3), radius=4, fill=(255, 255, 255), outline=(185, 185, 185))
        draw.text((lx, ly), label, font=SMALL_FONT, fill=(75, 75, 75))


def draw_legend(draw):
    x, y = 80, 80
    draw.rounded_rectangle((x, y, x + 560, y + 210), radius=10, fill=(255, 255, 255), outline=(90, 90, 90), width=2)
    text_box(draw, (x + 24, y + 22), "图例", TABLE_BOLD)
    items = [
        "PK：主键字段",
        "FK：由字段名和业务代码承载的表间关联",
        "1 / N：一端与多端关系",
        "说明：SQL 未声明 FOREIGN KEY，本图按实际表字段与代码使用关系绘制",
    ]
    for i, item in enumerate(items):
        text_box(draw, (x + 24, y + 62 + i * 34), item, TABLE_FONT)


def main():
    OUT_DIR.mkdir(exist_ok=True)
    image = Image.new("RGB", (2760, 2200), "white")
    draw = ImageDraw.Draw(image)
    text_box(draw, (1380, 28), "学迹个人笔记知识库网站数据库全表 ER 图", TITLE_FONT, fill=(20, 20, 20), anchor="ma")
    draw_legend(draw)

    for src, dst, left_card, right_card, label in RELATIONS:
        draw_relation(draw, src, dst, left_card, right_card, label)

    for name in TABLES:
        draw_table(draw, name)

    caption = "图 4  学迹数据库全表 ER 图"
    bbox = draw.textbbox((0, 0), caption, font=CAPTION_FONT)
    tw = bbox[2] - bbox[0]
    draw.rectangle((1380 - tw / 2 - 16, 2138, 1380 + tw / 2 + 16, 2182), fill=(255, 255, 255), outline=(80, 80, 80), width=2)
    text_box(draw, (1380, 2142), caption, CAPTION_FONT, fill=(20, 20, 20), anchor="ma")
    image.save(OUT_PATH)
    print(OUT_PATH)


if __name__ == "__main__":
    main()
