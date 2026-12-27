"""Rebuild the bilingual Wiki reading room from the adjacent SSCA main checkout.

From the Wiki root run python tools/books.py with JDK 17 installed. The script
uses the server's actual paginator. To refresh local Minecraft sprites, sound
and font data, also pass --assets with an existing Minecraft assets directory,
--client with the 1.20.1 client JAR and install Pillow.
"""
import argparse
import html
import json
import os
import re
import shutil
import subprocess
import tempfile
from pathlib import Path
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[1]
DOCS = ROOT / "docs"
ASSETS = DOCS / "assets/books"
SOURCES = ROOT / "tools/books"
BINDING = """package net.jackcooper.shapeShifterCurseAddon.loot;
import java.nio.file.*;
public class BookExport {
    public static void main(String[] files) throws Exception {
        for (String file : files) {
            String text = Files.readString(Path.of(file));
            Files.writeString(Path.of(file + ".pages"), String.join("\\f", StoryBookLayout.paginate(text)));
        }
    }
}
"""


def layout(mod, books):
    """Run the same dependency-free Java layout that produces written-book NBT."""
    java = Path(os.environ.get("JAVA_HOME", ""))
    if not (java / "bin").exists():
        java = Path(shutil.which("javac") or "javac").resolve().parents[1]
    source = mod / "src/main/java/net/jackcooper/shapeShifterCurseAddon/loot/StoryBookLayout.java"
    with tempfile.TemporaryDirectory(prefix="ssca-books-") as name:
        temp = Path(name)
        (temp / "BookExport.java").write_text(BINDING, encoding="utf-8")
        subprocess.run([str(java / "bin/javac"), "-encoding", "UTF-8", "-d", ".", str(source),
                        "BookExport.java"], check=True, cwd=temp)
        for i, book in enumerate(books):
            (temp / str(i)).write_text(book["content"], encoding="utf-8", newline="\n")
        subprocess.run([str(java / "bin/java"), "net.jackcooper.shapeShifterCurseAddon.loot.BookExport",
                        *map(str, range(len(books)))], check=True, cwd=temp)
        for i, book in enumerate(books):
            pages = (temp / f"{i}.pages").read_text(encoding="utf-8").split("\f")
            if re.sub(r"\s", "", "".join(pages)) != re.sub(r"\s", "", book["content"]):
                raise ValueError(f"Text loss in {book['title']}")
            if any(not page.strip() or len(page.split("\n")) > 14 for page in pages):
                raise ValueError(f"Invalid page in {book['title']}")
            book["pages"] = pages


def load_books(mod, lang):
    path = mod / f"src/main/resources/data/ssc_addon/story_books/books_{lang}.json"
    books = json.loads(path.read_text(encoding="utf-8-sig"))["books"]
    if [b["id"] for b in books] != [str(i) for i in range(1, 39)]:
        raise ValueError(f"Inspect new or missing book IDs in {path}")
    # This story has no loot-table entry. Keep it separate from the game IDs.
    special = {
        "id": "moonlight",
        "title": "月光的诅咒" if lang == "cn" else "Moonlight Curse",
        "content": (SOURCES / f"moonlight_curse_{lang}.txt").read_text(encoding="utf-8").strip(),
        "author": "MangZai-120",
    }
    return [special, *books]


# Public slugs stay stable, including older transliterations used by incoming links.
TITLES = [
    ("moonlight_curse", "月光的诅咒", "Moonlight Curse", ["moonlight"]),
    ("story_collection", "月痕：灵界之主", "Moon Scar: Lord of the Spirit Realm", range(1, 10)),
    ("moon_ring_poems", "月髓环诗篇", "Moon Essence Cross Poems", [10, 11, 12]),
    ("familiar_research", "使魔研究记录", "Familiar Research Notes", [13, 38]),
    ("jungle_ghost", "丛林的幽灵", "Ghost of the Jungle", [14]),
    ("millennium_war", "千年纪·人魔大战", "Chronicles of the Millennium: The Human-Demon War", [15]),
    ("vanishing_camel_bells", "消失的驼铃", "The Vanishing Camel Bells", [16]),
    ("mancianima_research", "契灵研究记录·稳定化仪式", "Mancianima Research: Stabilization Ritual", [17]),
    ("soreth_east_road", "索雷斯东路", "Solaist East Road", range(18, 27)),
    ("azure_harbor", "蔚蓝港编年史之荧光幼灵", "Chronicle of Azure Harbor · Fluorescent Axolotl", range(27, 34)),
    ("spinning_the_moon", "纺月", "Spinning the Moon", [34]),
    ("spring_of_immortality", "不死泉", "The Spring of Immortality", range(35, 38)),
]


