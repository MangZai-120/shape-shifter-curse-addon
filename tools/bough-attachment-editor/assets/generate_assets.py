"""Build the offline editor assets with Python 3 and Pillow from local game resources."""

import argparse
import base64
import hashlib
import io
import json
import math
import re
from pathlib import Path
from zipfile import ZipFile

from PIL import Image


HERE = Path(__file__).resolve().parent
REPO = HERE.parents[2]
ADDON_ASSETS = "assets/ssc_addon/"
VANILLA_ASSETS = "assets/minecraft/"
DISPLAY_CONTEXTS = (
    "thirdperson_righthand", "thirdperson_lefthand", "firstperson_righthand",
    "firstperson_lefthand", "head", "gui", "ground", "fixed",
)


def png_url(data):
    return "data:image/png;base64," + base64.b64encode(data).decode("ascii")


def sha256(data):
    return hashlib.sha256(data).hexdigest()


def initial_axis(value):
    if isinstance(value, (int, float)):
        return value
    # Evaluate the Bough idle/leaf cosine at query.anim_time = 0 for the still preview.
    wave = re.fullmatch(r"(-?[\d.]+) \+ ([\d.]+) \* math\.cos\(query\.anim_time \* [\d.]+ \+ ([\d.]+)\)", value)
    if wave is None:
        raise ValueError(f"Unsupported Bough pose expression {value!r}")
    base, amplitude, phase = map(float, wave.groups())
    return base + amplitude * math.cos(math.radians(phase))


def first_pose(animation):
    pose = {}
    for bone, channels in animation["bones"].items():
        pose[bone] = {}
        for channel, value in channels.items():
            if isinstance(value, dict):
                first_time = min(value, key=float)
                assert float(first_time) == 0, (bone, channel, first_time)
                value = value[first_time]
                if isinstance(value, dict):
                    value = value["post"] if "post" in value else value["pre"]
            if isinstance(value, (int, float)):
                value = [value] * 3
            assert len(value) == 3
            pose[bone][channel] = [initial_axis(axis) for axis in value]
    return pose


def quad(vertices, uv, part=None):
    result = {"vertices": vertices, "uv": uv}
    if part:
        result["part"] = part
    return result


def rect_uv(u0, v0, u1, v1, width=1, height=1):
    return [[u1 / width, v0 / height], [u0 / width, v0 / height],
            [u0 / width, v1 / height], [u1 / width, v1 / height]]


def generated_sprite(png):
    """Vanilla 16-unit item silhouette, with the alpha outline extruded one pixel."""
    with Image.open(io.BytesIO(png)) as image:
        alpha = image.convert("RGBA").getchannel("A")
    w, h = alpha.size
    result = []
    front = [[8, 8, .5], [-8, 8, .5], [-8, -8, .5], [8, -8, .5]]
    result.append(quad(front, rect_uv(0, 0, 1, 1)))
    back = [[x, y, -z] for x, y, z in reversed(front)]
    result.append(quad(back, rect_uv(0, 0, 1, 1)[::-1]))
    for row in range(h):
        for col in range(w):
            if not alpha.getpixel((col, row)):
                continue
            x0, x1 = col * 16 / w - 8, (col + 1) * 16 / w - 8
            y0, y1 = 8 - row * 16 / h, 8 - (row + 1) * 16 / h
            uv = rect_uv(col + .25, row + .25, col + .75, row + .75, w, h)
            edges = [
                (-1, 0, (x0, y1), (x0, y0)), (1, 0, (x1, y0), (x1, y1)),
                (0, -1, (x0, y0), (x1, y0)), (0, 1, (x1, y1), (x0, y1)),
            ]
            for dx, dy, a, b in edges:
                nx, ny = col + dx, row + dy
                if 0 <= nx < w and 0 <= ny < h and alpha.getpixel((nx, ny)):
                    continue
                result.append(quad([[*a, .5], [*b, .5], [*b, -.5], [*a, -.5]], uv))
    return result


