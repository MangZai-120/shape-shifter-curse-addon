"""Keep both mobile renditions on Read the Docs and stream HD from the same Git revision.

Local MkDocs builds and the in-game folder always retain all five renditions.
"""

import os
import re
from html import escape
from pathlib import Path

HD = re.compile(r"tutorials/[^/]+/media/(?:1080p|2k|4k)/[^/]+\.mp4")


def on_files(files, *, config, **kwargs):
    if os.environ.get("READTHEDOCS", "").lower() != "true":
        return

    revision = os.environ.get("READTHEDOCS_GIT_COMMIT_HASH", "")
    if not re.fullmatch(r"[0-9a-f]{40}", revision):
        raise ValueError("Hosted tutorials require the checked-out Git revision")
    repo = config.repo_url.removeprefix("https://github.com/").rstrip("/")
    config.extra["hosted_media"] = f"https://raw.githubusercontent.com/{repo}/{revision}/docs/tutorials/"
    for file in list(files):
        if HD.fullmatch(file.src_uri):
            files.remove(file)


def on_post_build(config, **kwargs):
    base = config.extra.get("hosted_media")
    if not base:
        return

    revision = os.environ["READTHEDOCS_GIT_COMMIT_HASH"][:12]
    for page in Path(config.site_dir, "tutorials").glob("*/index.html"):
        url = escape(base + page.parent.name + "/", quote=True)
        content = page.read_text(encoding="utf-8")
        head = f'<meta name="ssca-hd" content="{url}">'
        content = content.replace("</head>", "  " + head + "\n</head>", 1)
        for source in ("data.js", "../common/video.js", "../common/video.css"):
            content = content.replace(f'"{source}"', f'"{source}?v={revision}"')
        page.write_text(content, encoding="utf-8")
