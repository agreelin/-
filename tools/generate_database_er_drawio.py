from html import escape
from pathlib import Path
from xml.etree import ElementTree as ET

from generate_database_er_diagram import POSITIONS, RELATIONS, TABLES, table_size


ROOT = Path(__file__).resolve().parents[1]
OUT_DIR = ROOT / "PicCode"
OUT_PATH = OUT_DIR / "学迹数据库全表ER图.drawio"


def label_for_table(name, table):
    lines = [
        f"<div style='font-size:15px;font-weight:bold;text-align:center'>{escape(name)}（{escape(table['cn'])}）</div>",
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
    cell = ET.SubElement(xml_parent, "mxCell", cell_attrs)
    return cell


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
    diagram = ET.SubElement(mxfile, "diagram", {"id": "xueji-er", "name": "学迹数据库全表ER图"})
    model = ET.SubElement(
        diagram,
        "mxGraphModel",
        {
            "dx": "2200",
            "dy": "1600",
            "grid": "1",
            "gridSize": "10",
            "guides": "1",
            "tooltips": "1",
            "connect": "1",
            "arrows": "1",
            "fold": "1",
            "page": "1",
            "pageScale": "1",
            "pageWidth": "3000",
            "pageHeight": "2400",
            "math": "0",
            "shadow": "0",
        },
    )
    root = ET.SubElement(model, "root")
    make_cell(root, "0")
    make_cell(root, "1", parent="0")

    add_text(root, "title", "学迹个人笔记知识库网站数据库全表 ER 图", 940, 25, 900, 60, size=30, bold=True)
    add_text(
        root,
        "legend",
        "图例<br/>PK：主键字段<br/>FK：由字段名和业务代码承载的表间关联<br/>1 / N：一端与多端关系<br/>说明：SQL 未声明 FOREIGN KEY，本图按实际表字段与代码使用关系绘制",
        80,
        80,
        560,
        210,
        size=15,
    )

    id_by_name = {}
    for index, (name, table) in enumerate(TABLES.items(), start=1):
        cell_id = f"table_{index}_{name}"
        id_by_name[name] = cell_id
        x, y = POSITIONS[name]
        w, h = table_size(table)
        style = (
            "rounded=1;whiteSpace=wrap;html=1;arcSize=4;shadow=1;"
            "fillColor=#ffffff;strokeColor=#333333;strokeWidth=2;spacing=12;"
        )
        cell = make_cell(root, cell_id, value=label_for_table(name, table), style=style, vertex="1", parent="1")
        add_geometry(cell, x, y, w, h)

    for index, (src, dst, src_card, dst_card, label) in enumerate(RELATIONS, start=1):
        value = f"{src_card} : {dst_card}"
        if label:
            value += f"  {label}"
        style = (
            "edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;"
            "html=1;endArrow=none;startArrow=none;strokeColor=#555555;fontSize=12;"
        )
        edge = make_cell(
            root,
            f"edge_{index}",
            value=value,
            style=style,
            edge="1",
            parent="1",
            source=id_by_name[src],
            target=id_by_name[dst],
        )
        add_geometry(edge, relative=1)

    add_text(root, "caption", "图 4  学迹数据库全表 ER 图", 1165, 2280, 430, 44, size=22, bold=True)
    return mxfile


def main():
    OUT_DIR.mkdir(exist_ok=True)
    mxfile = build_drawio()
    ET.indent(mxfile, space="  ", level=0)
    tree = ET.ElementTree(mxfile)
    tree.write(OUT_PATH, encoding="utf-8", xml_declaration=True)
    print(OUT_PATH)


if __name__ == "__main__":
    main()
