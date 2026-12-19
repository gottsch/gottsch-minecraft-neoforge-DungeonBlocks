"""
Scaffolds Blockbench projects (blockbench/*.bbmodel) for new props, from boxes described in code.

THE .bbmodel FILES ARE THE SOURCE, NOT THIS SCRIPT. Once a project exists it belongs to Blockbench:
the user edits it there, and tools/bbmodel_to_block_models.py builds the game models from it. So
this script never overwrites a project that is already on disk - it only writes the ones that are
missing. Regenerating one discards every edit made to it in Blockbench, and needs --force:

    python tools/gen_bbmodels.py                       # write any projects that are missing
    python tools/gen_bbmodels.py --force bone_pile     # regenerate one, losing its Blockbench edits
    python tools/gen_bbmodels.py --list                # what this script can build

Run from the repo root. The older projects (sarcophagus, iron maiden, gibbet, racks) came from an
earlier script that was not kept; they are edited in Blockbench only.

TO ADD A PROP: write a function returning a Project, add it to PROJECTS, run this script, then add
its outputs to JOBS in tools/bbmodel_to_block_models.py and run that.

CONVENTIONS
-----------
- Positions are block pixels (0-16), the java_block format's own units; it allows -16..32.
- A texture's KEY is its name in Blockbench, and so the model's texture key ("#stone"). The
  project embeds each texture (base64) so it displays in Blockbench; the value each key gets in
  game is set in bbmodel_to_block_models.py's JOBS, or per block in datagen.
- A face with no explicit UV takes the one vanilla derives for a JSON element (see the
  model-uv-default-mapping note), so textures line up across neighbouring boxes the way they do
  on a plain block. UVs are written in each texture's own pixel size (uv_width/uv_height, which
  needs Blockbench 4.9+), so the 64x32 skeleton mob texture takes UVs in its own 64x32 space.
- Element GROUPS are what the converter switches on and off per output (the bone pile's fill
  stages, the chandelier's lit candles), so name them for that. Groups are flat: one level.
- An element may rotate on ONE axis, by -45, -22.5, 22.5 or 45 degrees: the JSON format's limit.
  build() refuses anything else rather than write a project the game model cannot follow.
- UUIDs are derived from the project and element names, so regenerating a project gives the same
  file byte for byte, and a diff shows only what changed.
"""
import base64
import io
import json
import math
import os
import sys
import uuid
import zipfile

from PIL import Image

OUT = "blockbench/"
MOD_TEXTURES = "src/main/resources/assets/dungeonblocks/textures/"
CLIENT_JAR = os.path.expanduser("~/.gradle/caches/forge_gradle/minecraft_repo/versions/1.20.1/client-extra.jar")

DIRS = ("north", "east", "south", "west", "up", "down")
LEGAL_ANGLES = (-45, -22.5, 22.5, 45)

_jar = None


def _png(ref):
    """The PNG bytes of a texture reference such as minecraft:block/chain."""
    global _jar
    ns, path = ref.split(":")
    if ns == "minecraft":
        _jar = _jar or zipfile.ZipFile(CLIENT_JAR)
        return _jar.read(f"assets/minecraft/textures/{path}.png")
    with open(MOD_TEXTURES + path + ".png", "rb") as fh:
        return fh.read()


def default_uv(face, frm, to):
    """Vanilla's UV for a JSON element face with no explicit uv, in 0-16 space."""
    fx, fy, fz = frm
    tx, ty, tz = to
    return {"down": [fx, 16 - tz, tx, 16 - fz], "up": [fx, fz, tx, tz],
            "north": [16 - tx, 16 - ty, 16 - fx, 16 - fy], "south": [fx, 16 - ty, tx, 16 - fy],
            "west": [fz, 16 - ty, tz, 16 - fy], "east": [16 - tz, 16 - ty, 16 - fz, 16 - fy]}[face]


def on_sprite(a, b):
    """One axis of a default UV, moved whole sprites back onto the sprite (0-16) when a part lies
    outside the block, as the overhanging chandeliers' do; a span longer than the sprite is
    squeezed onto it. A UV already on the sprite is left as it is."""
    lo, hi = min(a, b), max(a, b)
    if lo >= 0 and hi <= 16:
        return a, b
    if hi - lo > 16:
        return (0, 16) if a < b else (16, 0)
    shift = math.floor(lo / 16) * 16
    if hi - shift > 16:
        shift = hi - 16
    return a - shift, b - shift


class Project:
    """One Blockbench project: textures in order (the first is the particle) and groups of boxes."""

    def __init__(self, name, textures):
        self.name = name
        self.textures = dict(textures)      # key -> reference, e.g. {"stone": "minecraft:block/stone"}
        self.groups = {}                    # group name -> [element dicts]
        self._size = {}

    def size(self, key):
        """A texture's pixel size, which is also its UV size in the project."""
        if key not in self._size:
            self._size[key] = Image.open(io.BytesIO(_png(self.textures[key]))).size
        return self._size[key]

    def box(self, group, name, frm, to, tex, uv=None, skip=(), rot=None, origin=None, face_rot=None):
        """A box. `tex` is a texture key for every face, or a {face: key} dict (faces it leaves out
        are not drawn). `uv` gives explicit UVs {face: [u0, v0, u1, v1]} in that texture's own pixel
        space; any face not in it takes vanilla's default. `skip` drops faces (buried ones). `rot` is
        (axis, degrees) about `origin` (default: the box's centre). `face_rot` turns a face's texture
        {face: 90|180|270}."""
        faces = {}
        keys = tex if isinstance(tex, dict) else {d: tex for d in DIRS}
        uv = uv or {}
        for d in DIRS:
            if d in skip or d not in keys:
                continue
            key = keys[d]
            if d in uv:
                u = list(uv[d])
            else:
                w, h = self.size(key)
                u0, v0, u1, v1 = default_uv(d, frm, to)
                u0, u1 = on_sprite(u0, u1)
                v0, v1 = on_sprite(v0, v1)
                u = [u0 * w / 16, v0 * h / 16, u1 * w / 16, v1 * h / 16]
            face = {"uv": [round(c, 4) for c in u], "texture": key}
            if face_rot and d in face_rot:
                face["rotation"] = face_rot[d]
            faces[d] = face
        rotation = [0, 0, 0]
        if rot:
            axis, angle = rot
            if angle not in LEGAL_ANGLES:
                raise SystemExit(f"{self.name}/{name}: rotation {angle} is not a JSON-legal angle")
            rotation["xyz".index(axis)] = angle
        centre = [(frm[i] + to[i]) / 2 for i in range(3)]
        self.groups.setdefault(group, []).append({
            "name": name, "from": list(frm), "to": list(to), "rotation": rotation,
            "origin": list(origin) if origin else centre, "faces": faces})

    def build(self):
        keys = list(self.textures)
        index = {k: i for i, k in enumerate(keys)}
        textures = []
        for i, key in enumerate(keys):
            ref = self.textures[key]
            ns, path = ref.split(":")
            w, h = self.size(key)
            textures.append({
                "path": "", "name": key, "folder": path.rsplit("/", 1)[0], "namespace": ns, "id": str(i),
                "width": w, "height": h, "uv_width": w, "uv_height": h, "particle": i == 0,
                "render_mode": "default", "render_sides": "auto", "visible": True, "internal": True,
                "saved": False, "uuid": self._uuid("texture", key),
                "source": "data:image/png;base64," + base64.b64encode(_png(ref)).decode()})
        elements, outliner = [], []
        for group, boxes in self.groups.items():
            children = []
            for n, b in enumerate(boxes):
                uid = self._uuid("element", group, n, b["name"])
                faces = {d: {**f, "texture": index[f["texture"]]} for d, f in b["faces"].items()}
                elements.append({
                    "name": b["name"], "box_uv": False, "rescale": False, "locked": False,
                    "render_order": "default", "from": b["from"], "to": b["to"], "autouv": 0,
                    "color": len(outliner) % 8, "origin": b["origin"], "rotation": b["rotation"],
                    "faces": faces, "type": "cube", "uuid": uid})
                children.append(uid)
            outliner.append({
                "name": group, "origin": [8, 8, 8], "color": 0, "uuid": self._uuid("group", group),
                "export": True, "mirror_uv": False, "isOpen": True, "locked": False,
                "visibility": True, "autouv": 0, "children": children})
        return {
            "meta": {"format_version": "4.9", "model_format": "java_block", "box_uv": False},
            "name": self.name, "parent": "", "ambientocclusion": True, "front_gui_light": False,
            "visible_box": [1, 1, 0], "variable_placeholders": "", "variable_placeholder_buttons": [],
            "unhandled_root_fields": {}, "resolution": {"width": 16, "height": 16},
            "elements": elements, "outliner": outliner, "textures": textures}

    def _uuid(self, *parts):
        return str(uuid.uuid5(uuid.NAMESPACE_URL, "dungeonblocks/" + self.name + "/" + "/".join(map(str, parts))))


# ---------------------------------------------------------------------------------------------
# shared pieces
# ---------------------------------------------------------------------------------------------

# The mod's own bone textures (the lying Skeleton block's), warm bone white so bones separate from
# the stone they lie on - vanilla's grey skeleton disappears into a stone floor. skeleton_head's
# top-left quarter is the skull's face; skeleton_bottom's rows 13-16 are a long bone's side, and
# [13,7,16,10] a bone's end.
SKULL = "dungeonblocks:block/skeleton_head"
BONE = "dungeonblocks:block/skeleton_bottom"
BONE_SIDE = [0, 13, 16, 16]
BONE_END = [13, 7, 16, 10]
DARK_IRON = "dungeonblocks:block/dark_iron"
CHAIN = "minecraft:block/iron_chain"


def skull(p, group, name, x, y, z, size=6, facing="north", yaw=None):
    """A skull `size` px across, its corner at (x, y, z), its face toward `facing`, turned `yaw`
    degrees about its own centre (a JSON-legal angle) to face a diagonal."""
    faces = {"north": [0, 0, 8, 8], "south": [8, 8, 16, 16], "east": [0, 8, 8, 16],
             "west": [0, 8, 8, 16], "up": [8, 0, 16, 8], "down": [8, 0, 16, 8]}
    turn = {"north": {}, "south": {"north": "south", "south": "north"},
            "east": {"north": "east", "east": "south", "south": "west", "west": "north"},
            "west": {"north": "west", "west": "south", "south": "east", "east": "north"}}[facing]
    uv = {turn.get(d, d): faces[d] for d in faces}
    p.box(group, name, (x, y, z), (x + size, y + size, z + size), "skull", uv=uv,
          rot=("y", yaw) if yaw else None)


def head(p, group, name, x, y, z, key="head"):
    """A mob's head, 8px, its corner at (x, y, z) and its face to the north, from texture `key` in
    vanilla's head-box layout: the top-left 32x16 of a mob or player texture, as a skin lays it out
    (tools/gen_pike_head_textures.py draws the layout). Only the corner is read, so a whole 64x64
    mob texture and a 32x16 head cut from one take the same UVs, in their own pixel space."""
    uv = {"north": [8, 8, 16, 16], "east": [0, 8, 8, 16], "south": [24, 8, 32, 16], "west": [16, 8, 24, 16],
          # the top's front edge is its bottom row, next to the face; turned to lie toward the north
          "up": [16, 8, 8, 0], "down": [16, 0, 24, 8]}
    p.box(group, name, (x, y, z), (x + 8, y + 8, z + 8), key, uv=uv)


def bone(p, group, name, frm, to, rot=None, origin=None, skip=(), axis=None):
    """A long bone along `axis` ("x", "y" or "z"; default its longest): its sides from the bone
    strip, its ends the knuckle. A knuckle is a short fat bone - name its bone's axis."""
    axis = "xyz".index(axis) if axis else max(range(3), key=lambda i: to[i] - frm[i])
    ends = {0: ("east", "west"), 1: ("up", "down"), 2: ("north", "south")}[axis]
    length = to[axis] - frm[axis]
    u0 = max(0.0, 8 - length / 2)
    side = [u0, BONE_SIDE[1], min(16.0, u0 + length), BONE_SIDE[3]]
    uv = {d: BONE_END if d in ends else side for d in DIRS}
    # the strip runs along u. A face whose length runs down the screen instead - every side of a
    # standing bone, the top and bottom of one lying along z - turns it a quarter.
    turned = {0: (), 1: ("north", "east", "south", "west"), 2: ("up", "down")}[axis]
    p.box(group, name, frm, to, "bone", uv=uv, skip=skip, rot=rot, origin=origin,
          face_rot={d: 90 for d in turned})


