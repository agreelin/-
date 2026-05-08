from html import escape
from pathlib import Path
from xml.etree import ElementTree as ET

from generate_database_er_diagram import TABLES, table_size


ROOT = Path(__file__).resolve().parents[1]
OUT_DIR = ROOT / "PicCode"
OUT_PATH = OUT_DIR / "学迹数据库ER图_两表一图.drawio"
OUT_COPY_PATH = OUT_DIR / "xueji_database_er_pair_pages.drawio"


PAIR_PAGES = [
    ("01 用户-登录记录", "sys_user", "user_login_log", [("sys_user", "user_login_log", "1", "N", "user_id")]),
    ("02 用户-AI配置", "sys_user", "ai_provider_config", [
        ("sys_user", "ai_provider_config", "1", "N", "user_id"),
        ("ai_provider_config", "sys_user", "1", "N", "active_provider_id"),
    ]),
    ("03 AI模板-AI配置", "ai_provider_template", "ai_provider_config", [
        ("ai_provider_template", "ai_provider_config", "1", "N", "template_id")
    ]),
    ("04 用户-笔记分类", "sys_user", "note_category", [("sys_user", "note_category", "1", "N", "user_id")]),
    ("05 分类-笔记主表", "note_category", "note_info", [
        ("note_category", "note_info", "1", "N", "category_id")
    ]),
    ("06 用户-笔记主表", "sys_user", "note_info", [("sys_user", "note_info", "1", "N", "user_id")]),
    ("07 用户-标签", "sys_user", "note_tag", [("sys_user", "note_tag", "1", "N", "user_id")]),
    ("08 笔记-标签关联", "note_info", "note_tag_relation", [
        ("note_info", "note_tag_relation", "1", "N", "note_id")
    ]),
    ("09 标签-标签关联", "note_tag", "note_tag_relation", [
        ("note_tag", "note_tag_relation", "1", "N", "tag_id")
    ]),
    ("10 笔记-历史版本", "note_info", "note_version", [
        ("note_info", "note_version", "1", "N", "note_id")
    ]),
    ("11 用户-历史版本", "sys_user", "note_version", [
        ("sys_user", "note_version", "1", "N", "user_id")
    ]),
    ("12 笔记-附件", "note_info", "note_asset", [("note_info", "note_asset", "1", "N", "note_id")]),
    ("13 用户-附件", "sys_user", "note_asset", [("sys_user", "note_asset", "1", "N", "user_id")]),
    ("14 笔记-AI对话", "note_info", "ai_chat_record", [
        ("note_info", "ai_chat_record", "1", "N", "note_id")
    ]),
    ("15 用户-AI对话", "sys_user", "ai_chat_record", [
        ("sys_user", "ai_chat_record", "1", "N", "user_id")
    ]),
    ("16 用户-备份记录", "sys_user", "backup_record", [("sys_user", "backup_record", "1", "N", "user_id")]),
    ("17 用户-操作日志", "sys_user", "operation_log", [("sys_user", "operation_log", "1", "N", "user_id")]),
    ("18 管理员-备份记录", "sys_user", "admin_backup_record", [
        ("sys_user", "admin_backup_record", "1", "N", "admin_user_id")
    ]),
    ("19 用户-笔记链接", "sys_user", "note_link", [("sys_user", "note_link", "1", "N", "user_id")]),
    ("20 笔记-源链接", "note_info", "note_link", [
        ("note_info", "note_link", "1", "N", "source_note_id")
    ]),
    ("21 笔记-目标链接", "note_info", "note_link", [
        ("note_info", "note_link", "1", "N", "target_note_id")
    ]),
    ("22 分类自关联", "note_category", "note_category", [
        ("note_category", "note_category", "1", "N", "parent_id")
    ]),
    ("23 用户-邮箱验证码", "sys_user", "email_verification_code", []),
]


def label_for_table(name):
    table = TABLES[name]
    lines = [
        f"<div style='font-size:16px;font-weight:bold;text-align:center'>{escape(name)}（{escape(table['cn'])}）</div>",
        "<hr size='1'/>",
    ]
    for field in table["fields"]:
        color = "#1f4e79" if field.startswith("FK ") else "#222222"
        weight = "bold" if field.startswith("PK ") else "normal"
        lines.append(
            f"<div style='font-size:13px;text-align:left;color:{color};font-weight:{weight}'>"
            f"{escape(field)}</div>"
        )
    return "".join(lines)


def make_cell(xml_parent, cell_id, **attrs):
    cell_attrs = {"id": str(cell_id)}
    cell_attrs.update({k: str(v) for k, v in attrs.items() if v is not None})
    return ET.SubElement(xml_parent, "mxCell", cell_attrs)