def output(file, content):
    file.write_text(content.rstrip() + "\n", encoding="utf-8", newline="\n")


def compact(data):
    return json.dumps(data, ensure_ascii=False, separators=(",", ":"))


def extract_assets(assets, client, glyphs):
    """Subset local 1.20.1 resources. Only glyphs used on the book page are emitted."""
    from io import BytesIO
    from PIL import Image

    index = json.loads((assets / "indexes/5.json").read_bytes())["objects"]

    def asset(key):
        digest = index[key]["hash"]
        return assets / "objects" / digest[:2] / digest

    with ZipFile(client) as jar:
        for name in ("gui/book", "item/written_book"):
            data = jar.read(f"assets/minecraft/textures/{name}.png")
            (ASSETS / Path(name).with_suffix(".png").name).write_bytes(data)
        bitmap = json.loads(jar.read("assets/minecraft/font/include/default.json"))["providers"]
        # Each glyph contains its Minecraft advance, source pixels per GUI pixel,
        # baseline adjustment and monochrome bit rows, with the left column at bit 0.
        table = {" ": [4, 1, 0, []]}
        for provider in bitmap:
            rel = provider["file"].split(":")[1]
            image = Image.open(BytesIO(jar.read("assets/minecraft/textures/" + rel))).convert("RGBA")
            rows = provider["chars"]
            w, h = image.width // len(rows[0]), image.height // len(rows)
            factor = h // provider.get("height", 8)
            for iy, line in enumerate(rows):
                for ix, c in enumerate(line):
                    if c not in glyphs or c in table:
                        continue
                    bits = [sum(1 << x for x in range(w) if image.getpixel((ix*w+x, iy*h+y))[3])
                            for y in range(h)]
                    advance = int(max(bits).bit_length() / factor + 0.5) + 1
                    table[c] = [advance, factor, 7-provider["ascent"], bits]

    rules = json.loads(asset("minecraft/font/include/unifont.json").read_bytes())["providers"][0]
    with ZipFile(asset("minecraft/font/unifont.zip")) as archive:
        raw = archive.read(next(n for n in archive.namelist() if n.endswith(".hex")))
        for entry in raw.splitlines():
            cp, encoded = entry.split(b":")
            c = chr(int(cp, 16))
            if c not in glyphs or c in table:
                continue
            stride = len(encoded) // 16
            rows = [int(encoded[i:i+stride], 16) for i in range(0, len(encoded), stride)]
            mask = 0
            for row in rows:
                mask |= row
            left = 4*stride - mask.bit_length() if mask else 0
            right = 4*stride - (mask & -mask).bit_length() if mask else 4*stride
            for override in rules["size_overrides"]:
                if override["from"] <= c <= override["to"]:
                    left, right = override["left"], override["right"]
                    break
            bits = [int(f"{row:0{4*stride}b}"[left:right+1][::-1], 2) for row in rows]
            table[c] = [(right-left+1)//2+1, 2, 0, bits]

    missing = glyphs.difference(table)
    if missing:
        raise ValueError(f"Missing book glyphs {missing}")
    output(ASSETS / "glyphs.js", "window.sscaBookFont = " + compact(table) + ";")
    sounds = json.loads(asset("minecraft/sounds.json").read_bytes())["item.book.page_turn"]
    for number, sound in enumerate(sounds["sounds"], 1):
        shutil.copyfile(asset(f"minecraft/sounds/{sound['name']}.ogg"), ASSETS / f"flip{number}.ogg")
    shutil.copyfile(DOCS / "assets/wiki/Unifont-OFL.txt", ASSETS / "Unifont-OFL.txt")


def reader(file, lang, slug, title, chapters):
    zh = lang == "cn"
    action = "连续阅读" if zh else "Read as continuous text"
    lines = [
        f"# {title}", "",
        f'<div class="ssca-reader" data-lang="{lang}" data-book="{slug}">',
        '<div class="ssca-reader-ui" hidden></div>',
        '<details class="ssca-transcript" open>',
        f'<summary>{action}</summary>',
    ]
    for book in chapters:
        identifier = book["id"]
        name = html.escape(book["title"])
        author = html.escape(book["author"])
        pages = html.escape(compact(book["pages"]))
        # Keep the verbatim text available to search, assistive software and
        # readers without JS. Escaping avoids Markdown eating research tags.
        body = html.escape(book["content"], quote=False).replace("\n", "&#10;")
        lines += [
            f'<section id="book-{identifier}" data-id="{identifier}" data-title="{name}" '
            f'data-author="{author}" data-pages="{pages}">',
            f'<h2>{name}</h2>',
            f'<div class="ssca-original">{body}</div>',
            '</section>',
        ]
    lines += ['</details>', '</div>', ""]
    if zh:
        lines += ["[返回书架](index.md) · [背景设定](background.md) · [故事内容许可](license.md) · © 2026 MangZai-120"]
    else:
        lines += ["[Bookshelf](index.md) · [Background](background.md) · [Story license](license.md) · © 2026 MangZai-120"]
    output(file, "\n".join(lines))


def publish(lang, books):
    zh = lang == "cn"
    target = (DOCS if zh else DOCS / "en") / "lore"
    collection = {book["id"]: book for book in books}
    heading = "故事书架" if zh else "Story Bookshelf"
    intro = "特别资料" if zh else "Special reading"
    catalog = "游戏内成书 · 38 册" if zh else "In-game books · 38 volumes"
    shelf = [f"# {heading}", "", f'<div class="ssca-bookshelf" data-lang="{lang}">',
             f'<h2>{intro}</h2>', '<div class="ssca-books">']
    for index, (slug, cn_title, en_title, numbers) in enumerate(TITLES):
        title = cn_title if zh else en_title
        chapters = [collection.pop(str(n)) for n in numbers]
        reader(target / (slug + ".md"), lang, slug, title, chapters)
        if index == 1:
            shelf += ['</div>', f'<h2>{catalog}</h2>', '<div class="ssca-books">']
        if index:
            ids = list(map(int, numbers))
            label = str(ids[0])
            if len(ids) > 1:
                label += ("–" if ids[-1] == ids[0] + len(ids)-1 else " / ") + str(ids[-1])
            label = "ID " + label
        else:
            label = "世界观散文" if zh else "World lore"
        count = sum(len(chapter["pages"]) for chapter in chapters)
        pages = f"{count} 页" if zh else f"{count} pages"
        shelf += [
            f'<a class="ssca-volume" href="./{slug}/" data-book="{slug}">',
            f'<strong>{html.escape(title)}</strong>',
            f'<span>{label} · {pages}</span>',
            '<small hidden></small>',
            '</a>',
        ]
    if collection:
        raise ValueError(f"Unlisted titles {list(collection)}")
    shelf += ['</div>', '</div>', ""]
    if zh:
        shelf += ["[背景设定](background.md) · [故事内容许可](license.md) · © 2026 MangZai-120"]
    else:
        shelf += ["[Background](background.md) · [Story license](license.md) · © 2026 MangZai-120"]
    output(target / "index.md", "\n".join(shelf))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--mod", type=Path, default=ROOT.parent / "幻形者诅咒附属")
    parser.add_argument("--assets", type=Path)
    parser.add_argument("--client", type=Path)
    args = parser.parse_args()
    mod = args.mod.resolve()
    versions = {lang: load_books(mod, lang) for lang in ["cn", "en"]}
    books = versions["cn"] + versions["en"]
    layout(mod, books)
    ASSETS.mkdir(parents=True, exist_ok=True)
    if args.assets and args.client:
        glyphs = set("第0123456789页/共Page of") | {c for b in books for c in b["content"] if c != "\n"}
        extract_assets(args.assets, args.client, glyphs)
    font = json.loads((ASSETS / "glyphs.js").read_text(encoding="utf-8").split(" = ", 1)[1].strip().rstrip(";"))
    for book in books:
        for num, page in enumerate(book["pages"], 1):
            for row in page.splitlines():
                if sum(font[c][0] for c in row) > 114:
                    raise ValueError(f"Line overflow in {book['title']}, page {num}")
    for lang, texts in versions.items():
        publish(lang, texts)
        print(lang, len(texts)-1, "in-game books,", sum(len(b["pages"]) for b in texts[1:]),
              "pages +", len(texts[0]["pages"]), "special pages")


if __name__ == "__main__":
    main()
