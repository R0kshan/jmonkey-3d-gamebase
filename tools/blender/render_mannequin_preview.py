"""Renders each mannequin animation as a strip of frames into mannequin.png in the current
directory.

Run from the repository root after generate_mannequin.py, with python3 (bpy and Pillow
installed). It imports the exported .glb, so the sheet shows what the game will load. Climbing
clips are drawn from the side against their ledge or wall, and the climb up moves along the
game's climb path, so hands and feet can be seen touching what they hold.
"""

import sys
import tempfile
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

import bpy
from mathutils import Vector
from PIL import Image, ImageDraw, ImageFont

from mannequin_animations import CLIMB_WALL, HANDS_ABOVE_FEET, LEDGE_WALL, climb_origin

MODEL = Path("src/main/resources/assets/Models/Mannequin/Mannequin.glb")
SHEET = Path("mannequin.png")
FRAMES_PER_ROW = 6
CELL = 260
LABEL_WIDTH = 150
FRONT = Vector((1.0, -1.4, 0.35))
SIDE = Vector((1.0, 0.25, 0.15))
LEDGE_CLIPS = ("Hang", "Shimmy", "ClimbUp")
WALL_CLIPS = ("ClimbWallIdle", "ClimbWallUp", "ClimbWallDown")


def wall(name, depth_from, top):
    bpy.ops.mesh.primitive_cube_add(size=1)
    block = bpy.context.active_object
    block.name = name
    block.scale = (1.6, 0.6, top)
    block.location = (0, -depth_from - 0.3, top / 2)
    block.hide_render = True
    return block


def setup_scene():
    bpy.ops.wm.read_factory_settings(use_empty=True)
    bpy.ops.import_scene.gltf(filepath=str(MODEL))
    rig = next(obj for obj in bpy.data.objects if obj.type == "ARMATURE")
    bpy.ops.object.camera_add()
    camera = bpy.context.active_object
    camera.data.type = "ORTHO"
    scene = bpy.context.scene
    scene.camera = camera
    scene.render.engine = "BLENDER_WORKBENCH"
    scene.display.shading.light = "STUDIO"
    scene.display.shading.color_type = "TEXTURE"
    scene.render.film_transparent = True
    scene.render.resolution_x = scene.render.resolution_y = CELL
    walls = {"ledge": wall("Ledge", LEDGE_WALL, HANDS_ABOVE_FEET),
             "wall": wall("Wall", CLIMB_WALL, 3.5)}
    return rig, scene, camera, walls


def aim(camera, direction, target, size):
    camera.location = target + direction.normalized() * 8
    camera.rotation_euler = (-direction).to_track_quat("-Z", "Y").to_euler()
    camera.data.ortho_scale = size


def frame_setup(name, rig, camera, walls, progress):
    for block in walls.values():
        block.hide_render = True
    rig.location = (0, 0, 0)
    if name in LEDGE_CLIPS:
        walls["ledge"].hide_render = False
        if name == "ClimbUp":
            rig.location = climb_origin(progress)
        aim(camera, SIDE, Vector((0, -0.4, 1.6)), 3.6)
    elif name in WALL_CLIPS:
        walls["wall"].hide_render = False
        aim(camera, SIDE, Vector((0, -0.2, 1.0)), 2.6)
    else:
        aim(camera, FRONT, Vector((0, 0, 0.85)), 2.3)


def render_strip(rig, scene, camera, walls, action, out_dir):
    rig.animation_data.action = action
    start, end = (int(frame) for frame in action.frame_range)
    name = action.name.split("_")[0]
    paths = []
    for index in range(FRAMES_PER_ROW):
        progress = index / (FRAMES_PER_ROW - 1 if name == "ClimbUp" else FRAMES_PER_ROW)
        scene.frame_set(start + round((end - start) * progress))
        frame_setup(name, rig, camera, walls, progress)
        scene.render.filepath = str(out_dir / f"{name}_{index}.png")
        bpy.ops.render.render(write_still=True)
        paths.append(Path(scene.render.filepath))
    return paths


def main():
    rig, scene, camera, walls = setup_scene()
    out_dir = Path(tempfile.mkdtemp(prefix="mannequin-"))
    actions = sorted(bpy.data.actions, key=lambda action: action.name)
    strips = {action.name.split("_")[0]: render_strip(rig, scene, camera, walls, action, out_dir)
              for action in actions}
    sheet = Image.new("RGB", (LABEL_WIDTH + FRAMES_PER_ROW * CELL, len(strips) * CELL),
                      (236, 238, 240))
    draw = ImageDraw.Draw(sheet)
    try:
        font = ImageFont.truetype("DejaVuSans.ttf", 24)
    except OSError:
        font = ImageFont.load_default()
    for row, (name, paths) in enumerate(strips.items()):
        draw.text((12, row * CELL + CELL / 2 - 12), name, fill=(60, 60, 60), font=font)
        for column, path in enumerate(paths):
            frame = Image.open(path).convert("RGBA")
            sheet.paste(frame, (LABEL_WIDTH + column * CELL, row * CELL), frame)
    sheet.save(SHEET)
    print(f"Wrote {SHEET} with {len(strips)} animations")


if __name__ == "__main__":
    main()
