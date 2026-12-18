"""Renders the mannequin into preview sheets under tools/blender/previews.

Run from the repository root after generate_mannequin.py:
    blender -b -P tools/blender/render_mannequin_preview.py

It imports the exported .glb and needs Pillow, so the sheets show what the game loads. Two
sheets come out: a turnaround of the idle pose from four angles, for the shape and the
colours, and a strip of frames per animation, for the motion.
"""

import math
import tempfile
from pathlib import Path

import bpy
from mathutils import Matrix, Vector
from PIL import Image, ImageDraw, ImageFont

MODEL = Path("src/main/resources/assets/Models/Mannequin/Mannequin.glb")
PREVIEWS = Path("tools/blender/previews")
TURNAROUND = PREVIEWS / "mannequin_turnaround.png"
ANIMATIONS = PREVIEWS / "mannequin_animations.png"
VIEWS = (("Front", 0.0), ("Three quarter", 35.0), ("Side", 90.0), ("Back", 180.0))
STRIPE_ANGLE = 35.0
CELL = 260
LABEL_WIDTH = 150
FRAMES_PER_ROW = 6
ORTHO_SCALE = 2.0
TARGET_HEIGHT = 0.9
KEY_LEVEL = 3.0
FILL_LEVEL = 1.0
RIM_LEVEL = 2.0
WORLD_LEVEL = 0.25


def reset():
    bpy.ops.wm.read_factory_settings(use_empty=True)
    bpy.ops.import_scene.gltf(filepath=str(MODEL))
    return next(obj for obj in bpy.data.objects if obj.type == "ARMATURE")


def light(kind, name, level, direction):
    data = bpy.data.lights.new(name, kind)
    data.energy = level
    obj = bpy.data.objects.new(name, data)
    obj.rotation_euler = Vector(direction).to_track_quat("-Z", "Y").to_euler()
    bpy.context.scene.collection.objects.link(obj)
    return obj


def lighting():
    scene = bpy.context.scene
    scene.render.engine = "BLENDER_EEVEE"
    scene.world = bpy.data.worlds.new("World")
    scene.world.use_nodes = True
    background = scene.world.node_tree.nodes["Background"]
    background.inputs[0].default_value = (0.5, 0.55, 0.65, 1.0)
    background.inputs[1].default_value = WORLD_LEVEL
    light("SUN", "Key", KEY_LEVEL, (-0.6, -0.8, -1.0))
    light("SUN", "Fill", FILL_LEVEL, (0.9, -0.3, -0.5))
    light("SUN", "Rim", RIM_LEVEL, (0.2, 1.0, -0.4))
    scene.render.film_transparent = True
    scene.render.resolution_x = scene.render.resolution_y = CELL


def camera(angle, height=TARGET_HEIGHT, distance=6.0):
    direction = Matrix.Rotation(math.radians(angle), 4, "Z") @ Vector((0.0, -1.0, 0.18))
    bpy.ops.object.camera_add(location=Vector((0, 0, height)) + direction * distance)
    view = bpy.context.active_object
    view.rotation_euler = (-direction).to_track_quat("-Z", "Y").to_euler()
    view.data.type = "ORTHO"
    view.data.ortho_scale = ORTHO_SCALE
    bpy.context.scene.camera = view
    return view


def render(path):
    bpy.context.scene.render.filepath = str(path)
    bpy.ops.render.render(write_still=True)
    return Path(bpy.context.scene.render.filepath)


def sheet(rows, name):
    image = Image.new("RGB", (LABEL_WIDTH + FRAMES_PER_ROW * CELL, len(rows) * CELL),
                      (236, 238, 240))
    draw = ImageDraw.Draw(image)
    try:
        font = ImageFont.truetype("DejaVuSans.ttf", 22)
    except OSError:
        font = ImageFont.load_default()
    for row, (label, paths) in enumerate(rows):
        draw.text((12, row * CELL + CELL / 2 - 12), label, fill=(60, 60, 60), font=font)
        for column, path in enumerate(paths):
            frame = Image.open(path).convert("RGBA")
            image.paste(frame, (LABEL_WIDTH + column * CELL, row * CELL), frame)
    image.save(name, optimize=True)
    print(f"Wrote {name}")


def turnaround(rig, out_dir):
    rig.animation_data.action = bpy.data.actions["Idle"]
    bpy.context.scene.frame_set(0)
    rows = []
    for name, angle in VIEWS:
        camera(angle)
        rows.append((name, [render(out_dir / f"turn_{name}.png")]))
    sheet(rows, TURNAROUND)


def animations(rig, out_dir):
    rows = []
    for action in sorted(bpy.data.actions, key=lambda item: item.name):
        rig.animation_data.action = action
        start, end = (int(frame) for frame in action.frame_range)
        paths = []
        camera(STRIPE_ANGLE)
        for index in range(FRAMES_PER_ROW):
            bpy.context.scene.frame_set(start + round((end - start) * index / FRAMES_PER_ROW))
            paths.append(render(out_dir / f"{action.name}_{index}.png"))
        rows.append((action.name.split("_")[0], paths))
    sheet(rows, ANIMATIONS)


def main():
    rig = reset()
    lighting()
    PREVIEWS.mkdir(parents=True, exist_ok=True)
    out_dir = Path(tempfile.mkdtemp(prefix="mannequin-"))
    turnaround(rig, out_dir)
    animations(rig, out_dir)


if __name__ == "__main__":
    main()