def chain(p, group, name, x, z, y0, y1):
    """A vertical run of vanilla chain: its two crossed planes, as vanilla's chain block has them."""
    # the chain texture's two strips, cols 0-3 and 3-6, stretched over the run's length
    length = y1 - y0
    v0 = 0
    v1 = min(16, length)
    p.box(group, name + "_a", (x - 1.5, y0, z), (x + 1.5, y1, z), {"north": "chain", "south": "chain"},
          uv={"north": [3, v0, 0, v1], "south": [0, v0, 3, v1]}, rot=("y", 45), origin=(x, y0, z))
    p.box(group, name + "_b", (x, y0, z - 1.5), (x, y1, z + 1.5), {"west": "chain", "east": "chain"},
          uv={"west": [6, v0, 3, v1], "east": [3, v0, 6, v1]}, rot=("y", 45), origin=(x, y0, z))


# ---------------------------------------------------------------------------------------------
# projects
# ---------------------------------------------------------------------------------------------

def niche_wall(p):
    """The wall around a recess x 2-14, y 2-14, 12 deep. Every face takes vanilla's default UV, so
    the stone's courses run on unbroken across the pieces and into the neighbouring blocks."""
    p.box("wall", "sill", (0, 0, 0), (16, 2, 16), "stone")
    p.box("wall", "lintel", (0, 14, 0), (16, 16, 16), "stone")
    p.box("wall", "jamb_west", (0, 2, 0), (2, 14, 16), "stone", skip=("up", "down"))
    p.box("wall", "jamb_east", (14, 2, 0), (16, 14, 16), "stone", skip=("up", "down"))
    p.box("wall", "back", (2, 2, 12), (14, 14, 16), "stone", skip=("up", "down", "east", "west"))


def catacomb_niche_soul_lamp():
    """The niche's SOUL_LAMP remains, its own project so catacomb_niche.bbmodel and any edits to it
    stay untouched: a stone dish of soul soil in the middle of the recess, with a crossed soul flame."""
    p = Project("catacomb_niche_soul_lamp", {"stone": "minecraft:block/stone_bricks",
                                             "soil": "minecraft:block/soul_soil", "flame": "minecraft:block/soul_fire_0"})
    niche_wall(p)
    p.box("lamp", "dish", (4, 2, 2), (12, 4, 10), {"north": "stone", "south": "stone", "east": "stone", "west": "stone", "up": "soil"})
    # the whole first frame: an animated sprite's project UV spans its whole strip, one frame in game
    w, h = p.size("flame")
    for n, angle in enumerate((45, -45)):
        p.box("lamp", f"flame_{n}", (4, 4, 6), (12, 12, 6), {"north": "flame", "south": "flame"},
              uv={"north": [0, 0, w, h], "south": [0, 0, w, h]}, rot=("y", angle), origin=(8, 4, 6))
    return p


def catacomb_niche():
    """A burial niche cut into a wall, authored facing north (the opening is the north face), with a
    group for each thing that can lie in it - CatacombNicheBlock's REMAINS, "remains_<value>", one
    template per value in bbmodel_to_block_models.py. `stone` is filled per material by datagen;
    the template's stone bricks are only for display."""
    p = Project("catacomb_niche", {"stone": "minecraft:block/stone_bricks", "skull": SKULL, "bone": BONE})
    niche_wall(p)

    # skull_and_bones: a skull on one side, turned to look out past the two femurs heaped on the
    # other. Two symmetric layouts were tried first. A skull on crossed femurs hid the crossing, and
    # the knuckles poking out in front read as stubby feet; a femur across the front hid its jaw.
    # The skull is full size - 8px, so its face reads the way a placed skull's does; any smaller
    # and the face is two dashes on a lump. Turned a little toward the bones, as if it had rolled.
    g = "remains_skull_and_bones"
    skull(p, g, "skull", 6, 2, 3, size=8)
    p.groups[g][-1].update(rotation=[0, 22.5, 0], origin=[10, 6, 7])
    for n, (x, y, angle) in enumerate(((2.25, 2, None), (3.25, 3.5, 22.5))):
        turn = dict(rot=("y", angle), origin=(x + 0.75, y, 6.5)) if angle else {}
        bone(p, g, f"femur_{n}", (x, y, 2), (x + 1.5, y + 1.5, 11), **turn)
        for k, z in enumerate((1, 10.5)):
            bone(p, g, f"knuckle_{n}_{k}", (x - 0.25, y, z), (x + 1.75, y + 2, z + 1.5), axis="z", **turn)

    # skull: one skull, alone and set square in the middle of the niche, looking out
    skull(p, "remains_skull", "skull", 4, 2, 3, size=8)

    # bones: long bones stacked with their knuckles to the front, as the Paris catacombs stack
    # them - a course of four, three on those, two on top, each course in the last one's hollows
    g = "remains_bones"
    for row, (y, xs) in enumerate(((2, (3.5, 6.5, 9.5, 12.5)), (4, (5, 8, 11)), (6, (6.5, 9.5)))):
        for n, x in enumerate(xs):
            femur(p, g, f"femur_{row}_{n}", (x, y, 6.5), 10, along="z")

    # skulls: an ossuary shelf - a course of long bones, knuckles out, and two skulls on it, 6px
    # as on the bone pile. Square and staggered, one set back: turned toward each other they
    # cut into one another and read as a single mangled face.
    g = "remains_skulls"
    for n, x in enumerate((3.5, 6.5, 9.5, 12.5)):
        femur(p, g, f"femur_{n}", (x, 2, 6.5), 10, along="z")
    for n, (x, z) in enumerate(((2, 2), (8, 4.5))):
        skull(p, g, f"skull_{n}", x, 4, z, size=6)

    # skull_heap: the recess packed with skulls, floor to lintel, as an ossuary wall is. Two 6px
    # skulls side by side fill its width; a third behind them shows in the gap, and the top course
    # is one skull flanked by femurs laid knuckles out. Square, as on the shelf above.
    g = "remains_skull_heap"
    for n, (x, y, z) in enumerate(((2, 2, 1), (8, 2, 1.5), (5, 2, 6), (5, 8, 2))):
        skull(p, g, f"skull_{n}", x, y, z, size=6)
    for n, x in enumerate((3.25, 12.75)):
        femur(p, g, f"femur_{n}", (x, 8, 6.5), 10, along="z")
        femur(p, g, f"femur_{n}_upper", (x, 10, 6.5), 10, along="z")
    return p


def femur(p, group, name, centre, length=9, along="x", yaw=None, tilt=None):
    """A femur - a 1.5px shaft with a 2px knuckle at each end - lying along x or z with its
    underside at centre's y. It may turn about y (`yaw`) or lean about its cross axis (`tilt`), one
    or the other, pivoting on its centre."""
    cx, y, cz = centre
    half = length / 2
    if along == "x":
        shaft = ((cx - half + 1, y, cz - 0.75), (cx + half - 1, y + 1.5, cz + 0.75))
        knuckles = [((cx - half, y, cz - 1), (cx - half + 1.5, y + 2, cz + 1)),
                    ((cx + half - 1.5, y, cz - 1), (cx + half, y + 2, cz + 1))]
    else:
        shaft = ((cx - 0.75, y, cz - half + 1), (cx + 0.75, y + 1.5, cz + half - 1))
        knuckles = [((cx - 1, y, cz - half), (cx + 1, y + 2, cz - half + 1.5)),
                    ((cx - 1, y, cz + half - 1.5), (cx + 1, y + 2, cz + half))]
    rot = ("y", yaw) if yaw else (("z" if along == "x" else "x", tilt) if tilt else None)
    pivot = (cx, y + 1, cz)
    bone(p, group, name, *shaft, rot=rot, origin=pivot, axis=along)
    for k, (a, b) in enumerate(knuckles):
        bone(p, group, f"{name}_knuckle_{k}", a, b, rot=rot, origin=pivot, axis=along)


def bone_pile():
    """A heap of bones in four fill stages, each group adding to the last: bone_pile_1 is a few
    femurs on the floor, bone_pile_4 a heap with two skulls in it. Authored facing north: the
    skulls look that way. They are 6px, not the niche's 8: at 8 each one is half the block, and
    the pile reads as a skull with some bones round it rather than as a pile of bones."""
    p = Project("bone_pile", {"skull": SKULL, "bone": BONE})
    # stage 1: three femurs strewn on the floor
    femur(p, "pile_1", "f1", (8, 0, 11.5), 10, yaw=22.5)
    femur(p, "pile_1", "f2", (6.5, 0, 4.5), 9, yaw=-22.5)
    femur(p, "pile_1", "f3", (12.5, 0, 6.5), 8, along="z", yaw=22.5)
    # stage 2: a skull at the front, femurs thrown across the others
    skull(p, "pile_2", "skull_1", 2.5, 0, 2, size=6)
    p.groups["pile_2"][-1].update(rotation=[0, 22.5, 0], origin=[5.5, 3, 5])
    femur(p, "pile_2", "f4", (9, 1.5, 8), 11, along="z", yaw=45)
    femur(p, "pile_2", "f5", (8, 1.5, 12), 9, yaw=-22.5)
    # stage 3: femurs leaning into the heap, the middle rising. A leaning femur raises the end
    # toward the middle: raising the outer end made the heap bristle like antlers.
    femur(p, "pile_3", "f6", (12, 1.5, 10.5), 9, tilt=-22.5)
    femur(p, "pile_3", "f7", (4, 2, 11.5), 9, along="z", tilt=22.5)
    femur(p, "pile_3", "f8", (9.5, 3, 5), 10, yaw=-45)
    femur(p, "pile_3", "f9", (7, 3, 9.5), 8, along="z", yaw=-22.5)
    # stage 4: a second skull crowning the heap, and bones about it
    skull(p, "pile_4", "skull_2", 7, 4.5, 6, size=6)
    p.groups["pile_4"][-1].update(rotation=[0, -22.5, 0], origin=[10, 7.5, 9])
    femur(p, "pile_4", "f10", (4.5, 4.5, 8), 10, along="z", yaw=22.5)
    femur(p, "pile_4", "f11", (9, 5, 13), 9, tilt=-22.5)
    femur(p, "pile_4", "f12", (12.5, 3.5, 5.5), 8, along="z", tilt=-22.5)
    return p


def skull_pile():
    """The bone pile's skull-heavy twin, in the same four fill stages: skull_pile_1 is two skulls on
    the floor, skull_pile_4 a heap of six with one crowning it. A few femurs wedge between them so
    the heap reads as remains rather than as stacked blocks. Authored facing north, the skulls
    turned off it by 22.5 or 45 degrees, each kept inside the block when turned. 6px skulls, as
    the bone pile's: at 8 the heap is three skulls and nothing else."""
    p = Project("skull_pile", {"skull": SKULL, "bone": BONE})

    def placed(group, name, x, y, z, yaw):
        skull(p, group, name, x, y, z, size=6)
        p.groups[group][-1].update(rotation=[0, yaw, 0], origin=[x + 3, y + 3, z + 3])

    # stage 1: two skulls on the floor, a femur by them
    placed("pile_1", "skull_1", 1.5, 0, 2, 22.5)
    placed("pile_1", "skull_2", 9, 0, 7.5, -22.5)
    femur(p, "pile_1", "f1", (11, 0, 3.5), 8, yaw=-22.5)
    # stage 2: a third skull at the back, a femur across the gap
    placed("pile_2", "skull_3", 2, 0, 8.5, -45)
    femur(p, "pile_2", "f2", (7.5, 0, 8), 9, along="z", yaw=22.5)
    # stage 3: two skulls resting on the bottom course
    placed("pile_3", "skull_4", 3, 5, 5, -22.5)
    placed("pile_3", "skull_5", 8.5, 5, 7, 22.5)
    femur(p, "pile_3", "f3", (8, 5, 3.5), 8, tilt=-22.5)
    # stage 4: one skull crowning the heap
    placed("pile_4", "skull_6", 5.5, 10, 6, 45)
    femur(p, "pile_4", "f4", (4.5, 6, 11.5), 8, tilt=22.5)
    return p


