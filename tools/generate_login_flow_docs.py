from pathlib import Path

from PIL import Image, ImageDraw, ImageFont
from docx import Document
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.enum.section import WD_SECTION
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Pt, RGBColor


ROOT = Path(__file__).resolve().parents[1]
OUT_DIR = ROOT / "PicCode"
DOCX_PATH = ROOT / "学迹系统登录流程设计.docx"
PNG_PATH = OUT_DIR / "学迹系统登录流程图.png"


def font(size, bold=False):
    candidates = [
        "C:/Windows/Fonts/simhei.ttf" if bold else "C:/Windows/Fonts/simsun.ttc",
        "C:/Windows/Fonts/msyh.ttc",
        "C:/Windows/Fonts/simhei.ttf",
    ]
    for item in candidates:
        try:
            return ImageFont.truetype(item, size)
        except OSError:
            continue
    return ImageFont.load_default()


FONT_TEXT = font(22)
FONT_SMALL = font(18)
FONT_CAPTION = font(24, bold=True)


def text_size(draw, text, fnt):
    box = draw.multiline_textbbox((0, 0), text, font=fnt, spacing=4, align="center")
    return box[2] - box[0], box[3] - box[1]


def draw_centered_text(draw, box, text, fnt=FONT_TEXT, fill=(65, 65, 65)):
    x1, y1, x2, y2 = box
    w, h = text_size(draw, text, fnt)
    draw.multiline_text(
        (x1 + (x2 - x1 - w) / 2, y1 + (y2 - y1 - h) / 2),
        text,
        font=fnt,
        fill=fill,
        spacing=4,
        align="center",
    )


def shadow(draw, box):
    x1, y1, x2, y2 = box
    draw.rounded_rectangle((x1 + 5, y1 + 5, x2 + 5, y2 + 5), radius=0, fill=(232, 232, 232))


def draw_rect(draw, box, text):
    shadow(draw, box)
    draw.rectangle(box, fill=(250, 250, 250), outline=(150, 150, 150), width=2)
    draw_centered_text(draw, box, text)


def draw_round(draw, box, text):
    x1, y1, x2, y2 = box
    draw.rounded_rectangle((x1 + 5, y1 + 5, x2 + 5, y2 + 5), radius=40, fill=(232, 232, 232))
    draw.rounded_rectangle(box, radius=40, fill=(250, 250, 250), outline=(150, 150, 150), width=2)
    draw_centered_text(draw, box, text)


def draw_diamond(draw, cx, cy, w, h, text):
    pts = [(cx, cy - h / 2), (cx + w / 2, cy), (cx, cy + h / 2), (cx - w / 2, cy)]
    draw.polygon([(x + 5, y + 5) for x, y in pts], fill=(232, 232, 232))
    draw.polygon(pts, fill=(250, 250, 250), outline=(150, 150, 150))
    draw.line(pts + [pts[0]], fill=(150, 150, 150), width=2)
    draw_centered_text(draw, (cx - w / 2 + 8, cy - h / 2 + 8, cx + w / 2 - 8, cy + h / 2 - 8), text, FONT_SMALL)


def arrow(draw, start, end, width=3):
    draw.line((start, end), fill=(55, 55, 55), width=width)
    sx, sy = start
    ex, ey = end
    if abs(ex - sx) > abs(ey - sy):
        if ex >= sx:
            pts = [(ex, ey), (ex - 14, ey - 8), (ex - 14, ey + 8)]
        else:
            pts = [(ex, ey), (ex + 14, ey - 8), (ex + 14, ey + 8)]
    else:
        if ey >= sy:
            pts = [(ex, ey), (ex - 8, ey - 14), (ex + 8, ey - 14)]
        else:
            pts = [(ex, ey), (ex - 8, ey + 14), (ex + 8, ey + 14)]
    draw.polygon(pts, fill=(55, 55, 55))


def polyline_arrow(draw, points, width=3):
    for a, b in zip(points[:-2], points[1:-1]):
        draw.line((a, b), fill=(55, 55, 55), width=width)
    arrow(draw, points[-2], points[-1], width)