def java_box(origin, size, tex_origin, tex_size, *, dilation=0, mirrored=False,
             offset=(0, 0, 0), part=None):
    """ModelPart.Cuboid vertex order, UV layout and mirrored baking in 1.20.1."""
    x, y, z = origin
    w, h, d = size
    u, v = tex_origin
    x0, y0, z0 = x - dilation, y - dilation, z - dilation
    x1, y1, z1 = x + w + dilation, y + h + dilation, z + d + dilation
    if mirrored:
        x0, x1 = x1, x0
    corners = [(x0, y0, z0), (x1, y0, z0), (x1, y1, z0), (x0, y1, z0),
               (x0, y0, z1), (x1, y0, z1), (x1, y1, z1), (x0, y1, z1)]
    # BuiltinModelItemRenderer and the editor's armor basis both flip Java Y and Z.
    ox, oy, oz = offset
    corners = [[round(x + ox, 6), round(-y + oy, 6), round(-z + oz, 6)]
               for x, y, z in corners]
    ua, ub, uc = u + d, u + d + w, u + d + w + d
    va, vb = v + d, v + d + h
    faces = [
        ((5, 4, 0, 1), (ua, v, ub, va)), ((2, 3, 7, 6), (ub, va, ub + w, v)),
        ((0, 4, 7, 3), (u, va, ua, vb)), ((1, 0, 3, 2), (ua, va, ub, vb)),
        ((5, 1, 2, 6), (ub, va, uc, vb)), ((4, 5, 6, 7), (uc, va, uc + w, vb)),
    ]
    result = []
    for indices, region in faces:
        vertices = [corners[i] for i in indices]
        uv = rect_uv(*region, *tex_size)
        result.append(quad(vertices[::-1] if mirrored else vertices,
                           uv[::-1] if mirrored else uv, part))
    return result


def block_faces():
    # Texture coordinates on the four walls follow the vanilla cube_all template.
    corners = [[-8, -8, -8], [8, -8, -8], [8, 8, -8], [-8, 8, -8],
               [-8, -8, 8], [8, -8, 8], [8, 8, 8], [-8, 8, 8]]
    faces = [(5, 4, 0, 1), (2, 3, 7, 6), (7, 3, 0, 4),
             (3, 2, 1, 0), (2, 6, 5, 1), (6, 7, 4, 5)]
    return [quad([corners[i] for i in face], rect_uv(0, 0, 1, 1)) for face in faces]


class Vanilla:
    def __init__(self, jar):
        self.jar = jar
        self.models = {}

    def model(self, name):
        name = name.removeprefix("minecraft:")
        if name.startswith("builtin/"):
            return {}, {}
        if name not in self.models:
            raw = json.loads(self.jar.read(VANILLA_ASSETS + "models/" + name + ".json"))
            parent = raw.get("parent")
            textures, display = self.model(parent) if parent else ({}, {})
            self.models[name] = (textures | raw.get("textures", {}),
                                 display | raw.get("display", {}))
        return self.models[name]

    def png(self, name):
        return self.jar.read(VANILLA_ASSETS + "textures/" + name.removeprefix("minecraft:") + ".png")

    def display(self, name):
        display = self.model("item/" + name)[1]
        result = {}
        for key in DISPLAY_CONTEXTS:
            raw = display.get(key, display.get(key.replace("lefthand", "righthand"), {}))
            result[key] = {"rotation": [0, 0, 0], "translation": [0, 0, 0],
                           "scale": [1, 1, 1]} | raw
        return result

    def sprite(self, name):
        textures, _ = self.model("item/" + name)
        png = self.png(textures["layer0"])
        return {"texture": png_url(png), "quads": generated_sprite(png),
                "display": self.display(name)}

    def block(self, name):
        textures, _ = self.model("item/" + name)
        png = self.png(textures["all"])
        return {"texture": png_url(png), "quads": block_faces(), "display": self.display(name)}