def skull_pike(half, head_texture=None, name="skull_pike"):
    """A skull impaled on a pike, two blocks tall: a 2px pole of spruce bark, the skull on its top
    with the point driven out through the crown. Authored facing north: the skull looks that way.
    With `head_texture` the upper half carries a mob's head instead of the skull, in the same place
    (the lower half, the bare pole, is the skull pike's for every head)."""
    textures = {"pole": "minecraft:block/spruce_log", "skull": SKULL, "tip": DARK_IRON}
    if head_texture:
        textures = {"pole": "minecraft:block/spruce_log", "head": head_texture, "tip": DARK_IRON}
    p = Project(f"{name}_{half}", textures)
    if half == "lower":
        p.box("pike", "pole", (7, 0, 7), (9, 16, 9), "pole", skip=("up",))
    else:
        p.box("pike", "pole", (7, 0, 7), (9, 8, 9), "pole", skip=("down", "up"))
        if head_texture:
            head(p, "pike", "head", 4, 7, 4)
        else:
            skull(p, "pike", "skull", 4, 7, 4, size=8)
        # the point, out through the crown: a square shaft stepping down to a tip. Both rise above
        # the block, where vanilla's default UV runs off the top of the sprite and samples its
        # neighbour on the atlas, so their sides take the sprite's top rows instead.
        sides = ("north", "east", "south", "west")
        p.box("pike", "point", (7.25, 15, 7.25), (8.75, 16.5, 8.75), "tip", skip=("down",),
              uv={d: [7.25, 0, 8.75, 1.5] for d in sides})
        p.box("pike", "tip", (7.625, 16.5, 7.625), (8.375, 17.5, 8.375), "tip", skip=("down",),
              uv={d: [7.625, 0, 8.375, 1] for d in sides})
    return p


def candle(p, group, name, x, z, y, height=4):
    """A vanilla candle, 2px square and `height` tall, standing at (x, y, z): the candle texture's
    side, top and wick, as vanilla's candle templates sample them."""
    p.box(group, name, (x - 1, y, z - 1), (x + 1, y + height, z + 1), "candle", skip=("down",),
          uv={d: [0, 8, 2, 8 + height] for d in ("north", "east", "south", "west")} | {"up": [0, 6, 2, 8]})
    for n, angle in enumerate((45, -45)):
        p.box(group, f"{name}_wick_{n}", (x - 0.5, y + height, z), (x + 0.5, y + height + 1, z),
              {"north": "candle", "south": "candle"}, uv={"north": [0, 5, 1, 6], "south": [0, 5, 1, 6]},
              rot=("y", angle), origin=(x, y + height, z))


# The large candles' wax (tools/gen_large_candle_textures.py, placeholder art): `wax` is the side
# sheet, `top` the top and the wick. The lit models swap both for their _lit twins.
LARGE_CANDLE_TEX = {"wax": "dungeonblocks:block/large_candle", "top": "dungeonblocks:block/large_candle_top"}
# the huge candle's side is one strip cut across its two halves (huge_candle.png), so it reads as
# one candle rather than two stacked
HUGE_CANDLE_TEX = {"wax": "dungeonblocks:block/huge_candle", "top": "dungeonblocks:block/large_candle_top"}
# LargeCandleBlock's sizes: (width, height, wick height), all centred on the block
LARGE_CANDLE_SIZES = {"small": (4, 6, 1), "medium": (4, 10, 2), "large": (6, 13, 2)}


def wax_candle(p, group, name, cx, cz, w, h, wick, y=0, body=False):
    """A large candle `w` px square and `h` tall standing at (cx, y, cz), its rim and drips at the
    top of its sides, and a wick of `wick` px on crossed planes as vanilla's candle has. A `body` is
    the part of a candle below another's rim (the huge candle's lower half): its sides from the
    sheet's right half, no top and no wick."""
    x0, z0 = cx - w / 2, cz - w / 2
    sides = ("north", "east", "south", "west")
    if body:
        p.box(group, name, (x0, y, z0), (x0 + w, y + h, z0 + w), "wax", skip=("up", "down"),
              uv={d: [8, 0, 8 + w, h] for d in sides})
        return
    p.box(group, name, (x0, y, z0), (x0 + w, y + h, z0 + w), {d: "wax" for d in sides} | {"up": "top"},
          uv={d: [0, 0, w, h] for d in sides} | {"up": [4 - w / 2, 4 - w / 2, 4 + w / 2, 4 + w / 2]})
    for n, angle in enumerate((45, -45)):
        p.box(group, f"{name}_wick_{n}", (cx - 0.5, y + h, cz), (cx + 0.5, y + h + wick, cz),
              {"north": "top", "south": "top"}, uv={"north": [12, 0, 13, wick], "south": [12, 0, 13, wick]},
              rot=("y", angle), origin=(cx, y + h, cz))


def large_candle():
    """LargeCandleBlock's three sizes, a group each: the converter builds one model per size."""
    p = Project("large_candle", LARGE_CANDLE_TEX)
    for size, (w, h, wick) in LARGE_CANDLE_SIZES.items():
        wax_candle(p, size, "candle", 8, 8, w, h, wick)
    return p


def huge_candle(half):
    """A candle 24px tall and 8 across, in two blocks: the lower is all body, the upper carries the
    rim, the drips and the wick."""
    p = Project(f"huge_candle_{half}", HUGE_CANDLE_TEX)
    if half == "lower":
        wax_candle(p, "candle", "candle", 8, 8, 8, 16, 0, body=True)
    else:
        wax_candle(p, "candle", "candle", 8, 8, 8, 8, 2)
    return p


# the candle cluster's candles: (cx, cz, width, height, wick). CandleClusterBlock's flames and
# shape are worked out from the same numbers - keep them in step.
CANDLE_CLUSTER = [(4, 10, 4, 12, 2), (11, 11, 4, 8, 2), (8, 5, 4, 5, 1), (12, 4, 2, 3, 1)]


def candle_cluster():
    """Four candles of mixed heights burnt down unevenly in one cell, the tallest at the back."""
    p = Project("candle_cluster", LARGE_CANDLE_TEX)
    for n, (cx, cz, w, h, wick) in enumerate(CANDLE_CLUSTER):
        wax_candle(p, "candles", f"candle_{n}", cx, cz, w, h, wick)
    return p


# a chandelier's candles, on its ring: the four corners and the four mid-edges
CHANDELIER_CANDLES = [(2.5, 2.5), (8, 2.5), (13.5, 2.5), (2.5, 8), (13.5, 8), (2.5, 13.5), (8, 13.5), (13.5, 13.5)]
CHANDELIER_CANDLE_Y = 5
CHANDELIER_CANDLE_HEIGHT = 4


def chandelier():
    """An iron wheel of eight candles hung from the ceiling on one chain, four struts bracing the
    ring to it. The `candle` texture is swapped for candle_lit in the lit model."""
    p = Project("chandelier", {"iron": DARK_IRON, "candle": "minecraft:block/candle", "chain": CHAIN})
    # the ring, 1.5px bars at y 3-4.5: at 1px it vanished under the candles
    p.box("frame", "ring_n", (1.75, 3, 1.75), (14.25, 4.5, 3.25), "iron")
    p.box("frame", "ring_s", (1.75, 3, 12.75), (14.25, 4.5, 14.25), "iron")
    p.box("frame", "ring_w", (1.75, 3, 3.25), (3.25, 4.5, 12.75), "iron", skip=("north", "south"))
    p.box("frame", "ring_e", (12.75, 3, 3.25), (14.25, 4.5, 12.75), "iron", skip=("north", "south"))
    # a drip pan under each candle
    for n, (x, z) in enumerate(CHANDELIER_CANDLES):
        p.box("frame", f"pan_{n}", (x - 1.5, 4.5, z - 1.5), (x + 1.5, 5, z + 1.5), "iron")
    # the hub and its chain up to the ceiling
    p.box("frame", "hub", (7, 3, 7), (9, 5, 9), "iron")
    chain(p, "frame", "chain", 8, 8, 5, 16)
    # struts from the chain down to the ring's mid-edges, 45 degrees
    for n, (axis, angle, centre) in enumerate((("z", -45, (5.25, 7, 8)), ("z", 45, (10.75, 7, 8)),
                                                ("x", 45, (8, 7, 5.25)), ("x", -45, (8, 7, 10.75)))):
        cx, cy, cz = centre
        half = 3.9
        p.box("frame", f"strut_{n}", (cx - 0.5, cy - half, cz - 0.5), (cx + 0.5, cy + half, cz + 0.5), "iron",
              rot=(axis, angle), origin=centre)
    for n, (x, z) in enumerate(CHANDELIER_CANDLES):
        candle(p, "candles", f"candle_{n}", x, z, CHANDELIER_CANDLE_Y, CHANDELIER_CANDLE_HEIGHT)
    return p


# a bone chandelier's candles, one on the crown of each skull. BoneChandelierBlock's FLAMES match.
BONE_CHANDELIER_CANDLES = [(8, 3), (8, 13), (3, 8), (13, 8)]


def bone_chandelier():
    """Sedlec's idea in one block: four skulls looking outward, a candle on each crown, femurs from
    skull to skull and across the middle, four ribs up to the chain. 5px skulls: at 6 neighbours
    cut into each other at the corners. The candles are the iron chandelier's height at the same y,
    so the flames sit at the same FLAME_Y."""
    p = Project("bone_chandelier", {"bone": BONE, "skull": SKULL, "candle": "minecraft:block/candle",
                                    "chain": CHAIN})
    for n, (x, z, facing) in enumerate(((5.5, 0.5, "north"), (5.5, 10.5, "south"), (0.5, 5.5, "west"),
                                        (10.5, 5.5, "east"))):
        skull(p, "frame", f"skull_{n}", x, 0, z, size=5, facing=facing)
    # femurs from skull to skull, across each corner
    for n, (x, z, yaw) in enumerate(((4.5, 4.5, 45), (11.5, 4.5, -45), (4.5, 11.5, -45), (11.5, 11.5, 45))):
        femur(p, "frame", f"corner_{n}", (x, 2, z), 8, yaw=yaw)
    # the hub, the arms out to the backs of the skulls, and the chain
    bone(p, "frame", "hub", (7, 0, 7), (9, 5, 9), axis="y")
    bone(p, "frame", "arm_x", (5.5, 2, 7.25), (10.5, 3.5, 8.75), axis="x")
    bone(p, "frame", "arm_z", (7.25, 2, 5.5), (8.75, 3.5, 10.5), axis="z")
    chain(p, "frame", "chain", 8, 8, 5, 16)
    # ribs from behind each skull's crown up to the chain
    for n, (axis, angle, centre) in enumerate((("z", -22.5, (6.5, 8, 8)), ("z", 22.5, (9.5, 8, 8)),
                                                ("x", 22.5, (8, 8, 6.5)), ("x", -22.5, (8, 8, 9.5)))):
        cx, cy, cz = centre
        bone(p, "frame", f"rib_{n}", (cx - 0.5, cy - 3.5, cz - 0.5), (cx + 0.5, cy + 3.5, cz + 0.5), axis="y",
             rot=(axis, angle), origin=centre)
    for n, (x, z) in enumerate(BONE_CHANDELIER_CANDLES):
        candle(p, "candles", f"candle_{n}", x, z, CHANDELIER_CANDLE_Y, CHANDELIER_CANDLE_HEIGHT)
    return p


# the medium bone chandelier: 8 skulls round a ring this far from the centre, in pixels, each with a
# candle on its crown. MediumBoneChandelierBlock's FLAMES match MEDIUM_BONE_CHANDELIER_CANDLES.
MEDIUM_CHANDELIER_RADIUS = 14
MEDIUM_CHANDELIER_SKULL = 5
MEDIUM_BONE_CHANDELIER_CANDLES = [
    (round(8 + MEDIUM_CHANDELIER_RADIUS * math.cos(math.radians(a)), 2),
     round(8 + MEDIUM_CHANDELIER_RADIUS * math.sin(math.radians(a)), 2)) for a in range(0, 360, 45)]


