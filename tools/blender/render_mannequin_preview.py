"""Renders each mannequin animation as a strip of frames into docs/images/mannequin.png.

Run from the repository root after generate_mannequin.py, with python3 (bpy and Pillow
installed). It imports the exported .glb, so the sheet shows what the game will load.
"""

import tempfile
from pathlib import Path

import bpy
from mathutils import Vector
from PIL import Image, ImageDraw, ImageFont

MODEL = Path("src/main/resources/assets/Models/Mannequin/Mannequin.glb")
SHEET = Path("docs/images/mannequin.png")
FRAMES_PER_ROW = 6
CELL = 220
LABEL_WIDTH = 130


def setup_scene():
    """Imports the mannequin and points an orthographic camera at it from the front-left."""
    bpy.ops.wm.read_factory_settings(use_empty=True)
    bpy.ops.import_scene.gltf(filepath=str(MODEL))
    rig = next(obj for obj in bpy.data.objects if obj.type == "ARMATURE")
    # Character faces -Y: look from its front-left so legs and arms both show
    direction = Vector((1.0, -1.4, 0.35)).normalized()
    target = Vector((0, 0, 0.85))
    bpy.ops.object.camera_add(location=target + direction * 6)
    camera = bpy.context.active_object
    camera.rotation_euler = (-direction).to_track_quat("-Z", "Y").to_euler()
    camera.data.type = "ORTHO"
    camera.data.ortho_scale = 2.3
    scene = bpy.context.scene
    scene.camera = camera
    scene.render.engine = "BLENDER_WORKBENCH"
    scene.display.shading.light = "STUDIO"
    scene.display.shading.color_type = "MATERIAL"
    scene.display.shading.show_cavity = True
    scene.render.film_transparent = True
    scene.render.resolution_x = scene.render.resolution_y = CELL
    return rig, scene


def render_strip(rig, scene, action, out_dir):
    """Renders evenly spaced frames of one action; returns the image paths."""
    rig.animation_data.action = action
    start, end = (int(frame) for frame in action.frame_range)
    paths = []
    for index in range(FRAMES_PER_ROW):
        scene.frame_set(start + round((end - start) * index / FRAMES_PER_ROW))
        scene.render.filepath = str(out_dir / f"{action.name}_{index}.png")
        bpy.ops.render.render(write_still=True)
        paths.append(Path(scene.render.filepath))
    return paths


def main():
    rig, scene = setup_scene()
    out_dir = Path(tempfile.mkdtemp(prefix="mannequin-"))
    actions = sorted(bpy.data.actions, key=lambda action: action.name)
    strips = {action.name: render_strip(rig, scene, action, out_dir) for action in actions}

    sheet = Image.new("RGB", (LABEL_WIDTH + FRAMES_PER_ROW * CELL, len(strips) * CELL),
                      (236, 238, 240))
    draw = ImageDraw.Draw(sheet)
    try:
        font = ImageFont.truetype("DejaVuSans.ttf", 24)
    except OSError:
        font = ImageFont.load_default()
    for row, (name, paths) in enumerate(strips.items()):
        # Blender names imported actions after the armature: "Idle_Mannequin" -> "Idle"
        draw.text((12, row * CELL + CELL / 2 - 12), name.split("_")[0], fill=(60, 60, 60),
                  font=font)
        for column, path in enumerate(paths):
            frame = Image.open(path).convert("RGBA")
            sheet.paste(frame, (LABEL_WIDTH + column * CELL, row * CELL), frame)
    sheet.save(SHEET, optimize=True)
    print(f"Wrote {SHEET} with {len(strips)} animations")


if __name__ == "__main__":
    main()