def armor_mesh(slot):
    size = (64, 32)
    quads = []
    dilation = .5 if slot == "legs" else 1

    def add(part, origin, dims, uv, mirror=False):
        quads.extend(java_box(origin, dims, uv, size, dilation=dilation, mirrored=mirror, part=part))

    if slot == "head":
        add("head", (-4, -8, -4), (8, 8, 8), (0, 0))
        # BipedEntityModel's hat uses the same head pivot and its extra 0.5 dilation.
        quads.extend(java_box((-4, -8, -4), (8, 8, 8), (32, 0), size,
                              dilation=dilation + .5, part="head"))
    if slot in ("chest", "legs"):
        add("body", (-4, -12 if slot == "legs" else 0, -2), (8, 12, 4), (16, 16))
    if slot == "chest":
        add("right_arm", (-8, 0, -2), (4, 12, 4), (40, 16))
        add("left_arm", (4, 0, -2), (4, 12, 4), (40, 16), True)
    if slot in ("legs", "feet"):
        # ArmorEntityModel narrows the two legs relative to the base BipedEntityModel.
        dilation -= .1
        add("right_leg", (-3.9, 0, -2), (4, 12, 4), (0, 16))
        add("left_leg", (-.1, 0, -2), (4, 12, 4), (0, 16), True)
    return quads