def bone_between(p, group, name, a, b, y, trim=0.0):
    """A femur lying from (ax, az) to (bx, bz) at height y, shortened by `trim` at each end. It must
    run at a JSON-legal angle (a multiple of 22.5 degrees, within 45 of x or z)."""
    along, yaw, length = _lay(name, a, b)
    centre = ((a[0] + b[0]) / 2, y, (a[1] + b[1]) / 2)
    femur(p, group, name, centre, round(length - 2 * trim, 2), along=along, yaw=yaw)


def medium_bone_chandelier():
    """A Sedlec-style bone chandelier about 2.5 blocks across, one block whose model overhangs its
    eight neighbours: a vertebra column for the hub, eight femur spokes
    out to eight skulls looking outward, a candle on each skull's crown, a femur rim from skull to
    skull, and four ribs leaning in to the chain. (A small skull finial under the hub was tried and
    dropped by the user, Nov 3.) The candles stand where the iron chandelier's do
    (y 5, 4 tall), so ChandelierBlock's FLAME_Y holds."""
    p = Project("medium_bone_chandelier", {"bone": BONE, "skull": SKULL, "candle": "minecraft:block/candle",
                                           "chain": CHAIN})
    half = MEDIUM_CHANDELIER_SKULL / 2
    # skulls, cardinal ones squarely outward, diagonal ones turned 45 from north or south
    facings = {0: ("east", None), 45: ("south", 45), 90: ("south", None), 135: ("south", -45),
               180: ("west", None), 225: ("north", 45), 270: ("north", None), 315: ("north", -45)}
    for n, (cx, cz) in enumerate(MEDIUM_BONE_CHANDELIER_CANDLES):
        facing, yaw = facings[n * 45]
        skull(p, "frame", f"skull_{n}", cx - half, 0, cz - half, size=MEDIUM_CHANDELIER_SKULL,
              facing=facing, yaw=yaw)
    # spokes from the hub to each skull, at mid-skull height; the rim from skull to skull
    for n, (cx, cz) in enumerate(MEDIUM_BONE_CHANDELIER_CANDLES):
        bone_between(p, "frame", f"spoke_{n}", (8, 8), (cx, cz), 1.5, trim=0)
        nx, nz = MEDIUM_BONE_CHANDELIER_CANDLES[(n + 1) % 8]
        bone_between(p, "frame", f"rim_{n}", (cx, cz), (nx, nz), 1.5, trim=1.5)
    # the hub: vertebrae stacked up to the chain
    for n, y in enumerate((0, 2.5, 5, 7.5, 10)):
        bone(p, "frame", f"vertebra_{n}", (6, y, 6), (10, y + 1.5, 10), axis="y")
        bone(p, "frame", f"disc_{n}", (7, y + 1.5, 7), (9, y + 2.5, 9), axis="y")
    chain(p, "frame", "chain", 8, 8, 12.5, 16)
    # ribs from the spokes up to the top of the hub, leaning in
    for n, (axis, angle, centre) in enumerate((("z", -22.5, (4, 7, 8)), ("z", 22.5, (12, 7, 8)),
                                                ("x", 22.5, (8, 7, 4)), ("x", -22.5, (8, 7, 12)))):
        cx, cy, cz = centre
        bone(p, "frame", f"rib_{n}", (cx - 0.5, cy - 5, cz - 0.5), (cx + 0.5, cy + 5, cz + 0.5), axis="y",
             rot=(axis, angle), origin=centre)
    for n, (x, z) in enumerate(MEDIUM_BONE_CHANDELIER_CANDLES):
        candle(p, "candles", f"candle_{n}", x, z, CHANDELIER_CANDLE_Y, CHANDELIER_CANDLE_HEIGHT)
    return p


def ring_points(radius, count, start=0.0):
    """`count` points round a ring `radius` px from the block's centre, from `start` degrees
    (0 = east, 90 = south), as (x, z) rounded to hundredths."""
    return [(round(8 + radius * math.cos(math.radians(start + a * 360 / count)), 2),
             round(8 + radius * math.sin(math.radians(start + a * 360 / count)), 2)) for a in range(count)]


def _lay(name, a, b):
    """How to lay a straight piece from (ax, az) to (bx, bz): the axis it runs along, its yaw about
    y and its length. It must run at a JSON-legal angle (a multiple of 22.5 within 45 of x or z)."""
    dx, dz = b[0] - a[0], b[1] - a[1]
    if abs(dx) >= abs(dz):
        if dx < 0:
            dx, dz = -dx, -dz
        along, yaw = "x", math.degrees(math.atan2(-dz, dx))
    else:
        if dz < 0:
            dx, dz = -dx, -dz
        along, yaw = "z", math.degrees(math.atan2(dx, dz))
    yaw = round(yaw, 3)
    # points are rounded to hundredths, which can put a legal angle a few hundredths off
    if abs(yaw - round(yaw / 22.5) * 22.5) > 0.1:
        raise SystemExit(f"{name}: {yaw} degrees is not a JSON-legal angle")
    return along, round(yaw / 22.5) * 22.5 or None, math.hypot(dx, dz)


def bar_between(p, group, name, a, b, y0, y1, width=1.5, tex="iron", extend=0.0):
    """A square iron bar lying from (ax, az) to (bx, bz) between heights y0 and y1, `extend` px
    longer at each end (so the corners of a polygon of bars close)."""
    along, yaw, length = _lay(name, a, b)
    cx, cz = (a[0] + b[0]) / 2, (a[1] + b[1]) / 2
    half, w = length / 2 + extend, width / 2
    if along == "x":
        frm, to = (cx - half, y0, cz - w), (cx + half, y1, cz + w)
    else:
        frm, to = (cx - w, y0, cz - half), (cx + w, y1, cz + half)
    p.box(group, name, frm, to, tex, rot=("y", yaw) if yaw else None, origin=(cx, (y0 + y1) / 2, cz))


def lean(p, group, name, bearing, r, y, length, angle, width=1.0, tex="iron", bone_tex=False):
    """A strut or rib `length` long, its centre `r` px out from the middle at height y on a
    cardinal `bearing` (0 east, 90 south, 180 west, 270 north), leaning `angle` degrees with its
    top toward the middle. Only cardinal ones can lean: a diagonal would turn on two axes."""
    rad = math.radians(bearing)
    cx, cz = 8 + r * math.cos(rad), 8 + r * math.sin(rad)
    h, w = length / 2, width / 2
    # the signs the chandeliers' struts have always had: east and north lean on +, west and south on -
    axis, sign = {0: ("z", 1), 180: ("z", -1), 270: ("x", 1), 90: ("x", -1)}[bearing]
    frm, to = (cx - w, y - h, cz - w), (cx + w, y + h, cz + w)
    if bone_tex:
        bone(p, group, name, frm, to, axis="y", rot=(axis, sign * angle), origin=(cx, y, cz))
    else:
        p.box(group, name, frm, to, tex, rot=(axis, sign * angle), origin=(cx, y, cz))


def skull_facing(bearing):
    """The facing and yaw of a skull looking out along `bearing` (a multiple of 22.5): the nearest
    of east/south/west/north, preferring south or north on a diagonal, turned the rest of the way."""
    bearing %= 360
    if bearing % 90 == 45:
        c = 90 if bearing < 180 else 270
    else:
        c = round(bearing / 90) * 90 % 360
    facing = {0: "east", 90: "south", 180: "west", 270: "north"}[c]
    yaw = c - bearing
    if yaw > 180:
        yaw -= 360
    if yaw < -180:
        yaw += 360
    return facing, (yaw or None)


# The large bone chandelier: the medium one as its upper tier (8 skulls, radius 14, y 0), turned
# 22.5 degrees so the cardinal ribs from the lower tier land on its rim between two skulls - square
# on, they ran into a skull's face (Nov 4: "a big nose, or the skull eating a bone"). The lower tier
# a block down: 8 skulls at the corners of an octagon of femurs (radius 30) and 8 more at the middles
# of its sides. LargeChandelierBlock's wicks for it match these.
LARGE_BONE_UPPER = ring_points(MEDIUM_CHANDELIER_RADIUS, 8, 22.5)
LARGE_BONE_LOWER_VERTICES = ring_points(30, 8)
LARGE_BONE_LOWER_SIDES = ring_points(30 * math.cos(math.radians(22.5)), 8, 22.5)
LARGE_BONE_LOWER_SKULL = 6
LARGE_BONE_LOWER_Y = -12


def large_bone_chandelier():
    """A two-tier Sedlec bone chandelier about four blocks across and two tall, hung from the
    block above its core: the medium bone chandelier as the upper tier; a block below it a ring of
    16 larger skulls on an octagon of femurs, each with a candle on its crown, eight femur spokes
    to the vertebra column and four ribs up to the upper tier. (Small skulls hanging under the ring
    were tried and dropped by the user, Nov 4.) Wider than a block model may be: the converter splits
    it into parts that LargeChandelierRenderer draws side by side."""
    p = Project("large_bone_chandelier", {"bone": BONE, "skull": SKULL, "candle": "minecraft:block/candle",
                                          "chain": CHAIN})
    # --- the upper tier: the medium bone chandelier's ring, spokes, rim and ribs, turned 22.5
    half = MEDIUM_CHANDELIER_SKULL / 2
    for n, (cx, cz) in enumerate(LARGE_BONE_UPPER):
        facing, yaw = skull_facing(22.5 + n * 45)
        skull(p, "upper", f"skull_{n}", cx - half, 0, cz - half, size=MEDIUM_CHANDELIER_SKULL, facing=facing, yaw=yaw)
        bone_between(p, "upper", f"spoke_{n}", (8, 8), (cx, cz), 1.5)
        nx, nz = LARGE_BONE_UPPER[(n + 1) % 8]
        bone_between(p, "upper", f"rim_{n}", (cx, cz), (nx, nz), 1.5, trim=1.5)
    for n, bearing in enumerate((180, 0, 270, 90)):
        lean(p, "upper", f"rib_{n}", bearing, 4, 7, 10, 22.5, bone_tex=True)
    # --- the column: vertebrae from the lower hub up to the chain
    for n in range(10):
        y = LARGE_BONE_LOWER_Y + n * 2.5
        bone(p, "column", f"vertebra_{n}", (6, y, 6), (10, y + 1.5, 10), axis="y")
        bone(p, "column", f"disc_{n}", (7, y + 1.5, 7), (9, y + 2.5, 9), axis="y")
    chain(p, "column", "chain", 8, 8, 12.5, 16)
    # --- the lower tier
    size, y0 = LARGE_BONE_LOWER_SKULL, LARGE_BONE_LOWER_Y
    ring = [pt for pair in zip(LARGE_BONE_LOWER_VERTICES, LARGE_BONE_LOWER_SIDES) for pt in pair]
    for n, (cx, cz) in enumerate(ring):
        facing, yaw = skull_facing(n * 22.5)
        skull(p, "lower", f"skull_{n}", cx - size / 2, y0, cz - size / 2, size=size, facing=facing, yaw=yaw)
        nx, nz = ring[(n + 1) % 16]
        bone_between(p, "lower", f"rim_{n}", (cx, cz), (nx, nz), y0 + 2, trim=size / 2)
    # each spoke two femurs end to end: one 30 px femur would straddle two of the parts the
    # converter splits the model into
    for n, (cx, cz) in enumerate(LARGE_BONE_LOWER_VERTICES):
        mid = ((8 + cx) / 2, (8 + cz) / 2)
        bone_between(p, "lower", f"spoke_{n}_inner", (8, 8), mid, y0 + 2.5)
        bone_between(p, "lower", f"spoke_{n}_outer", mid, (cx, cz), y0 + 2.5)
    # ribs at 45 degrees from the back of each cardinal lower skull up to the middle of the upper
    # tier's rim femur above it (13 px out, its top at y 2.5)
    # Each rib is two bones meeting at a knuckle: one 19 px bone stretched the 16 px bone strip
    # over it (Nov 4).
    rib_half = 13.5 * math.sqrt(2) / 2
    step = rib_half / 2 / math.sqrt(2)
    for n, bearing in enumerate((180, 0, 270, 90)):
        lean(p, "lower", f"rib_{n}_inner", bearing, 20.25 - step, -4.25 + step, rib_half, 45, bone_tex=True)
        lean(p, "lower", f"rib_{n}_outer", bearing, 20.25 + step, -4.25 - step, rib_half, 45, bone_tex=True)
        rad = math.radians(bearing)
        kx, kz = 8 + 20.25 * math.cos(rad), 8 + 20.25 * math.sin(rad)
        bone(p, "lower", f"rib_{n}_knuckle", (kx - 1, -5.25, kz - 1), (kx + 1, -3.25, kz + 1), axis="y")
    for n, (x, z) in enumerate(LARGE_BONE_UPPER):
        candle(p, "candles", f"upper_candle_{n}", x, z, CHANDELIER_CANDLE_Y, CHANDELIER_CANDLE_HEIGHT)
    for n, (x, z) in enumerate(ring):
        candle(p, "candles", f"lower_candle_{n}", x, z, y0 + size, CHANDELIER_CANDLE_HEIGHT)
    return p


