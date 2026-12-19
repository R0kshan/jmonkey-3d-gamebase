"""Generates the mannequin character, with its skeleton and animations, as a .glb.

Run from the repository root:
    pip install bpy scikit-image
    python3 tools/blender/generate_mannequin.py

The body is an anatomical base mesh: the smooth shapes of mannequin_body.py turned into a
surface, then remeshed by Blender's QuadriFlow into even, smooth-shaded quads, like a sculpting
base mesh. It is skinned to the skeleton of mannequin_rig.py, which has fingers and
toes, and animated by mannequin_animations.py. 1 unit = 1 metre; the mannequin is 1.75 m tall,
stands on the origin and faces -Y in Blender, which the glTF exporter turns into +Z, the
direction jME characters face.
"""

import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

import bpy
import bmesh
from skimage import measure

import mannequin_body as body
from mannequin_animations import ANIMATIONS, FPS
from mannequin_rig import bake, build_armature

OUTPUT = Path("src/main/resources/assets/Models/Mannequin/Mannequin.glb")
NAME = "Mannequin"
FACES = 12000
REMESH_VOXEL = 0.0025
QUADRIFLOW_SCALE = 100.0
QUADRIFLOW_SHORTEST_EDGE = 2e-4
SEAM_GAP = 0.1
QUADRIFLOW_SEED = 3
FOLD_LIMIT = -0.2
UNFOLD_ROUNDS = 20
SKIN_GREY = 0.72
ROUGHNESS = 0.55
REACH_TOLERANCE = 0.03


def mesh_object(name, vertices, faces):
    mesh = bpy.data.meshes.new(name)
    mesh.from_pydata(vertices, [], faces)
    obj = bpy.data.objects.new(name, mesh)
    bpy.context.scene.collection.objects.link(obj)
    bpy.context.view_layer.objects.active = obj
    obj.select_set(True)
    return obj


def scale_mesh(obj, factor):
    obj.scale = (factor, factor, factor)
    bpy.ops.object.transform_apply(location=False, rotation=False, scale=True)


def merge_close_vertices(obj, distance):
    mesh = bmesh.new()
    mesh.from_mesh(obj.data)
    bmesh.ops.remove_doubles(mesh, verts=mesh.verts, dist=distance)
    mesh.to_mesh(obj.data)
    mesh.free()


def folded_vertices(mesh):
    """Vertices around edges where QuadriFlow folded the surface back over itself."""
    mesh.normal_update()
    folds = set()
    for edge in mesh.edges:
        faces = edge.link_faces
        if len(faces) == 2 and faces[0].normal.dot(faces[1].normal) < FOLD_LIMIT:
            for corner in edge.verts:
                folds.add(corner)
                folds.update(other for link in corner.link_edges for other in link.verts)
    return folds


def unfold(obj):
    """Relaxes the few places QuadriFlow folds the surface, leaving the rest untouched."""
    mesh = bmesh.new()
    mesh.from_mesh(obj.data)
    for _ in range(UNFOLD_ROUNDS):
        folds = folded_vertices(mesh)
        if not folds:
            break
        bmesh.ops.smooth_vert(mesh, verts=list(folds), factor=0.5, use_axis_x=True,
                              use_axis_y=True, use_axis_z=True)
    mesh.to_mesh(obj.data)
    mesh.free()


def build_surface():
    """The body's surface, remeshed into even quads with mirrored left and right halves.
    QuadriFlow refuses edges under 0.1 mm, so the surface is remeshed at a larger scale with
    such edges merged, and leaves the halves apart at the middle, so they are joined after."""
    values, low = body.distance_field()
    vertices, faces, _, _ = measure.marching_cubes(values, 0.0, spacing=(body.VOXEL,) * 3)
    obj = mesh_object(f"{NAME}Body", (vertices + low).tolist(), faces[:, ::-1].tolist())
    obj.data.remesh_voxel_size = REMESH_VOXEL
    bpy.ops.object.voxel_remesh()
    scale_mesh(obj, QUADRIFLOW_SCALE)
    merge_close_vertices(obj, QUADRIFLOW_SHORTEST_EDGE)
    obj.data.use_mirror_x = True
    result = bpy.ops.object.quadriflow_remesh(target_faces=FACES, use_mesh_symmetry=True,
                                              use_preserve_sharp=False,
                                              use_preserve_boundary=False,
                                              smooth_normals=False, seed=QUADRIFLOW_SEED)
    if result != {"FINISHED"}:
        raise RuntimeError("QuadriFlow could not remesh the body")
    obj = bpy.context.view_layer.objects.active
    merge_close_vertices(obj, SEAM_GAP)
    unfold(obj)
    scale_mesh(obj, 1.0 / QUADRIFLOW_SCALE)
    obj.name = f"{NAME}Body"
    for polygon in obj.data.polygons:
        polygon.use_smooth = True
    return obj


def skin_material(obj):
    material = bpy.data.materials.new(f"{NAME}Skin")
    material.diffuse_color = (SKIN_GREY, SKIN_GREY, SKIN_GREY, 1.0)
    shader = material.node_tree.nodes["Principled BSDF"]
    shader.inputs["Base Color"].default_value = (SKIN_GREY, SKIN_GREY, SKIN_GREY, 1.0)
    shader.inputs["Roughness"].default_value = ROUGHNESS
    obj.data.materials.append(material)


def bind(skin, rig):
    bpy.ops.object.select_all(action="DESELECT")
    skin.select_set(True)
    rig.select_set(True)
    bpy.context.view_layer.objects.active = rig
    bpy.ops.object.parent_set(type="ARMATURE_AUTO")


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
    skin = build_surface()
    skin_material(skin)
    rig = build_armature(NAME)
    bind(skin, rig)
    return skin, rig


def main():
    skin, rig = build()
    misses = animate(rig)
    export(rig)
    print(f"{NAME}: {len(skin.data.polygons)} quads, {len(rig.data.bones)} bones, "
          f"animations {list(ANIMATIONS)}")
    for clip, miss in misses.items():
        print(f"  {clip}: a hand or foot falls {miss} m short of its target")


if __name__ == "__main__":
    main()