def label(draw, xy, text):
    draw.text(xy, text, font=FONT_SMALL, fill=(65, 65, 65))


def generate_flow_png():
    OUT_DIR.mkdir(exist_ok=True)
    img = Image.new("RGB", (1000, 1320), "white")
    draw = ImageDraw.Draw(img)

    x = 500
    draw_round(draw, (415, 20, 585, 78), "开始")
    draw_rect(draw, (345, 150, 655, 215), "进入登录页\n输入用户名/邮箱和密码")
    draw_diamond(draw, x, 325, 285, 105, "前端判断账号\n或密码是否为空")
    draw_rect(draw, (55, 285, 295, 365), "提示请输入用户名/\n邮箱和密码")
    draw_rect(draw, (365, 440, 635, 505), "提交登录请求\n/api/auth/login")
    draw_diamond(draw, x, 615, 285, 105, "后端判断账号\n是否为空")
    draw_rect(draw, (55, 575, 295, 655), "提示用户名不能为空")
    draw_diamond(draw, x, 785, 285, 105, "后端判断密码\n是否为空")
    draw_rect(draw, (710, 745, 950, 825), "提示密码不能为空")
    draw_diamond(draw, x, 960, 305, 115, "按用户名或邮箱\n查询用户并匹配密码")
    draw_rect(draw, (710, 920, 950, 1000), "提示用户名或密码错误")
    draw_diamond(draw, x, 1140, 265, 105, "账号状态是否启用")
    draw_rect(draw, (55, 1100, 295, 1180), "提示账号已被禁用")
    draw_rect(draw, (360, 1240, 640, 1305), "生成 JWT，记录登录\n进入首页")

    # Main downward path
    arrow(draw, (500, 78), (500, 150))
    arrow(draw, (500, 215), (500, 273))
    label(draw, (518, 384), "否")
    arrow(draw, (500, 378), (500, 440))
    arrow(draw, (500, 505), (500, 563))
    label(draw, (518, 675), "否")
    arrow(draw, (500, 668), (500, 733))
    label(draw, (518, 848), "否")
    arrow(draw, (500, 838), (500, 903))
    label(draw, (518, 1022), "是")
    arrow(draw, (500, 1018), (500, 1088))
    label(draw, (518, 1198), "是")
    arrow(draw, (500, 1193), (500, 1240))

    # Error branches and loops
    label(draw, (315, 312), "是")
    arrow(draw, (358, 325), (295, 325))
    polyline_arrow(draw, [(55, 325), (28, 325), (28, 182), (345, 182)])

    label(draw, (315, 602), "是")
    arrow(draw, (358, 615), (295, 615))
    polyline_arrow(draw, [(55, 615), (28, 615), (28, 182), (345, 182)])

    label(draw, (655, 770), "是")
    arrow(draw, (642, 785), (710, 785))
    polyline_arrow(draw, [(950, 785), (975, 785), (975, 182), (655, 182)])

    label(draw, (655, 948), "否")
    arrow(draw, (652, 960), (710, 960))
    polyline_arrow(draw, [(950, 960), (975, 960), (975, 182), (655, 182)])

    label(draw, (315, 1127), "否")
    arrow(draw, (368, 1140), (295, 1140))
    polyline_arrow(draw, [(55, 1140), (28, 1140), (28, 182), (345, 182)])

    caption = "图 3  学迹系统登录流程图"
    cw, ch = text_size(draw, caption, FONT_CAPTION)
    cap_box = (500 - cw / 2 - 10, 1320, 500 + cw / 2 + 10, 1352)
    # Crop canvas includes caption by extending if needed.
    final = Image.new("RGB", (1000, 1375), "white")
    final.paste(img, (0, 0))
    draw = ImageDraw.Draw(final)
    draw.rectangle(cap_box, fill=(255, 255, 255), outline=(120, 120, 120), width=2)
    draw.text((500 - cw / 2, 1323), caption, font=FONT_CAPTION, fill=(20, 20, 20))
    final.save(PNG_PATH)


def set_cell_shading(cell, fill):
    tc_pr = cell._tc.get_or_add_tcPr()
    shd = OxmlElement("w:shd")
    shd.set(qn("w:fill"), fill)
    tc_pr.append(shd)