def iron_octagon(p, group, name, corners, y0, y1, width=1.5):
    """A ring of iron bars through `corners`, each bar run long enough to close its corner."""
    for n, a in enumerate(corners):
        bar_between(p, group, f"{name}_{n}", a, corners[(n + 1) % len(corners)], y0, y1, width, extend=width / 2)


def pans_and_drops(p, group, name, points, y, drop=True):
    """A 3px drip pan just under height y beneath each candle, and a small iron drop under it."""
    for n, (x, z) in enumerate(points):
        p.box(group, f"{name}_pan_{n}", (x - 1.5, y - 0.5, z - 1.5), (x + 1.5, y, z + 1.5), "iron")
        if drop:
            p.box(group, f"{name}_drop_{n}", (x - 0.5, y - 4, z - 0.5), (x + 0.5, y - 2, z + 0.5), "iron")


# The medium iron chandelier: an octagonal wheel (corners 20 px out, at 22.5 + 45n degrees, so
# its sides run square and diagonal) with a candle at each corner, and a square inner ring with
# four more. MediumChandelierBlock's FLAMES match.
MEDIUM_IRON_CORNERS = ring_points(20, 8, 22.5)
MEDIUM_IRON_INNER = ring_points(9, 4)


def medium_chandelier():
    """The iron chandelier grown to a room's centrepiece, one block whose model overhangs its
    neighbours, as the medium bone chandelier does: an octagonal wheel of eight candles on eight
    spokes, a square inner ring of four more, struts from the inner ring to the chain, an iron drop
    under each corner and a finial under the hub. Candles at the small chandelier's y and height,
    so its FLAME_Y holds."""
    p = Project("medium_chandelier", {"iron": DARK_IRON, "candle": "minecraft:block/candle", "chain": CHAIN})
    iron_octagon(p, "frame", "rim", MEDIUM_IRON_CORNERS, 3, 4.5)
    for n, c in enumerate(MEDIUM_IRON_CORNERS):
        bar_between(p, "frame", f"spoke_{n}", (8, 8), c, 3.25, 4.25, 1)
    # the inner ring: a square through the four inner candles, its corners on the diagonals
    iron_octagon(p, "frame", "inner", ring_points(9 * math.sqrt(2), 4, 45), 3, 4.5)
    pans_and_drops(p, "frame", "corner", MEDIUM_IRON_CORNERS, 5)
    pans_and_drops(p, "frame", "inner", MEDIUM_IRON_INNER, 5, drop=False)
    # the hub, a finial under it and the chain above
    p.box("frame", "hub", (6.5, 2, 6.5), (9.5, 6, 9.5), "iron")
    p.box("frame", "finial", (7.25, -1, 7.25), (8.75, 2, 8.75), "iron")
    p.box("frame", "finial_tip", (7.75, -2, 7.75), (8.25, -1, 8.25), "iron")
    chain(p, "frame", "chain", 8, 8, 6, 16)
    # struts from the inner ring up to the chain, 45 degrees
    for n, bearing in enumerate((180, 0, 270, 90)):
        lean(p, "frame", f"strut_{n}", bearing, 4.75, 9, 12.5, 45)
    for n, (x, z) in enumerate(MEDIUM_IRON_CORNERS + MEDIUM_IRON_INNER):
        candle(p, "candles", f"candle_{n}", x, z, CHANDELIER_CANDLE_Y, CHANDELIER_CANDLE_HEIGHT)
    return p


# The large iron chandelier: an upper wheel (corners 16 px out) of 8 candles at y 5, and a block down
# a lower wheel (corners 30 px out) with 16: one at each corner and one at the middle of each side.
# LargeChandelierBlock's wicks for it match.
LARGE_IRON_UPPER = ring_points(16, 8, 22.5)
LARGE_IRON_LOWER_CORNERS = ring_points(30, 8, 22.5)
LARGE_IRON_LOWER_SIDES = ring_points(30 * math.cos(math.radians(22.5)), 8)
LARGE_IRON_LOWER_Y = -10


def large_chandelier():
    """A two-tier iron chandelier about four blocks across and two tall: an octagonal upper wheel of
    eight candles, and a block below it a wider wheel of sixteen with an inner ring, both on spokes
    from a central post; four struts brace the lower wheel to the upper. Split by the converter into
    parts that LargeChandelierRenderer draws side by side."""
    p = Project("large_chandelier", {"iron": DARK_IRON, "candle": "minecraft:block/candle", "chain": CHAIN})
    # --- upper wheel
    iron_octagon(p, "upper", "rim", LARGE_IRON_UPPER, 3, 4.5)
    for n, c in enumerate(LARGE_IRON_UPPER):
        bar_between(p, "upper", f"spoke_{n}", (8, 8), c, 3.25, 4.25, 1)
    pans_and_drops(p, "upper", "upper", LARGE_IRON_UPPER, 5)
    # --- the post: a hub on each wheel, a finial under the lower one, the chain above
    y = LARGE_IRON_LOWER_Y
    p.box("post", "post", (7.25, y - 2, 7.25), (8.75, 6, 8.75), "iron")
    p.box("post", "upper_hub", (6.5, 2, 6.5), (9.5, 6, 9.5), "iron")
    p.box("post", "lower_hub", (6.5, y - 3, 6.5), (9.5, y + 1, 9.5), "iron")
    p.box("post", "finial", (7.25, y - 5, 7.25), (8.75, y - 3, 8.75), "iron")
    p.box("post", "finial_tip", (7.75, y - 6, 7.75), (8.25, y - 5, 8.25), "iron")
    chain(p, "post", "chain", 8, 8, 6, 16)
    # --- lower wheel: the rim, an inner ring halfway out, spokes, pans
    iron_octagon(p, "lower", "rim", LARGE_IRON_LOWER_CORNERS, y - 2, y - 0.5)
    iron_octagon(p, "lower", "inner", ring_points(15, 8, 22.5), y - 2, y - 0.5, 1)
    # each spoke in two halves, meeting at the inner ring: one 30 px bar would straddle two of the
    # parts the converter splits the model into
    for n, c in enumerate(LARGE_IRON_LOWER_CORNERS):
        mid = ((8 + c[0]) / 2, (8 + c[1]) / 2)
        bar_between(p, "lower", f"spoke_{n}_inner", (8, 8), mid, y - 1.75, y - 0.75, 1)
        bar_between(p, "lower", f"spoke_{n}_outer", mid, c, y - 1.75, y - 0.75, 1)
    pans_and_drops(p, "lower", "corner", LARGE_IRON_LOWER_CORNERS, y)
    pans_and_drops(p, "lower", "side", LARGE_IRON_LOWER_SIDES, y, drop=False)
    # struts from the middles of the lower wheel's square sides up to the upper wheel's, 45 degrees
    lower_r = 30 * math.cos(math.radians(22.5))
    upper_r = 16 * math.cos(math.radians(22.5))
    for n, bearing in enumerate((180, 0, 270, 90)):
        lean(p, "struts", f"strut_{n}", bearing, (lower_r + upper_r) / 2, (y - 0.5 + 3) / 2,
             (lower_r - upper_r) * math.sqrt(2), 45)
    for n, (x, z) in enumerate(LARGE_IRON_UPPER):
        candle(p, "candles", f"upper_candle_{n}", x, z, CHANDELIER_CANDLE_Y, CHANDELIER_CANDLE_HEIGHT)
    for n, (x, z) in enumerate(LARGE_IRON_LOWER_CORNERS + LARGE_IRON_LOWER_SIDES):
        candle(p, "candles", f"lower_candle_{n}", x, z, y, CHANDELIER_CANDLE_HEIGHT)
    return p


def skull_candle():
    """A full-size skull with a candle melted on its crown, on the floor (`floor`) or on an iron
    bracket against a wall to the south (`wall`). The poured wax has its own texture key, always the
    unlit sprite: the lit one paints the flame's glow on the rows it samples, which turned every run
    of wax orange. SkullCandleBlock's shapes and flames match these numbers."""
    p = Project("skull_candle", {"skull": SKULL, "candle": "minecraft:block/candle", "wax": "minecraft:block/candle",
                                 "iron": DARK_IRON})
    wax_side = [0, 8, 1, 9]
    wax_top = [0, 6, 2, 8]

    def wax(box_group, name, frm, to):
        p.box(box_group, name, frm, to, "wax",
              uv={"north": wax_side, "south": wax_side, "east": wax_side, "west": wax_side,
                  "up": wax_top, "down": wax_top})

    for group, y, z in (("floor", 0, 4), ("wall", 2, 8)):
        top = y + 8
        skull(p, group, "skull", 4, y, z, size=8)
        # a pool on the crown, the candle in it, and runs of wax over the brow and one side
        wax(group, "pool", (6, top, z + 2), (10, top + 1, z + 6))
        candle(p, group, "candle", 8, z + 4, top + 1, 3)
        # sunk half a pixel into the skull: a full pixel proud, they read as legs gripping it
        wax(group, "run_brow_long", (9, top - 0.5, z + 0.5), (10, top + 0.5, z + 2))
        wax(group, "drip_brow_long", (9, top - 2, z - 0.5), (10, top + 0.5, z + 0.5))
        wax(group, "run_brow_short", (6, top - 0.5, z + 0.5), (7, top + 0.5, z + 2))
        wax(group, "drip_brow_short", (6, top - 1, z - 0.5), (7, top + 0.5, z + 0.5))
        wax(group, "run_side", (10, top - 0.5, z + 3), (11.5, top + 0.5, z + 4))
        wax(group, "drip_side", (11.5, top - 3, z + 3), (12.5, top + 0.5, z + 4))
    p.box("wall", "bracket", (4, 1, 8), (12, 2, 16), "iron")
    return p


def shelf():
    """A wall shelf, authored facing north with its wall to the south: a 4px board 10 deep on a
    stepped corbel, a template per ShelfBlock CONTENTS (`brick` is filled per material by datagen).
    The board's front is the brick's bottom band, joint along its foot, and its top runs the joint
    along the wall, so a run of them reads as one long brick. `empty` holds only the board: a tome
    lies on it."""
    p = Project("shelf", {"brick": "minecraft:block/stone_bricks", "skull": SKULL, "bone": BONE})
    band = [0, 12, 16, 16]
    p.box("board", "board", (0, 4, 6), (16, 8, 16), "brick", skip=("south",),
          uv={"north": band, "up": [0, 6, 16, 16], "down": [0, 6, 16, 16], "west": [0, 12, 10, 16],
              "east": [6, 12, 16, 16]})
    p.box("board", "corbel_upper", (5, 2, 10), (11, 4, 16), "brick", skip=("south", "up"),
          uv={"north": [5, 8, 11, 10], "down": [5, 6, 11, 12], "west": [0, 8, 6, 10], "east": [10, 8, 16, 10]})
    p.box("board", "corbel_lower", (5, 0, 13), (11, 2, 16), "brick", skip=("south", "up"),
          uv={"north": [5, 10, 11, 12], "down": [5, 9, 11, 12], "west": [0, 10, 3, 12], "east": [13, 10, 16, 12]})

    # bones: long bones stacked knuckles out, a course of five with the next in its hollows. Femurs,
    # not plain boxes: touching 3px boxes merged into one solid white block.
    g = "contents_bones"
    for row, (y, xs) in enumerate(((8, (2, 5, 8, 11, 14)), (10, (3.5, 6.5, 9.5, 12.5)), (12, (5, 8, 11)))):
        for n, x in enumerate(xs):
            femur(p, g, f"femur_{row}_{n}", (x, y, 11), 9, along="z")

    # skulls: two side by side, looking out
    for n, x in enumerate((1.5, 8.5)):
        skull(p, "contents_skulls", f"skull_{n}", x, 8, 8, size=6)

    # skull_and_bones: a skull at one end, a little stack of femurs at the other
    g = "contents_skull_and_bones"
    skull(p, g, "skull", 2, 8, 8, size=6)
    for n, (x, y) in enumerate(((10, 8), (13, 8), (11.5, 10))):
        femur(p, g, f"femur_{n}", (x, y, 11), 9, along="z")
    return p