def make_items(mc):
    items = {}

    def put(name, label, category, mesh, **extra):
        items["minecraft:" + name] = {"label": label, "category": category} | mesh | extra

    for material, prefix in [("iron", "铁"), ("diamond", "钻石")]:
        for kind, noun in [("sword", "剑"), ("axe", "斧")]:
            name = material + "_" + kind
            put(name, prefix + noun, kind, mc.sprite(name))
        for kind, noun, slot in [("helmet", "头盔", "head"), ("chestplate", "胸甲", "chest"),
                                 ("leggings", "护腿", "legs"), ("boots", "靴子", "feet")]:
            name = material + "_" + kind
            layer = 2 if slot == "legs" else 1
            png = mc.png(f"models/armor/{material}_layer_{layer}")
            put(name, prefix + noun, "armor", {"texture": png_url(png), "quads": armor_mesh(slot),
                "display": mc.display(name)}, held=mc.sprite(name), slot=slot,
                originHeight=24 if slot in ("head", "chest") else 12)
    for name, label, category in [("bow", "弓", "bow"), ("crossbow", "弩", "crossbow"),
                                  ("stick", "木棍", "item"), ("iron_pickaxe", "铁镐", "tool"),
                                  ("iron_shovel", "铁锹", "tool"), ("apple", "苹果", "item"),
                                  ("flint_and_steel", "打火石", "item")]:
        put(name, label, category, mc.sprite(name))
    for name, label in [("oak_planks", "橡木木板"), ("stone", "石头")]:
        put(name, label, "block", mc.block(name))

    wings = []
    for left in (True, False):
        wings.extend(java_box((-10 if left else 0, 0, 0), (10, 20, 2), (22, 0), (64, 32),
                              dilation=1, mirrored=not left, part="left" if left else "right"))
    put("elytra", "鞘翅", "item", {"texture": png_url(mc.png("entity/elytra")),
        "quads": wings, "display": mc.display("elytra")}, slot="chest", originHeight=24, held=mc.sprite("elytra"))

    faces = block_faces()
    atlas = Image.new("RGBA", (48, 16))
    for strip, name in enumerate(["pumpkin_top", "pumpkin_side", "carved_pumpkin"]):
        atlas.paste(Image.open(io.BytesIO(mc.png("block/" + name))).convert("RGBA"), (strip * 16, 0))
    for face, strip in zip(faces, [0, 0, 1, 2, 1, 1]):
        face["uv"] = [[(u + strip) / 3, v] for u, v in face["uv"]]
    png = io.BytesIO()
    atlas.save(png, "PNG")
    held = {"texture": png_url(png.getvalue()), "quads": faces, "display": mc.display("carved_pumpkin")}
    # Vanilla HeadFeatureRenderer's head translation then facing and scale, expressed in the editor's Y-up basis.
    worn = [dict(f, vertices=[[-x * .625, y * .625 + 4, -z * .625] for x, y, z in f["vertices"]]) for f in faces]
    put("carved_pumpkin", "雕刻南瓜", "block", dict(held, quads=worn), slot="head", originHeight=24, held=held)

    offset = (-8, -8, -8)
    shield = java_box((-6, -11, -2), (12, 22, 1), (0, 0), (64, 64), offset=offset)
    shield += java_box((-1, -3, -1), (2, 6, 6), (26, 0), (64, 64), offset=offset)
    put("shield", "盾牌", "shield", {"texture": png_url(mc.png("entity/shield_base_nopattern")),
        "quads": shield, "display": mc.display("shield")})
    trident = []
    for origin, dims, uv, mirror in [
        ((-.5, 2, -.5), (1, 25, 1), (0, 6), False),
        ((-1.5, 0, -.5), (3, 2, 1), (4, 0), False),
        ((-2.5, -3, -.5), (1, 4, 1), (4, 3), False),
        ((-.5, -4, -.5), (1, 4, 1), (0, 0), False),
        ((1.5, -3, -.5), (1, 4, 1), (4, 3), True),
    ]:
        trident.extend(java_box(origin, dims, uv, (32, 32), mirrored=mirror, offset=offset))
    put("trident", "三叉戟", "trident", {"texture": png_url(mc.png("entity/trident")),
        "quads": trident, "display": mc.display("trident_in_hand")}, flat=mc.sprite("trident"))
    return items


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--addon", type=Path, help="SSCA JAR; defaults to the repo resources")
    parser.add_argument("--minecraft", type=Path, default=Path.home() /
                        ".gradle/caches/fabric-loom/1.20.1/minecraft-client.jar")
    parser.add_argument("--html", type=Path, help="Also write a portable single-file offline editor here")
    parser.add_argument("--elytra", action="store_true", help="Open the portable editor on the elytra")
    args = parser.parse_args()
    names = ["geo/form_bough.geo.json", "textures/form_bough/form_bough.png",
             "animations/form_bough.animation.json", "bough_attachments.json"]
    if args.addon:
        with ZipFile(args.addon) as jar:
            geo, skin, anim, defaults = [jar.read(ADDON_ASSETS + name) for name in names]
    else:
        geo, skin, anim, defaults = [(REPO / "src/main/resources" / ADDON_ASSETS / name).read_bytes()
                                    for name in names]
    animations = json.loads(anim)["animations"]
    with ZipFile(args.minecraft) as jar:
        assert json.loads(jar.read("version.json"))["id"] == "1.20.1", args.minecraft
        items = make_items(Vanilla(jar))
    payload = {"geometry": json.loads(geo)["minecraft:geometry"][0], "texture": png_url(skin),
               "poses": {"upright": first_pose(animations["idle"]),
                         "sneak": first_pose(animations["sneak"]),
                         "feral": first_pose(animations["idle_ctrl"]),
                         "sitting": first_pose(animations["sit_ctrl"]),
                         "glide": first_pose(animations["elytra_glide"])}, "items": items, "defaults": json.loads(defaults),
               "source": {"minecraft": "1.20.1", "geoSha256": sha256(geo),
                          "textureSha256": sha256(skin)}}
    js = json.dumps(payload, ensure_ascii=False, allow_nan=False, separators=(",", ":"))
    (HERE / "bough-assets.js").write_bytes(("window.BOUGH_ASSETS=" + js + ";\n").encode("utf-8"))
    if args.html:
        app = HERE.parent
        html = (app / "index.html").read_text("utf-8")
        if args.elytra:
            html = html.replace("<body>", '<body data-item="elytra">', 1)
        css = (app / "editor.css").read_text("utf-8")
        html = html.replace('<link rel="stylesheet" href="editor.css">', f"<style>{css}</style>")
        for name in ["assets/bough-assets.js", "pack.js", "viewer.js", "editor.js"]:
            script = (app / name).read_text("utf-8").replace("</script", r"<\/script")
            html = html.replace(f'<script src="{name}"></script>', f"<script>{script}</script>")
        args.html.write_text(html, "utf-8")


if __name__ == "__main__":
    main()
