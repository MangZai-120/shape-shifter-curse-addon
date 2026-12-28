"""Build a small bilingual search index and link guides to their own game footage."""

from html import escape
from html.parser import HTMLParser
import json
import re
from pathlib import Path
from posixpath import relpath


KEY_LABELS = {
    "primary": ("主技能键", "the primary skill key"),
    "secondary": ("副技能键", "the secondary skill key"),
    "tertiary": ("主动能力 3", "the third skill key"),
    "use": ("使用键", "Use"),
    "sneak": ("潜行键", "Sneak"),
    "sprint": ("疾跑键", "Sprint"),
    "jump": ("跳跃键", "Jump"),
    "attack": ("攻击键", "Attack"),
    "cast": ("施法键", "the cast key"),
    "switch": ("切换法术键", "the spell switch key"),
}


class Article(HTMLParser):
    def __init__(self):
        super().__init__()
        self.blocks = []
        self.books = []

    def handle_starttag(self, tag, attrs):
        if tag == "section":
            data = dict(attrs)
            if data.get("data-id") and data.get("data-pages"):
                self.books.append((data["data-id"], data["data-title"], json.loads(data["data-pages"])))

    def handle_data(self, data):
        self.blocks.append(data)

    def text(self):
        return " ".join(" ".join(self.blocks).split())


def on_config(config, **kwargs):
    config.extra["search_pages"] = []
    config.extra["search_targets"] = []
    anchors = Path(__file__).with_name("anchors.json")
    config.extra["legacy_anchors"] = json.loads(anchors.read_text(encoding="utf-8"))
    config.extra["demos"] = {}
    for source in sorted(Path(config.docs_dir, "tutorials").glob("*/data.js")):
        data = json.loads(source.read_text(encoding="utf-8").split("=", 1)[1].strip().rstrip(";"))
        for lang in ("zh_cn", "en_us"):
            en = lang == "en_us"
            url = f"tutorials/{source.parent.name}/index.html" + ("?lang=en_us" if en else "")
            for lesson in data["lessons"]:
                if not lesson.get("media"):
                    continue
                fields = lesson["text"][lang]
                # Search has no access to the current player's key bindings.
                summary = re.sub(
                    r"\{([a-z]+)\}",
                    lambda match: KEY_LABELS[match[1]][int(en)],
                    fields["effect"],
                )
                config.extra["search_targets"].append([
                    url + "#" + lesson["id"], fields["title"], summary, int(en),
                    data["title"][lang], lesson["id"], None,
                ])
        featured = next((row for row in data["lessons"] if row.get("media", "").startswith("4k/")), None)
        if featured:
            config.extra["demos"][data["article"]] = (source.parent.name, featured)


def on_page_content(html, page, config, **kwargs):
    aliases = config.extra["legacy_anchors"].get(page.file.src_uri)
    if aliases:
        page.meta["old_anchors"] = json.dumps(aliases, ensure_ascii=False, separators=(",", ":"))
    reader = Article()
    reader.feed(html)
    en = page.url.startswith("en/")
    # Index prose once and retain the actual page offset within each volume.
    config.extra["search_pages"].append([page.url, page.title, "" if reader.books else reader.text()])
    for book_id, title, pages in reader.books:
        normalized = []
        offsets = []
        length = 0
        for part in pages:
            offsets.append(length)
            text = (" " if en else "").join(line.strip() for line in part.splitlines())
            normalized.append(text)
            length += len(text) + int(en)
        config.extra["search_targets"].append([
            page.url + "#book-" + book_id, title, (" " if en else "").join(normalized),
            int(en), page.title, book_id, offsets,
        ])
    article = page.url.removeprefix("en/").rstrip("/")
    demo = config.extra["demos"].get(article)
    if not demo or "</h1>" not in html:
        return html
    slug, row = demo
    title = escape(row["text"]["en_us" if en else "zh_cn"]["title"])
    root = relpath(f"tutorials/{slug}", page.url)
    target = f'{root}/index.html{"?lang=en_us" if en else ""}#{row["id"]}'
    poster = f'{root}/media/{row["media"]}.jpg'
    caption = "Watch" if en else "看演示"
    tile = (
        f'<a class="demo-link inset" href="{target}">'
        f'<img alt="" loading="lazy" src="{poster}" width="640" height="360">'
        f'<span><span aria-hidden="true">▶</span> {caption} · {title}</span></a>'
    )
    return html.replace("</h1>", "</h1>" + tile, 1)


def on_post_build(config, **kwargs):
    entries = config.extra["search_pages"]
    target = Path(config.site_dir, "assets/wiki/find.js")

    def compact(value):
        return json.dumps(value, ensure_ascii=False, separators=(",", ":"))

    target.write_text(
        "window.sscaIndex=" + compact(entries) + ";\n" +
        "window.sscaTargets=" + compact(config.extra["search_targets"]) + ";\n",
        encoding="utf-8",
    )