def iron_ring(p, group, name, centre, size, plane, bar=0.75, depth=1.5):
    """A square ring of iron bars, `size` px across, in the "xy" or "zy" plane, `depth` thick."""
    cx, cy, cz = centre
    h = size / 2
    if plane == "xy":
        lo, hi = (cx - h, cz - depth / 2), (cx + h, cz + depth / 2)
        box = lambda a0, a1, y0, y1: ((a0, y0, lo[1]), (a1, y1, hi[1]))
    else:
        lo, hi = (cz - h, cx - depth / 2), (cz + h, cx + depth / 2)
        box = lambda a0, a1, y0, y1: ((lo[1], y0, a0), (hi[1], y1, a1))
    a0, a1 = (cx - h, cx + h) if plane == "xy" else (cz - h, cz + h)
    p.box(group, f"{name}_top", *box(a0, a1, cy + h - bar, cy + h), "iron")
    p.box(group, f"{name}_bottom", *box(a0, a1, cy - h, cy - h + bar), "iron")
    p.box(group, f"{name}_0", *box(a0, a0 + bar, cy - h + bar, cy + h - bar), "iron", skip=("up", "down"))
    p.box(group, f"{name}_1", *box(a1 - bar, a1, cy - h + bar, cy + h - bar), "iron", skip=("up", "down"))


def manacles():
    """Chain fixture: a pair of iron cuffs hanging from a ring, linked to it in an inverted V. A
    chain fixture replaces the bottom chain link, so its own chain reaches y 16 to meet the link
    above. The cuffs hang square to each other, as dangling ones do, so no view sees both
    edge-on."""
    p = Project("chain_fixture_manacles", {"iron": DARK_IRON, "chain": CHAIN})
    chain(p, "fixture", "chain", 8, 8, 11, 16)
    iron_ring(p, "fixture", "ring", (8, 9, 8), 3.5, "xy", bar=0.75, depth=1)
    # a few links stepping down and out to each cuff, turned alternately like a chain's
    for side, sx in (("w", -1), ("e", 1)):
        for k in range(3):
            x = 8 + sx * (2.25 + 1.25 * k)
            y = 6.75 - 1.25 * k
            if k % 2 == 0:
                p.box("fixture", f"link_{side}_{k}", (x - 0.75, y - 0.5, 7.75), (x + 0.75, y + 0.5, 8.25), "iron")
            else:
                p.box("fixture", f"link_{side}_{k}", (x - 0.25, y - 0.75, 7.25), (x + 0.25, y + 0.75, 8.75), "iron")
        # the cuff, 4px across, under the last link
        iron_ring(p, "fixture", f"cuff_{side}", (8 + sx * 5.5, 2.25, 8), 4.5, "xy" if sx < 0 else "zy")
    return p


def skeleton_remains_shackles():
    """What a hanging Skeleton Remains hangs from: an iron plate and eye on the ceiling, two chains
    splaying down from the eye at 45 degrees, and a cuff round each wrist. Not a block:
    SkeletonRemainsRenderer draws it over the raised hands. y 0 is level with the hands' tips and the
    ceiling is y 8 (SkeletonRemainsEntity.HANGING_REACH is the raised hands' 2.25 blocks plus this half
    block); the wrists are 5.9px either side of the middle, where the raised, spread arms put them.
    The chains are vanilla's chain texture on two crossed planes, as the mod's other chains are (the
    first try, small iron boxes for links, read as blocks, Nov 4). The cuffs lie flat round the
    wrist, 1.5px tall, with a 2.2px hole for the 2px arm."""
    p = Project("skeleton_remains_shackles", {"iron": DARK_IRON, "chain": CHAIN})
    g = "shackles"
    p.box(g, "plate", (6, 7.25, 6), (10, 8, 10), "iron")
    iron_ring(p, g, "eye", (8, 6, 8), 2.5, "xy", bar=0.5, depth=0.75)
    wrist, top, cuff_top = 5.9, 5.0, -1.5
    drop = top - cuff_top                     # the chain runs at 45: as far out as it drops
    length = drop * math.sqrt(2)
    for side, sx in (("w", -1), ("e", 1)):
        cx = 8 + sx * (wrist - drop / 2)
        cy = (top + cuff_top) / 2
        # the top leans in toward the eye: + on the east side, - on the west (as the struts' signs)
        rot = ("z", 45 * sx)
        v1 = min(16, round(length, 2))
        p.box(g, f"chain_{side}_a", (cx - 1.5, cy - length / 2, 8), (cx + 1.5, cy + length / 2, 8),
              {"north": "chain", "south": "chain"}, uv={"north": [3, 0, 0, v1], "south": [0, 0, 3, v1]},
              rot=rot, origin=(cx, cy, 8))
        p.box(g, f"chain_{side}_b", (cx, cy - length / 2, 6.5), (cx, cy + length / 2, 9.5),
              {"west": "chain", "east": "chain"}, uv={"west": [6, 0, 3, v1], "east": [3, 0, 6, v1]},
              rot=rot, origin=(cx, cy, 8))
        # the cuff: four walls round the wrist
        wx, y0, y1, o, i = 8 + sx * wrist, -3, cuff_top, 1.75, 1.1
        p.box(g, f"cuff_{side}_n", (wx - o, y0, 8 - o), (wx + o, y1, 8 - i), "iron")
        p.box(g, f"cuff_{side}_s", (wx - o, y0, 8 + i), (wx + o, y1, 8 + o), "iron")
        p.box(g, f"cuff_{side}_w", (wx - o, y0, 8 - i), (wx - i, y1, 8 + i), "iron", skip=("north", "south"))
        p.box(g, f"cuff_{side}_e", (wx + i, y0, 8 - i), (wx + o, y1, 8 + i), "iron", skip=("north", "south"))
    return p


def meat_hook():
    """Chain fixture: a butcher's hook - an eye at the top, a long shank and a J turned up to a
    point - built flat, then turned 45 degrees so no side sees it edge-on."""
    p = Project("chain_fixture_meat_hook", {"iron": DARK_IRON})
    turn = dict(rot=("y", 45), origin=(8, 8, 8))
    # the eye it hangs by, reaching y 16 to meet the link above
    p.box("fixture", "eye_top", (7, 15, 7.5), (9, 16, 8.5), "iron", **turn)
    p.box("fixture", "eye_w", (6.5, 12.5, 7.5), (7.5, 15, 8.5), "iron", skip=("up",), **turn)
    p.box("fixture", "eye_e", (8.5, 12.5, 7.5), (9.5, 15, 8.5), "iron", skip=("up",), **turn)
    p.box("fixture", "shank", (7.5, 3, 7.5), (8.5, 12.5, 8.5), "iron", **turn)
    p.box("fixture", "eye_bottom", (6.5, 11.5, 7.5), (9.5, 12.5, 8.5), "iron", **turn)
    # the J
    p.box("fixture", "bend", (7.5, 2, 7.5), (11, 3, 8.5), "iron", **turn)
    p.box("fixture", "rise", (10, 3, 7.5), (11, 6, 8.5), "iron", skip=("down",), **turn)
    p.box("fixture", "point", (10.25, 6, 7.75), (10.75, 7.5, 8.25), "iron", skip=("down",), **turn)
    return p


def censer():
    """Chain fixture: a censer - a lidded iron bowl on a foot, with a band of smouldering incense
    showing under the lid. `ember` is swapped for the lit model. Dark iron like the other
    fixtures: exposed copper read as a clay pot, and gold as a church's brass thurible."""
    p = Project("chain_fixture_censer", {"metal": DARK_IRON, "chain": CHAIN,
                                         "ember": "minecraft:block/coal_block"})
    chain(p, "fixture", "chain", 8, 8, 10, 16)
    p.box("fixture", "knob", (7, 9, 7), (9, 10, 9), "metal")
    p.box("fixture", "lid_top", (6, 8, 6), (10, 9, 10), "metal")
    p.box("fixture", "lid", (5, 6.5, 5), (11, 8, 11), "metal")
    p.box("fixture", "ember", (5.5, 5.5, 5.5), (10.5, 6.5, 10.5), "ember", skip=("up", "down"))
    p.box("fixture", "bowl", (5, 2.5, 5), (11, 5.5, 11), "metal")
    p.box("fixture", "foot", (6, 1.5, 6), (10, 2.5, 10), "metal")
    return p


def hanging_oil_lamp():
    """Chain fixture: a terracotta oil lamp - a squat bowl with a spout at the front and a loop
    handle at the back - hung from a dark iron bail on a chain. `wick` is the candle sprite's wick,
    swapped for candle_lit's in the lit model; the flame is a particle at the spout's tip
    (HangingOilLampBlock.FLAME)."""
    p = Project("hanging_oil_lamp", {"clay": "minecraft:block/terracotta", "iron": DARK_IRON,
                                     "chain": CHAIN, "wick": "minecraft:block/candle"})
    # the bowl: a foot, a wide body, a narrower shoulder round the filling hole
    p.box("lamp", "foot", (6, 1, 6), (10, 2, 10), "clay")
    p.box("lamp", "body", (5, 2, 5), (11, 4, 11), "clay")
    p.box("lamp", "shoulder", (6, 4, 6), (10, 5, 10), "clay")
    # the spout, pinched to the front (south), and the loop handle at the back
    p.box("lamp", "spout", (7, 3, 11), (9, 4.5, 13.5), "clay", skip=("north",))
    p.box("lamp", "handle_top", (7.5, 4, 3), (8.5, 5, 6), "clay", skip=("south",))
    p.box("lamp", "handle_back", (7.5, 2.5, 3), (8.5, 4, 4), "clay", skip=("up", "south"))
    # the wick standing out of the spout's tip
    for n, angle in enumerate((45, -45)):
        p.box("lamp", f"wick_{n}", (7.5, 4.5, 12.5), (8.5, 5.5, 12.5), {"north": "wick", "south": "wick"},
              uv={"north": [0, 5, 1, 6], "south": [0, 5, 1, 6]}, rot=("y", angle), origin=(8, 4.5, 12.5))
    # the bail: two arms from the bowl's sides up to a bar, and the chain from the bar to the ceiling
    p.box("lamp", "bail_w", (4.5, 3, 7.5), (5, 8, 8.5), "iron")
    p.box("lamp", "bail_e", (11, 3, 7.5), (11.5, 8, 8.5), "iron")
    p.box("lamp", "bail_bar", (4.5, 8, 7.5), (11.5, 8.75, 8.5), "iron")
    chain(p, "lamp", "chain", 8, 8, 8.75, 16)
    return p


def fire_basket_log(p, group, name, frm, to, along):
    """A campfire log lying along `along` ("x" or "z"): bark down its length, the cut end at its
    ends. campfire_log's bark is rows 0-4, its end [0,4,4,8]."""
    a = "xz".index(along) * 2
    length = to[a] - frm[a]
    bark = [0, 0, length, 4]
    end = [0, 4, 4, 8]
    ends = ("east", "west") if along == "x" else ("north", "south")
    uv = {d: end if d in ends else bark for d in DIRS}
    # bark runs along u: on a log along z the top and bottom see it turned a quarter
    turned = {"up": 90, "down": 90} if along == "z" else {}
    p.box(group, name, frm, to, "log", uv=uv, face_rot=turned)