def set_cell_text(cell, text, bold=False):
    cell.text = ""
    paragraph = cell.paragraphs[0]
    paragraph.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = paragraph.add_run(text)
    run.bold = bold
    run.font.name = "宋体"
    run._element.rPr.rFonts.set(qn("w:eastAsia"), "宋体")
    run.font.size = Pt(10.5)


def add_caption(document, text):
    p = document.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = p.add_run(text)
    run.bold = True
    run.font.name = "宋体"
    run._element.rPr.rFonts.set(qn("w:eastAsia"), "宋体")
    run.font.size = Pt(10.5)


def style_doc(document):
    section = document.sections[0]
    section.page_width = Cm(21)
    section.page_height = Cm(29.7)
    section.top_margin = Cm(2.4)
    section.bottom_margin = Cm(2.2)
    section.left_margin = Cm(2.6)
    section.right_margin = Cm(2.4)

    styles = document.styles
    normal = styles["Normal"]
    normal.font.name = "宋体"
    normal._element.rPr.rFonts.set(qn("w:eastAsia"), "宋体")
    normal.font.size = Pt(10.5)
    normal.paragraph_format.first_line_indent = Pt(21)
    normal.paragraph_format.line_spacing = 1.5
    normal.paragraph_format.space_after = Pt(0)

    for name, size in [("Heading 1", 16), ("Heading 2", 14), ("Heading 3", 12)]:
        style = styles[name]
        style.font.name = "黑体"
        style._element.rPr.rFonts.set(qn("w:eastAsia"), "黑体")
        style.font.size = Pt(size)
        style.font.bold = True
        style.font.color.rgb = RGBColor(0, 0, 0)
        style.paragraph_format.first_line_indent = None
        style.paragraph_format.space_before = Pt(8)
        style.paragraph_format.space_after = Pt(6)
        style.paragraph_format.line_spacing = 1.5


def add_body_paragraph(document, text):
    p = document.add_paragraph(text)
    for run in p.runs:
        run.font.name = "宋体"
        run._element.rPr.rFonts.set(qn("w:eastAsia"), "宋体")
        run.font.size = Pt(10.5)
    return p