def add_geometry(cell, x=None, y=None, width=None, height=None, relative=None):
    attrs = {"as": "geometry"}
    if x is not None:
        attrs["x"] = str(x)
    if y is not None:
        attrs["y"] = str(y)
    if width is not None:
        attrs["width"] = str(width)
    if height is not None:
        attrs["height"] = str(height)
    if relative is not None:
        attrs["relative"] = str(relative)
    return ET.SubElement(cell, "mxGeometry", attrs)


def add_text(root, cell_id, value, x, y, w, h, size=16, bold=False):
    style = (
        "text;html=1;strokeColor=none;fillColor=none;align=center;"
        f"verticalAlign=middle;whiteSpace=wrap;rounded=0;fontSize={size};"
    )
    if bold:
        style += "fontStyle=1;"
    cell = make_cell(root, cell_id, value=value, style=style, vertex="1", parent="1")
    add_geometry(cell, x, y, w, h)


def add_table(root, cell_id, name, x, y):
    w, h = table_size(TABLES[name])
    style = (
        "rounded=1;whiteSpace=wrap;html=1;arcSize=4;shadow=1;"
        "fillColor=#ffffff;strokeColor=#333333;strokeWidth=2;spacing=12;"
    )
    cell = make_cell(root, cell_id, value=label_for_table(name), style=style, vertex="1", parent="1")
    add_geometry(cell, x, y, w, h)
    return cell_id


def add_edge(root, edge_id, source_id, target_id, src_card, dst_card, label):
    value = f"{src_card} : {dst_card}"
    if label:
        value += f"  {label}"
    style = (
        "edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;"
        "html=1;endArrow=none;startArrow=none;strokeColor=#555555;fontSize=14;"
    )
    edge = make_cell(
        root,
        edge_id,
        value=value,
        style=style,
        edge="1",
        parent="1",
        source=source_id,
        target=target_id,
    )
    add_geometry(edge, relative=1)


def build_page(mxfile, page_index, page_name, left_table, right_table, relations):
    diagram = ET.SubElement(mxfile, "diagram", {"id": f"xueji-er-pair-{page_index}", "name": page_name})
    model = ET.SubElement(
        diagram,
        "mxGraphModel",
        {
            "dx": "1200",
            "dy": "900",
            "grid": "1",
            "gridSize": "10",
            "guides": "1",
            "tooltips": "1",
            "connect": "1",
            "arrows": "1",
            "fold": "1",
            "page": "1",
            "pageScale": "1",
            "pageWidth": "1400",
            "pageHeight": "1000",
            "math": "0",
            "shadow": "0",
        },
    )
    root = ET.SubElement(model, "root")
    make_cell(root, "0")
    make_cell(root, "1", parent="0")

    add_text(root, f"title_{page_index}", f"{page_name} ER 图", 280, 30, 820, 46, size=26, bold=True)
    add_text(
        root,
        f"note_{page_index}",
        "说明：SQL 未声明 FOREIGN KEY；图中 FK 与 1/N 按实际字段和业务代码使用关系绘制。",
        250,
        82,
        880,
        34,
        size=13,
    )

    left_id = add_table(root, f"left_{page_index}_{left_table}", left_table, 110, 150)
    if left_table == right_table:
        right_id = left_id
    else:
        right_id = add_table(root, f"right_{page_index}_{right_table}", right_table, 820, 150)

    for edge_index, relation in enumerate(relations, start=1):
        src, dst, src_card, dst_card, label = relation
        src_id = left_id if src == left_table else right_id
        dst_id = left_id if dst == left_table else right_id
        add_edge(root, f"edge_{page_index}_{edge_index}", src_id, dst_id, src_card, dst_card, label)

    if not relations:
        add_text(
            root,
            f"no_relation_{page_index}",
            "该表与另一表之间未在 SQL 中声明直接外键；按业务模块并列展示。",
            470,
            510,
            450,
            60,
            size=15,
        )

    add_text(root, f"caption_{page_index}", f"图 4-{page_index}  {page_name} ER 图", 470, 910, 460, 42, size=20, bold=True)


def build_drawio():
    mxfile = ET.Element(
        "mxfile",
        {
            "host": "app.diagrams.net",
            "modified": "2026-05-08T00:00:00.000Z",
            "agent": "Codex",
            "version": "26.0.0",
            "type": "device",
        },
    )
    for index, (page_name, left, right, relations) in enumerate(PAIR_PAGES, start=1):
        build_page(mxfile, index, page_name, left, right, relations)
    return mxfile


def main():
    OUT_DIR.mkdir(exist_ok=True)
    mxfile = build_drawio()
    ET.indent(mxfile, space="  ", level=0)
    tree = ET.ElementTree(mxfile)
    tree.write(OUT_PATH, encoding="utf-8", xml_declaration=True)
    tree.write(OUT_COPY_PATH, encoding="utf-8", xml_declaration=True)
    print(OUT_PATH)
    print(OUT_COPY_PATH)


if __name__ == "__main__":
    main()