def fire_basket():
    """Chain fixture: a cresset - an open dark iron basket of burning logs, hung on four rods from
    an eye. The basket steps out from a 6px base through a lower hoop (8px) to the rim (10px), with
    bars between, so the fire shows through it. Groups: `cage` (iron), `fuel` (the logs, textured
    per state: campfire_log, or its lit/soul glow) and `flames` (two crossed planes of vanilla fire,
    only in the burning models)."""
    p = Project("fire_basket", {"iron": DARK_IRON, "log": "minecraft:block/campfire_log",
                                "fire": "minecraft:block/fire_0"})
    # the base, the lower hoop and the rim
    p.box("cage", "base", (5, 1, 5), (11, 2, 11), "iron")
    for name, lo, hi, y0, y1 in (("hoop", 4, 12, 4.5, 5.5), ("rim", 3, 13, 8, 9)):
        p.box("cage", f"{name}_n", (lo, y0, lo), (hi, y1, lo + 1), "iron")
        p.box("cage", f"{name}_s", (lo, y0, hi - 1), (hi, y1, hi), "iron")
        p.box("cage", f"{name}_w", (lo, y0, lo + 1), (lo + 1, y1, hi - 1), "iron", skip=("north", "south"))
        p.box("cage", f"{name}_e", (hi - 1, y0, lo + 1), (hi, y1, hi - 1), "iron", skip=("north", "south"))
    # bars: base to hoop, then hoop to rim, at the corners and the middle of each side. Each stands
    # half a pixel outside the part below it, so its underside shows from beneath: keep "down"
    for name, lo, hi, y0, y1 in (("low", 4.5, 11.5, 2, 4.5), ("high", 3.5, 12.5, 5.5, 8)):
        for n, (x, z) in enumerate(((lo, lo), (8, lo), (hi, lo), (lo, 8), (hi, 8), (lo, hi), (8, hi), (hi, hi))):
            p.box("cage", f"bar_{name}_{n}", (x - 0.5, y0, z - 0.5), (x + 0.5, y1, z + 0.5), "iron",
                  skip=("up",))
    # prongs standing up from the rim's corners
    for n, (x, z) in enumerate(((3, 3), (12, 3), (3, 12), (12, 12))):
        p.box("cage", f"prong_{n}", (x, 9, z), (x + 1, 10.5, z + 1), "iron", skip=("down",))
    # four rods from the middle of each side of the rim up to the eye, leaning in at 45 degrees
    # (the bone chandelier's rib signs: x+ leans a north rod south, z- leans a west rod east)
    rod = 6.4
    for n, (axis, angle, (x, z)) in enumerate((("x", 45, (8, 3.5)), ("x", -45, (8, 12.5)),
                                                ("z", -45, (3.5, 8)), ("z", 45, (12.5, 8)))):
        p.box("cage", f"rod_{n}", (x - 0.5, 9, z - 0.5), (x + 0.5, 9 + rod, z + 0.5), "iron",
              rot=(axis, angle), origin=(x, 9, z))
    iron_ring(p, "cage", "eye", (8, 14.5, 8), 3, "xy", bar=0.75, depth=1)
    # the logs: two along x on the base, two along z across them
    fire_basket_log(p, "fuel", "log_0", (5, 2, 5), (11, 4.5, 7.5), "x")
    fire_basket_log(p, "fuel", "log_1", (5, 2, 8.5), (11, 4.5, 11), "x")
    fire_basket_log(p, "fuel", "log_2", (5.5, 4.5, 5), (8, 7, 11), "z")
    fire_basket_log(p, "fuel", "log_3", (8.5, 4.5, 5), (11, 7, 11), "z")
    # the flames: vanilla fire on two crossed planes, as the campfire draws it
    p.box("flames", "fire_a", (3.5, 4.5, 8), (12.5, 14, 8), {"north": "fire", "south": "fire"},
          uv={"north": [0, 0, 16, 16], "south": [0, 0, 16, 16]}, rot=("y", 45), origin=(8, 8, 8))
    p.box("flames", "fire_b", (8, 4.5, 3.5), (8, 14, 12.5), {"west": "fire", "east": "fire"},
          uv={"west": [0, 0, 16, 16], "east": [0, 0, 16, 16]}, rot=("y", 45), origin=(8, 8, 8))
    return p


def rubble_scatter():
    """Loose chips of stone strewn over a floor, in four stages that each add to the last:
    RubbleScatterBlock's CHIPS, groups chips_1..chips_4, one model per stage. Small boxes of the mod's
    Rubble texture, a few turned a little, none higher than 2px. Each stage puts one chip in each
    quarter of the block, so even the first, four chips, is spread across the floor rather than
    heaped in one corner. Laid out from a fixed seed, so a --force regenerates the same scatter;
    the blockstate turns it a random quarter per block, so a run of them does not repeat."""
    import random
    rnd = random.Random(21)
    p = Project("rubble_scatter", {"rubble": "dungeonblocks:block/rubble"})
    taken = []
    for stage in range(1, 5):
        for qx, qz in ((0, 0), (8, 0), (0, 8), (8, 8)):
            while True:
                w, d = rnd.choice((1, 1.5, 2, 2, 2.5, 3)), rnd.choice((1, 1.5, 2, 2, 2.5))
                h = rnd.choice((1, 1, 1.5, 2)) if max(w, d) >= 2 else 1
                turn = rnd.choice((None, None, 22.5, -22.5, 45))
                # anywhere in this quarter, the block's outer pixel kept clear
                x = rnd.uniform(max(1, qx + 0.5), min(15, qx + 7.5) - w)
                z = rnd.uniform(max(1, qz + 0.5), min(15, qz + 7.5) - d)
                x, z = round(x * 2) / 2, round(z * 2) / 2
                # a turned chip can reach its diagonal either way, so it is spaced by that
                reach = (w + d) * 0.7072 if turn else None
                ew, ed = (reach, reach) if turn else (w, d)
                # keep the chips apart, so each reads as a stone rather than as one lump
                if not any(abs((x + w / 2) - cx) < (ew + cw) / 2 + 0.5 and abs((z + d / 2) - cz) < (ed + cd) / 2 + 0.5
                           for cx, cz, cw, cd in taken):
                    break
            taken.append((x + w / 2, z + d / 2, ew, ed))
            p.box(f"chips_{stage}", f"chip_{len(taken)}", (x, 0, z), (x + w, h, z + d), "rubble", skip=("down",),
                  rot=("y", turn) if turn else None)
    return p


def pedestal():
    """A stone pedestal to show one thing on: a stepped base, a square shaft, a stepped cap and a
    broad top. PedestalRenderer floats the item over the top, at 17.5px. Polished andesite, the
    mod's trim stone."""
    p = Project("pedestal", {"stone": "minecraft:block/polished_andesite"})
    p.box("pedestal", "base", (2, 0, 2), (14, 2, 14), "stone")
    p.box("pedestal", "base_step", (3, 2, 3), (13, 3, 13), "stone", skip=("down",))
    p.box("pedestal", "shaft", (5, 3, 5), (11, 12, 11), "stone", skip=("down", "up"))
    p.box("pedestal", "cap_step", (3, 12, 3), (13, 13, 13), "stone", skip=("up",))
    p.box("pedestal", "top", (2, 13, 2), (14, 15, 14), "stone")
    return p


# ---------------------------------------------------------------------------------------------
# torture devices: the pillory and the rack, empty and with a skeleton in them
# ---------------------------------------------------------------------------------------------

# vanilla's skeleton mob texture (64x32, on the block atlas via atlases/blocks.json, as the gibbet
# has it) and its boxes as (u, v, width, height, depth) in the mob's own layout
SKELETON = "minecraft:entity/skeleton/skeleton"
MOB_HEAD, MOB_BODY = (0, 0, 8, 8, 8), (16, 16, 8, 12, 4)
MOB_ARM, MOB_LEG = (40, 16, 2, 12, 2), (0, 16, 2, 12, 2)
DARK_OAK = {"wood": "minecraft:block/dark_oak_planks", "log": "minecraft:block/dark_oak_log"}


def mob_part(p, group, name, frm, to, part, rows=None, lie=None, rot=None, origin=None, skip=()):
    """A box skinned from one of a mob texture's boxes, as the mob model skins it - squashed to
    whatever size the box is. `rows` (r0, r1) takes only those rows of its length, top down, for a
    limb split between two blocks. Standing, its front is north. `lie`: lying face up, its top
    toward "north" or "south" - the front on the up face, the back on the down, the top and bottom
    at the ends."""
    u, v, w, h, d = part
    r0, r1 = rows or (0, h)
    top, bottom = [u + d, v, u + d + w, v + d], [u + d + w, v, u + d + 2 * w, v + d]

    def side(a, b):
        return [a, v + d + r0, b, v + d + r1]

    front, back = side(u + d, u + d + w), side(u + 2 * d + w, u + 2 * d + 2 * w)
    right, left = side(u, u + d), side(u + d + w, u + 2 * d + w)
    face_rot = None
    if lie is None:
        uv = {"north": front, "east": right, "south": back, "west": left, "up": top, "down": bottom}
    elif lie == "north":
        uv = {"up": front, "down": back, "north": top, "south": bottom, "east": right, "west": left}
        face_rot = {"east": 90, "west": 270}
    else:
        def flip(r):
            return [r[0], r[3], r[2], r[1]]
        uv = {"up": flip(front), "down": flip(back), "south": top, "north": bottom, "east": right, "west": left}
        face_rot = {"east": 270, "west": 90}
    p.box(group, name, frm, to, "skeleton", uv=uv, rot=rot, origin=origin, skip=skip, face_rot=face_rot)


def spine(p, group, frm, to):
    """A solid length of spine for a skeleton's waist. The mob texture's waist (body rows 6-9) is
    see-through front and sides, its spine drawn on the back face alone: the mob renderer draws
    both sides of every face, so there the spine shows through, but a block model culls back faces
    and the ribs float over the pelvis. Every face takes the back face's spine pixels."""
    p.box(group, "spine", frm, to, "skeleton", uv={d: [35, 27, 37, 30] for d in DIRS})


def pillory(half):
    """A pillory, two blocks tall, authored facing north: a dark oak post each side, a crossbeam
    on top and a board held between them, split along a neck hole and two wrist holes. The top
    half of the board (group board_upper) is what opens - the converter lifts it 3px. Group
    skeleton is a prisoner left in it: standing behind the board, arms out through the wrist holes
    and the skull through the neck hole, hung forward over the board."""
    p = Project(f"pillory_{half}", {**DARK_OAK, "skeleton": SKELETON})
    if half == "lower":
        for x in (0, 14):
            p.box("frame", "post", (x, 0, 9), (x + 2, 16, 11), "log", skip=("up",))
            # a foot either side of the post, which it stands in
            p.box("frame", "foot", (max(0, x - 1), 0, 6), (min(16, x + 3), 2, 9), "log")
            p.box("frame", "foot", (max(0, x - 1), 0, 11), (min(16, x + 3), 2, 14), "log")
        for x in (5, 9):
            mob_part(p, "skeleton", "leg", (x, 0, 12), (x + 2, 12, 14), MOB_LEG)
        mob_part(p, "skeleton", "body", (4, 12, 11), (12, 16, 15), MOB_BODY, rows=(8, 12), skip=("up",))
        # the waist's spine, clear of the body's back face so the two do not fight
        spine(p, "skeleton", (7, 13, 12.5), (9, 16, 14.5))
        return p
    for x in (0, 14):
        p.box("frame", "post", (x, 0, 9), (x + 2, 14, 11), "log", skip=("up", "down"))
    p.box("frame", "crossbeam", (0, 14, 8), (16, 16, 12), "log")
    # the board, 2px thick between the posts. Holes: the neck x 6-10, y 6-10; the wrists x 2-4 and
    # 12-14, y 7-9 - each split along y 8, where the halves meet
    for (x0, y0, x1, y1) in ((2, 5, 14, 6), (2, 6, 4, 7), (4, 6, 6, 8), (10, 6, 12, 8), (12, 6, 14, 7)):
        p.box("board_lower", "board", (x0, y0, 9), (x1, y1, 11), "wood")
    for (x0, y0, x1, y1) in ((2, 10, 14, 11), (2, 9, 4, 10), (4, 8, 6, 10), (10, 8, 12, 10), (12, 9, 14, 10)):
        p.box("board_upper", "board", (x0, y0, 9), (x1, y1, 11), "wood")
    mob_part(p, "skeleton", "body", (4, 0, 11), (12, 8, 15), MOB_BODY, rows=(0, 8), skip=("down",))
    spine(p, "skeleton", (7, 0, 12.5), (9, 2, 14.5))
    for x in (2, 12):
        # held straight out through the wrist holes, the hands just clear of the board
        mob_part(p, "skeleton", "arm", (x, 7, 7), (x + 2, 9, 15), MOB_ARM, lie="south")
    # the skull on the far side of the board, 6px deep so that hung forward it stays in the block
    mob_part(p, "skeleton", "head", (4, 8, 3), (12, 16, 9), MOB_HEAD, rot=("x", -22.5), origin=(8, 8, 9))
    return p