def generate_docx():
    document = Document()
    style_doc(document)

    title = document.add_paragraph()
    title.alignment = WD_ALIGN_PARAGRAPH.CENTER
    title.paragraph_format.first_line_indent = None
    run = title.add_run("学迹个人笔记知识库网站登录流程设计")
    run.bold = True
    run.font.name = "黑体"
    run._element.rPr.rFonts.set(qn("w:eastAsia"), "黑体")
    run.font.size = Pt(18)

    document.add_heading("二、流程设计", level=1)
    add_body_paragraph(
        document,
        "本项目的登录功能由前端登录页面、后端认证接口和数据库用户信息共同完成。用户访问系统时，若未携带本地保存的登录令牌，路由守卫会将需要登录后访问的页面重定向到 /login。登录页面提供用户名或邮箱、密码两个输入项，同时提供跳转到注册页面的入口，用户在独立登录页面完成认证操作。",
    )
    add_body_paragraph(
        document,
        "用户在登录页输入用户名或邮箱及密码后，前端会首先判断账号输入框和密码输入框是否为空。若任一字段为空，页面直接提示“请输入用户名/邮箱和密码”，不会向后台提交请求。当前端校验通过后，系统调用 /api/auth/login 接口，将用户名或邮箱字段和密码字段提交给后台认证服务。",
    )
    add_body_paragraph(
        document,
        "后台 AuthController 接收登录请求后，使用 UserLoginDTO 对请求参数进行非空校验，其中 username 字段不能为空，password 字段不能为空。校验通过后，AuthServiceImpl 会对账号字段进行 trim 处理，并按照用户名或邮箱在 sys_user 用户表中查询一条用户记录。若查询不到用户，系统返回“用户名或密码错误”。若用户存在，系统继续使用 PasswordEncoder 对输入密码和数据库中保存的加密密码进行匹配判断；匹配失败时同样返回“用户名或密码错误”。",
    )
    add_body_paragraph(
        document,
        "在账号和密码匹配成功后，系统还会判断用户状态是否为启用状态。若用户状态不是启用状态，后台返回“账号已被禁用，请联系管理员”。只有当账号不为空、密码不为空、能够按用户名或邮箱查询到用户、密码匹配成功并且账号状态启用时，登录才被视为成功。登录成功后，后台生成 JWT 登录令牌，记录本次登录信息，并返回令牌及用户基本信息；前端将令牌保存到 localStorage 的 xueji_token 中，将用户信息写入认证状态管理，并跳转到 /home 首页。后续接口请求会通过请求拦截器自动携带 Authorization: Bearer token 请求头。",
    )

    document.add_picture(str(PNG_PATH), width=Cm(13.5))
    last = document.paragraphs[-1]
    last.alignment = WD_ALIGN_PARAGRAPH.CENTER
    last.paragraph_format.first_line_indent = None
    add_caption(document, "图 3  学迹系统登录流程图")

    document.add_heading("登录流程判断说明", level=2)
    table = document.add_table(rows=1, cols=4)
    table.style = "Table Grid"
    headers = ["流程环节", "实际实现位置", "判断内容", "处理结果"]
    for idx, text in enumerate(headers):
        set_cell_shading(table.rows[0].cells[idx], "EDEDED")
        set_cell_text(table.rows[0].cells[idx], text, True)

    rows = [
        ("访问受保护页面", "frontend/src/router/index.js", "是否存在 xueji_token", "不存在时跳转 /login；已登录用户访问 /login 或 /register 时跳转 /home"),
        ("前端登录提交", "frontend/src/views/auth/LoginView.vue", "用户名/邮箱和密码是否填写", "任一为空时提示“请输入用户名/邮箱和密码”，不提交后台"),
        ("登录接口接收", "backend/src/main/java/com/xueji/controller/AuthController.java", "POST /api/auth/login 参数是否满足校验", "参数不合法时由全局异常处理返回 400 和对应提示"),
        ("账号查询", "backend/src/main/java/com/xueji/service/impl/AuthServiceImpl.java", "按 username 或 email 查询 sys_user", "查询不到时返回“用户名或密码错误”"),
        ("密码匹配", "backend/src/main/java/com/xueji/service/impl/AuthServiceImpl.java", "PasswordEncoder.matches 是否通过", "匹配失败时返回“用户名或密码错误”"),
        ("账号状态判断", "backend/src/main/java/com/xueji/service/impl/AuthServiceImpl.java", "用户 status 是否等于 1", "未启用时返回“账号已被禁用，请联系管理员”"),
        ("登录成功处理", "backend 与 frontend 认证状态代码", "生成 JWT、返回用户信息并保存令牌", "前端保存 xueji_token，进入 /home，后续请求携带 Bearer Token"),
    ]
    for row in rows:
        cells = table.add_row().cells
        for idx, text in enumerate(row):
            set_cell_text(cells[idx], text)
            cells[idx].paragraphs[0].alignment = WD_ALIGN_PARAGRAPH.LEFT if idx != 0 else WD_ALIGN_PARAGRAPH.CENTER

    document.add_heading("注册入口关联说明", level=2)
    add_body_paragraph(
        document,
        "登录页底部提供“去注册”链接，跳转到 /register 注册页面。注册页面实际实现了用户名、邮箱、邮箱验证码、密码、确认密码和昵称输入；前端会校验必填项、邮箱格式和两次密码是否一致，邮箱验证码通过 /api/auth/email-code/send 发送。后台注册流程会判断用户名是否被占用、邮箱是否被占用，并校验邮箱验证码，校验通过后将加密后的密码写入 sys_user 用户表。注册成功后页面提示用户登录，并跳转回 /login。本文登录流程图仅绘制登录认证主流程，未将注册流程展开为登录判断分支。",
    )

    document.save(DOCX_PATH)


if __name__ == "__main__":
    generate_flow_png()
    generate_docx()
    print(PNG_PATH)
    print(DOCX_PATH)
