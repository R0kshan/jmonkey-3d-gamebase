"""Generates the mannequin character, with its skeleton and animations, as a .glb.

Run from the repository root:
    pip install bpy scikit-image
    python3 tools/blender/generate_mannequin.py

The body is a jointed artist's mannequin: each rigid piece of mannequin_body.py is turned into
a smooth mesh, reduced to a triangle budget for its size, and follows exactly one bone of the
skeleton of mannequin_rig.py, so nothing stretches at the joints. The pieces are joined into
one mesh and animated by mannequin_animations.py. 1 unit = 1 metre; the mannequin is 1.75 m
tall, stands on the origin and faces -Y in Blender, which the glTF exporter turns into +Z, the
direction jME characters face.
"""

import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

import bpy
from skimage import measure

import mannequin_body as body
from mannequin_animations import ANIMATIONS, FPS
from mannequin_rig import bake, build_armature

OUTPUT = Path("src/main/resources/assets/Models/Mannequin/Mannequin.glb")
NAME = "Mannequin"
TRIANGLES_PER_SQUARE_METRE = 10000
FEWEST_TRIANGLES = 60
COLOUR = (0.47, 0.53, 0.74)
ROUGHNESS = 0.5
REACH_TOLERANCE = 0.03


def mesh_object(name, vertices, faces):
    mesh = bpy.data.meshes.new(name)
    mesh.from_pydata(vertices, [], faces)
    obj = bpy.data.objects.new(name, mesh)
    bpy.context.scene.collection.objects.link(obj)
    bpy.context.view_layer.objects.active = obj
    obj.select_set(True)
    return obj


def piece_mesh(bone, items, voxel):
    """One rigid piece, its triangles reduced in proportion to its area, all of its vertices
    following its bone."""
    values, low = body.distance_field(items, voxel)
    vertices, faces, _, _ = measure.marching_cubes(values, 0.0, spacing=(voxel,) * 3)
    obj = mesh_object(bone, (vertices + low).tolist(), faces[:, ::-1].tolist())
    area = sum(polygon.area for polygon in obj.data.polygons)
    wanted = max(FEWEST_TRIANGLES, area * TRIANGLES_PER_SQUARE_METRE)
    decimate = obj.modifiers.new("Decimate", "DECIMATE")
    decimate.ratio = min(1.0, wanted / len(obj.data.polygons))
    bpy.ops.object.modifier_apply(modifier=decimate.name)
    group = obj.vertex_groups.new(name=bone)
    group.add(range(len(obj.data.vertices)), 1.0, "REPLACE")
    return obj


def build_body():
    """All the pieces joined into one mesh, so the game draws the mannequin in one call."""
    parts = [piece_mesh(bone, items, voxel) for bone, (items, voxel) in body.pieces().items()]
    bpy.ops.object.select_all(action="DESELECT")
    for part in parts:
        part.select_set(True)
    bpy.context.view_layer.objects.active = parts[0]
    bpy.ops.object.join()
    obj = bpy.context.view_layer.objects.active
    obj.name = f"{NAME}Body"
    for polygon in obj.data.polygons:
        polygon.use_smooth = True
    return obj


def skin_material(obj):
    material = bpy.data.materials.new(f"{NAME}Skin")
    material.diffuse_color = COLOUR + (1.0,)
    shader = material.node_tree.nodes["Principled BSDF"]
    shader.inputs["Base Color"].default_value = COLOUR + (1.0,)
    shader.inputs["Roughness"].default_value = ROUGHNESS
    obj.data.materials.append(material)


def bind(skin, rig):
    skin.parent = rig
    skin.modifiers.new("Armature", "ARMATURE").object = rig


def animate(rig):
    misses = {}
    for name, (pose_at, seconds, loops) in ANIMATIONS.items():
        _, miss = bake(rig, name, pose_at, round(seconds * FPS), loops)
        if miss > REACH_TOLERANCE:
            misses[name] = round(miss, 3)
    rig.animation_data.action = bpy.data.actions["Idle"]
    return misses


def export(rig):
    bpy.ops.object.select_all(action="SELECT")
    bpy.context.view_layer.objects.active = rig
    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    bpy.ops.export_scene.gltf(filepath=str(OUTPUT), export_format="GLB",
                              export_animations=True, export_animation_mode="ACTIONS",
                              export_force_sampling=True, export_frame_step=1)


def build():
    bpy.ops.wm.read_factory_settings(use_empty=True)
    bpy.context.scene.render.fps = FPS
    skin = build_body()
    skin_material(skin)
    rig = build_armature(NAME)
    bind(skin, rig)
    return skin, rig


def main():
    skin, rig = build()
    misses = animate(rig)
    export(rig)
    print(f"{NAME}: {len(skin.data.polygons)} triangles, {len(rig.data.bones)} bones, "
          f"animations {list(ANIMATIONS)}")
    for clip, miss in misses.items():
        print(f"  {clip}: a hand or foot falls {miss} m short of its target")


if __name__ == "__main__":
    main()