def torture_rack(part):
    """A rack, three blocks long (head, middle, foot), authored with its head to the north: a dark
    oak frame on four legs, a bed of planks, and a roller across each end on cheeks above the rails.
    The head roller has the crank. Three blocks because the prisoner is a skeleton at the mob's own
    size - an 8px skull, 12px ribs and 12px legs, its arms (10px) stretched over its head; in two
    blocks it had to be squashed and read as nothing. It lies face up, its neck on the head/middle
    join. Tension stages 0-2 are groups the converter switches: crank_<n> (turned 22.5 degrees a
    notch) and ropes_<n> (ropes and iron cuffs, shorter each notch). Groups skeleton (skull and
    ribs, which stay put) and arms / legs, which the converter pulls 1px toward the rollers each
    notch - at full tension they come away from the shoulders and hips."""
    p = Project(f"torture_rack_{part}", {**DARK_OAK, "iron": DARK_IRON, "rope": "minecraft:block/hay_block_side",
                                         "skeleton": SKELETON})
    head, foot = part == "head", part == "foot"
    rails = (1, 16) if head else (0, 15) if foot else (0, 16)   # open at the joins
    bed = (4, 16) if head else (0, 11) if foot else (0, 16)
    for x in (1, 13):
        p.box("frame", "rail", (x, 7, rails[0]), (x + 2, 10, rails[1]), "wood")
    p.box("frame", "bed", (3, 9, bed[0]), (13, 10, bed[1]), "wood", skip=("down",))
    if head or foot:
        roller = (1, 4) if head else (11, 14)
        leg = (2, 4) if head else (12, 14)
        for x in (1, 13):
            p.box("frame", "leg", (x, 0, leg[0]), (x + 2, 7, leg[1]), "wood")
            p.box("frame", "cheek", (x, 10, roller[0]), (x + 2, 13, roller[1]), "wood")
        p.box("frame", "roller", (3, 10, roller[0]), (13, 13, roller[1]), "log")
    if head:
        p.box("frame", "axle", (15, 11, 2), (16, 12, 3), "iron")
        for n, angle in enumerate((None, 22.5, 45)):
            turn = dict(rot=("x", angle), origin=(15.5, 11.5, 2.5)) if angle else {}
            p.box(f"crank_{n}", "spoke", (15, 9, 2), (16, 14, 3), "iron", **turn)
            p.box(f"crank_{n}", "spoke", (15, 11, 0), (16, 12, 5), "iron", **turn)
    # ropes from the roller to a cuff at each wrist (head) or ankle (foot), one set per notch
    if head or foot:
        for n in range(3):
            for x in ((2, 12) if head else (5, 9)):
                if head:
                    end = 6 - n                            # the wrist, drawn toward the roller
                    rope, cuff = (4, end), (end, end + 1)
                else:
                    end = 8 + n                            # the ankle
                    rope, cuff = (end, 11), (end - 1, end)
                if rope[1] > rope[0]:
                    p.box(f"ropes_{n}", "rope", (x + 0.5, 10.5, rope[0]), (x + 1.5, 11.5, rope[1]), "rope")
                p.box(f"ropes_{n}", "cuff", (x - 0.25, 10, cuff[0]), (x + 2.25, 12.25, cuff[1]), "iron")
    if head:
        mob_part(p, "skeleton", "head", (4, 10, 8), (12, 18, 16), MOB_HEAD, lie="north")
        for x in (2, 12):
            mob_part(p, "arms", "arm", (x, 10, 6), (x + 2, 12, 16), MOB_ARM, lie="south")
    elif foot:
        for x in (5, 9):
            mob_part(p, "legs", "leg", (x, 10, 0), (x + 2, 12, 8), MOB_LEG, rows=(4, 12), lie="north",
                     skip=("north",))
    else:
        mob_part(p, "skeleton", "body", (4, 10, 0), (12, 14, 12), MOB_BODY, lie="north")
        spine(p, "skeleton", (7, 10.5, 6), (9, 12.5, 10))
        for x in (5, 9):
            mob_part(p, "legs", "leg", (x, 10, 12), (x + 2, 12, 16), MOB_LEG, rows=(0, 4), lie="north",
                     skip=("south",))
    return p


def dark_iron_ladder():
    """A dark iron ladder, authored facing north as vanilla's ladder model is: its wall is the south
    face, and everything lies in vanilla's ladder shape, z 13-16, so it climbs and sits exactly as
    one. Two 1px rails stand 2px off the wall, each held to it at mid-height by a bracket on a
    riveted plate; 1px rungs cross between them every 4px, on vanilla's rung spacing, so a stack
    tiles from block to block."""
    p = Project("dark_iron_ladder", {"iron": DARK_IRON})
    for x in (2, 13):
        p.box("ladder", "rail", (x, 0, 13), (x + 1, 16, 14), "iron")
        p.box("ladder", "bracket", (x, 7, 14), (x + 1, 8, 15), "iron", skip=("north", "south"))
        p.box("ladder", "plate", (x - 1, 6, 15), (x + 2, 9, 16), "iron")
    for y in (2, 6, 10, 14):
        p.box("ladder", "rung", (3, y, 13), (13, y + 1, 14), "iron", skip=("east", "west"))
    return p


ALTAR_TEX = {"body": "minecraft:block/polished_deepslate", "top": "minecraft:block/polished_deepslate",
             "panel": "minecraft:block/chiseled_deepslate"}


def altar(part):
    """An altar three blocks wide (left, middle, right as seen from in front), authored facing north:
    its front, the side a congregation sees, is the north face, so the viewer's left is east and the
    left part's open end is at x=16. A plinth, an inset body, a moulding and a top slab that
    overhangs the body all round; a carved panel on the middle's front and a pilaster at each outer
    front corner. The top is a whole 16x16 at every part, so candles stand on it. The parts only
    differ at their ends; the joins (west of left, east of right, both of middle) are left open.
    Texture keys body / top / panel are templates: datagen gives each material its own."""
    p = Project(f"altar_{part}", ALTAR_TEX)
    left, right = part == "left", part == "right"
    x0 = lambda inset: inset if right else 0          # the west end: open unless this is the right part
    x1 = lambda inset: 16 - inset if left else 16     # the east end: open unless this is the left part
    joins = (("west",) if not right else ()) + (("east",) if not left else ())
    p.box("altar", "plinth", (x0(1), 0, 1), (x1(1), 2, 15), "body", skip=joins)
    p.box("altar", "body", (x0(2), 2, 3), (x1(2), 12, 13), "body", skip=joins + ("down", "up"))
    p.box("altar", "moulding", (x0(1), 12, 2), (x1(1), 13, 14), "body", skip=joins + ("up",))
    p.box("altar", "top", (0, 13, 0), (16, 16, 16), "top", skip=joins)
    if part == "middle":
        p.box("altar", "panel", (3, 4, 2), (13, 10, 3), {"north": "panel", "east": "body", "west": "body",
                                                         "up": "body", "down": "body"})
    else:
        x = (2, 5) if right else (11, 14)
        p.box("altar", "pilaster", (x[0], 2, 2), (x[1], 12, 3), "body", skip=("down", "up", "south"))
    return p


def offering_bowl():
    """A bowl on a short foot (oxidized copper as shipped, so it reads apart from the stone it sits on), for an altar or the floor before it: 8px across and 6 tall. Its
    contents are groups the converter switches: nothing, `blood` (a still surface just under the
    rim) or `soul_fire` (a bed of soul soil with two crossed planes of vanilla's soul fire). The soul
    fire texture is an animation strip, 16 wide and 512 tall, and the project's UV space is the
    whole strip, so its planes take UV [0, 0, 16, 512]: that converts to 0-16, one frame, which is
    what the game animates. (Blockbench shows the strip squashed; the game does not.) Texture key
    `stone` is a template: datagen gives each material its own."""
    p = Project("offering_bowl", {"stone": "minecraft:block/oxidized_copper", "blood": "dungeonblocks:block/blood_pool",
                                  "soil": "minecraft:block/soul_soil", "fire": "minecraft:block/soul_fire_0"})
    p.box("bowl", "foot", (6, 0, 6), (10, 2, 10), "stone", skip=("up",))
    p.box("bowl", "base", (4, 2, 4), (12, 3, 12), "stone")
    p.box("bowl", "wall_north", (4, 3, 4), (12, 6, 5), "stone", skip=("down",))
    p.box("bowl", "wall_south", (4, 3, 11), (12, 6, 12), "stone", skip=("down",))
    p.box("bowl", "wall_west", (4, 3, 5), (5, 6, 11), "stone", skip=("down", "north", "south"))
    p.box("bowl", "wall_east", (11, 3, 5), (12, 6, 11), "stone", skip=("down", "north", "south"))
    p.box("blood", "surface", (5, 3, 5), (11, 5, 11), {"up": "blood"})
    p.box("soul_fire", "bed", (5, 3, 5), (11, 4, 11), {"up": "soil"})
    strip = {"north": [0, 0, 16, 512], "south": [0, 0, 16, 512]}
    for n in (0, 1):
        p.box("soul_fire", f"flame_{n}", (4, 4, 8), (12, 12, 8), {"north": "fire", "south": "fire"}, uv=strip,
              rot=("y", 45 if n == 0 else -45), origin=(8, 8, 8))
    return p


PROJECTS = {
    "offering_bowl": offering_bowl,
    "altar_left": lambda: altar("left"),
    "altar_middle": lambda: altar("middle"),
    "altar_right": lambda: altar("right"),
    "catacomb_niche": catacomb_niche,
    "catacomb_niche_soul_lamp": catacomb_niche_soul_lamp,
    "pedestal": pedestal,
    "rubble_scatter": rubble_scatter,
    "bone_pile": bone_pile,
    "skull_pile": skull_pile,
    "skull_pike_lower": lambda: skull_pike("lower"),
    "skull_pike_upper": lambda: skull_pike("upper"),
    "zombie_head_pike_upper": lambda: skull_pike("upper", "minecraft:entity/zombie/zombie", "zombie_head_pike"),
    "bloody_steve_head_pike_upper": lambda: skull_pike("upper", "dungeonblocks:block/bloody_steve_head",
                                                       "bloody_steve_head_pike"),
    "chandelier": chandelier,
    "bone_chandelier": bone_chandelier,
    "medium_bone_chandelier": medium_bone_chandelier,
    "large_bone_chandelier": large_bone_chandelier,
    "medium_chandelier": medium_chandelier,
    "large_chandelier": large_chandelier,
    "shelf": shelf,
    "skull_candle": skull_candle,
    "large_candle": large_candle,
    "huge_candle_lower": lambda: huge_candle("lower"),
    "huge_candle_upper": lambda: huge_candle("upper"),
    "candle_cluster": candle_cluster,
    "chain_fixture_manacles": manacles,
    "chain_fixture_meat_hook": meat_hook,
    "skeleton_remains_shackles": skeleton_remains_shackles,
    "chain_fixture_censer": censer,
    "fire_basket": fire_basket,
    "hanging_oil_lamp": hanging_oil_lamp,
    "pillory_lower": lambda: pillory("lower"),
    "pillory_upper": lambda: pillory("upper"),
    "torture_rack_head": lambda: torture_rack("head"),
    "torture_rack_middle": lambda: torture_rack("middle"),
    "torture_rack_foot": lambda: torture_rack("foot"),
    "dark_iron_ladder": dark_iron_ladder,
}


def main(argv):
    if "--list" in argv:
        print("\n".join(PROJECTS))
        return
    force = "--force" in argv
    names = [a for a in argv if not a.startswith("--")] or list(PROJECTS)
    for name in names:
        if name not in PROJECTS:
            raise SystemExit(f"no project '{name}' - see --list")
        path = OUT + name + ".bbmodel"
        if os.path.exists(path) and not force:
            print(f"{path}: exists, left alone (it may hold Blockbench edits; --force to regenerate)")
            continue
        with open(path, "w", newline="\n") as fh:
            json.dump(PROJECTS[name]().build(), fh, indent=1)
        print(f"{path}: written")


if __name__ == "__main__":
    main(sys.argv[1:])
