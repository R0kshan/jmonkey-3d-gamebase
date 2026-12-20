"""Generates the mannequin character, with its skeleton and animations, as a .glb.

Run from the repository root:
    pip install bpy scikit-image
    python3 tools/blender/generate_mannequin.py

The body is a low-poly figure: the blended shape of mannequin_body.py is turned into a mesh,
reduced to a small triangle budget with more of it kept on the hands, and drawn with flat
facets. Each vertex follows the bones whose pieces are nearest it, blended across neighbouring
bones of the skeleton of mannequin_rig.py so the joints bend smoothly, and the clips of
mannequin_animations.py animate it. 1 unit = 1 metre; the mannequin is 1.75 m tall, stands on
the origin and faces -Y in Blender, which the glTF exporter turns into +Z, the direction jME
characters face.
"""

import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

import bpy
import numpy as np
from skimage import measure

import mannequin_body as body
from mannequin_animations import ANIMATIONS, FPS
from mannequin_rig import bake, bone_table, build_armature

OUTPUT = Path("src/main/resources/assets/Models/Mannequin/Mannequin.glb")
NAME = "Mannequin"
BODY_TRIANGLES = 1100
DETAIL_TRIANGLES = 1400
HANDS_OUT = 0.6
FEET_UP = 0.12
WEIGHT_FALLOFF = 0.008
SMALLEST_WEIGHT = 0.05
COLOUR = (0.01, 0.17, 0.72)
ROUGHNESS = 0.35
REACH_TOLERANCE = 0.03


def mesh_object(name, vertices, faces):
    mesh = bpy.data.meshes.new(name)
    mesh.from_pydata(vertices, [], faces)
    obj = bpy.data.objects.new(name, mesh)
    bpy.context.scene.collection.objects.link(obj)
    bpy.context.view_layer.objects.active = obj
    obj.select_set(True)
    return obj


def fleshed_parent(bone, parents, fleshed):
    """The nearest bone above this one that carries a piece of the body."""
    parent = parents[bone]
    while parent is not None and parent not in fleshed:
        parent = parents[parent]
    return parent


def neighbours(pieces):
    """Each fleshed bone with the fleshed bones next to it in the skeleton."""
    parents = {name: parent for name, (_, _, parent, _) in bone_table().items()}
    near = {bone: {bone} for bone in pieces}
    for bone in pieces:
        parent = fleshed_parent(bone, parents, pieces)
        if parent is not None:
            near[bone].add(parent)
            near[parent].add(bone)
    return near


def bone_weights(points, pieces):
    """For each point, the bones moving it: the nearest piece's bone, blended with the
    neighbouring bones whose pieces are almost as near."""
    bones = list(pieces)
    distances = np.stack([body.piece_distance(items, *points.T) for items, _ in pieces.values()])
    near = neighbours(pieces)
    weights = []
    for column in distances.T:
        nearest = bones[int(np.argmin(column))]
        candidates = [index for index, bone in enumerate(bones) if bone in near[nearest]]
        closeness = np.exp(-(column[candidates] - column[candidates].min()) / WEIGHT_FALLOFF)
        closeness /= closeness.sum()
        kept = {bones[index]: value for index, value in zip(candidates, closeness)
                if value >= SMALLEST_WEIGHT}
        total = sum(kept.values())
        weights.append({bone: value / total for bone, value in kept.items()})
    return weights


def detailed(point):
    """The hands and feet, held out from the body in the A-pose or on the ground."""
    return abs(point.x) > HANDS_OUT or point.z < FEET_UP


def decimate_where(obj, inside, triangles):
    """Reduces the triangles in one region of the mesh to a budget, leaving the rest as is."""
    group = obj.vertex_groups.new(name="Decimated")
    for vertex in obj.data.vertices:
        group.add([vertex.index], 1.0 if inside(vertex.co) else 0.0, "REPLACE")
    region = sum(1 for polygon in obj.data.polygons if inside(polygon.center))
    total = len(obj.data.polygons)
    decimate = obj.modifiers.new("Decimate", "DECIMATE")
    decimate.ratio = (total - region + triangles) / total
    decimate.vertex_group = group.name
    bpy.ops.object.modifier_apply(modifier=decimate.name)
    obj.vertex_groups.remove(obj.vertex_groups["Decimated"])


def build_body():
    """The whole body as one low-poly mesh, flat shaded, each vertex weighted to its bones."""
    values, low = body.distance_field()
    vertices, faces, _, _ = measure.marching_cubes(values, 0.0, spacing=(body.VOXEL,) * 3)
    obj = mesh_object(f"{NAME}Body", (vertices + low).tolist(), faces[:, ::-1].tolist())
    pieces = body.pieces()
    decimate_where(obj, lambda point: not detailed(point), BODY_TRIANGLES)
    decimate_where(obj, detailed, DETAIL_TRIANGLES)
    points = np.array([vertex.co for vertex in obj.data.vertices])
    groups = {bone: obj.vertex_groups.new(name=bone) for bone in pieces}
    for index, weights in enumerate(bone_weights(points, pieces)):
        for bone, weight in weights.items():
            groups[bone].add([index], weight, "REPLACE")
    for polygon in obj.data.polygons:
        polygon.use_smooth = False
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
