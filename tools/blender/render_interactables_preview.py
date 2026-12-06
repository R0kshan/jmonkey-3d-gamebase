"""Renders a 3/4 view of each interactable and tiles them, labelled, into
docs/images/interactables.png.

Run from the repository root after generate_interactables.py, with python3 (bpy and Pillow
installed). Each thumbnail is framed on its own interactable, so sizes are not comparable
between thumbnails; see docs/INTERACTABLES.md for real dimensions.
"""
import math
import tempfile
from pathlib import Path
import bpy
from mathutils import Vector
from PIL import Image, ImageDraw, ImageFont

INTERACTABLES = sorted(Path("src/main/resources/assets/Models/Interactables").glob("*.glb"))
THUMB, COLS, LABEL_H = 320, 6, 34
out_dir = Path(tempfile.mkdtemp(prefix="interactable-thumbs-"))

for path in INTERACTABLES:
    bpy.ops.wm.read_factory_settings(use_empty=True)
    bpy.ops.import_scene.gltf(filepath=str(path))
    meshes = [o for o in bpy.data.objects if o.type == "MESH"]
    corners = [o.matrix_world @ Vector(c) for o in meshes for c in o.bound_box]
    lo = Vector(tuple(min(c[i] for c in corners) for i in range(3)))
    hi = Vector(tuple(max(c[i] for c in corners) for i in range(3)))
    centre, size = (lo + hi) / 2, max(hi - lo)
    direction = Vector((1.0, -1.3, 0.9)).normalized()
    bpy.ops.object.camera_add(location=centre + direction * size * 4)
    cam = bpy.context.active_object
    cam.rotation_euler = (-direction).to_track_quat("-Z", "Y").to_euler()
    cam.data.type = "ORTHO"; cam.data.ortho_scale = size * 1.8
    s = bpy.context.scene; s.camera = cam
    s.render.engine = "BLENDER_WORKBENCH"
    s.display.shading.light = "STUDIO"; s.display.shading.color_type = "MATERIAL"
    s.display.shading.show_cavity = True
    s.render.film_transparent = True
    s.render.resolution_x = s.render.resolution_y = THUMB
    s.render.filepath = str(out_dir / f"{path.stem}.png")
    bpy.ops.render.render(write_still=True)

rows = math.ceil(len(INTERACTABLES) / COLS)
sheet = Image.new("RGB", (COLS * THUMB, rows * (THUMB + LABEL_H)), (236, 238, 240))
draw = ImageDraw.Draw(sheet)
try:
    font = ImageFont.truetype("DejaVuSans.ttf", 22)
except OSError:
    font = ImageFont.load_default()
for i, path in enumerate(INTERACTABLES):
    x, y = (i % COLS) * THUMB, (i // COLS) * (THUMB + LABEL_H)
    thumb = Image.open(out_dir / f"{path.stem}.png").convert("RGBA")
    sheet.paste(thumb, (x, y), thumb)
    w = draw.textlength(path.stem, font=font)
    draw.text((x + (THUMB - w) / 2, y + THUMB), path.stem, fill=(60, 60, 60), font=font)
sheet.save("docs/images/interactables.png", optimize=True)
