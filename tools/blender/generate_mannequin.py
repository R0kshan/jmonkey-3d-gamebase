"""Generates the low-poly mannequin character, with its skeleton and animations, as a .glb.

Run from the repository root, with either:
    python3 tools/blender/generate_mannequin.py       (Blender as a module: pip install bpy)
    blender -b -P tools/blender/generate_mannequin.py

The mannequin matches the physics interactables: faceted, flat colours, 1 unit = 1 metre. It is
1.72 m tall, stands on the origin and faces -Y in Blender, which the glTF exporter turns into
+Z, the direction jME characters face. The look is colour-blocked: light plates over a charcoal
suit with a single accent stripe, so the silhouette and the joints read at game distance.

Each body part is rigidly bound to one bone, like an articulated wooden mannequin, so joints
never stretch. Animations are built from sine waves over a loop phase (see the ANIMATIONS
table) and keep the character in place: the game moves it.

Bone rotation directions, measured on this rig (degrees, in each bone's own axes):
    legs and arms (bones point down): -X swings forward, +X swings back
    shins: +X bends the knee; forearms: -X bends the elbow
    spine, chest, neck, head (bones point up): +X leans or nods forward
    left arm (+X side): -Z raises it sideways; right arm: +Z
"""

import math
from pathlib import Path

import bpy
import bmesh
from mathutils import Vector

OUTPUT = Path("src/main/resources/assets/Models/Mannequin/Mannequin.glb")
FPS = 30
SIDES = 8

SUIT = ("MannequinSuit", (0.16, 0.16, 0.18), 0.85)
PLATE = ("MannequinPlate", (0.66, 0.64, 0.61), 0.45)
ACCENT = ("MannequinAccent", (0.90, 0.48, 0.10), 0.5)
VISOR = ("MannequinVisor", (0.03, 0.04, 0.05), 0.15)

BONES = {
    "Hips": ((0, 0, 0.95), (0, 0, 1.06), None),
    "Spine": ((0, 0, 1.06), (0, 0, 1.24), "Hips"),
    "Chest": ((0, 0, 1.24), (0, 0, 1.45), "Spine"),
    "Neck": ((0, 0, 1.45), (0, 0, 1.54), "Chest"),
    "Head": ((0, 0, 1.52), (0, 0, 1.72), "Neck"),
}
for side, sign in (("L", 1), ("R", -1)):
    BONES.update({
        f"UpperArm.{side}": ((sign * 0.21, 0, 1.42), (sign * 0.21, 0, 1.16), "Chest"),
        f"Forearm.{side}": ((sign * 0.21, 0, 1.16), (sign * 0.21, 0, 0.92), f"UpperArm.{side}"),
        f"Hand.{side}": ((sign * 0.21, 0, 0.92), (sign * 0.21, 0, 0.80), f"Forearm.{side}"),
        f"Thigh.{side}": ((sign * 0.11, 0, 0.95), (sign * 0.11, 0, 0.52), "Hips"),
        f"Shin.{side}": ((sign * 0.11, 0, 0.52), (sign * 0.11, 0, 0.09), f"Thigh.{side}"),
        f"Foot.{side}": ((sign * 0.11, 0, 0.09), (sign * 0.11, -0.16, 0.04), f"Shin.{side}"),
    })


def material(spec):
    name, colour, roughness = spec
    mat = bpy.data.materials.get(name) or bpy.data.materials.new(name)
    mat.diffuse_color = (*colour, 1.0)
    shader = mat.node_tree.nodes.get("Principled BSDF")
    shader.inputs["Base Color"].default_value = (*colour, 1.0)
    shader.inputs["Roughness"].default_value = roughness
    return mat


MATERIALS = [SUIT, PLATE, ACCENT, VISOR]


def prism(bm, centre, rings, mat=SUIT, sides=SIDES):
    """A lofted tube through (height, radius, depth) rings, capped at both ends."""
    x, y = centre
    loops = []
    for height, radius, depth in rings:
        loop = []
        for i in range(sides):
            angle = 2 * math.pi * (i + 0.5) / sides
            loop.append(bm.verts.new((x + radius * math.cos(angle),
                                      y + radius * depth * math.sin(angle), height)))
        loops.append(loop)
    faces = [bm.faces.new(list(reversed(loops[0]))), bm.faces.new(loops[-1])]
    for lower, upper in zip(loops, loops[1:]):
        for i in range(sides):
            j = (i + 1) % sides
            faces.append(bm.faces.new((lower[i], lower[j], upper[j], upper[i])))
    for face in faces:
        face.material_index = MATERIALS.index(mat)
    return [vert for loop in loops for vert in loop]


def ball(bm, centre, radius, mat=SUIT):
    result = bmesh.ops.create_icosphere(bm, subdivisions=1, radius=radius)
    bmesh.ops.translate(bm, vec=Vector(centre), verts=result["verts"])
    for face in {f for v in result["verts"] for f in v.link_faces}:
        face.material_index = MATERIALS.index(mat)
    return result["verts"]


def box(bm, centre, size, mat):
    result = bmesh.ops.create_cube(bm, size=1.0)
    bmesh.ops.scale(bm, vec=Vector(size), verts=result["verts"])
    bmesh.ops.translate(bm, vec=Vector(centre), verts=result["verts"])
    for face in {f for v in result["verts"] for f in v.link_faces}:
        face.material_index = MATERIALS.index(mat)
    return result["verts"]


def build_parts(bm):
    parts = {
        "Hips": prism(bm, (0, 0), [(0.85, 0.160, 0.72), (0.98, 0.168, 0.76), (1.06, 0.150, 0.70)],
                      PLATE),
        "Spine": prism(bm, (0, 0), [(1.04, 0.145, 0.68), (1.14, 0.150, 0.66), (1.24, 0.160, 0.66)],
                       SUIT)
                 + ball(bm, (0, 0, 1.05), 0.12),
        "Chest": prism(bm, (0, 0), [(1.22, 0.170, 0.66), (1.34, 0.200, 0.70), (1.45, 0.210, 0.68)],
                       PLATE)
                 + box(bm, (0, -0.130, 1.37), (0.10, 0.03, 0.07), ACCENT),
        "Neck": prism(bm, (0, 0), [(1.43, 0.055, 1.0), (1.53, 0.052, 1.0)]),
        "Head": prism(bm, (0, 0), [(1.51, 0.078, 0.90), (1.60, 0.096, 1.0), (1.68, 0.090, 0.95),
                                   (1.72, 0.058, 0.80)])
                + box(bm, (0, -0.090, 1.625), (0.125, 0.03, 0.05), VISOR),
    }
    for side, sign in (("L", 1), ("R", -1)):
        x = sign * 0.21
        leg_x = sign * 0.11
        parts.update({
            f"UpperArm.{side}": prism(bm, (x, 0), [(1.16, 0.050, 1.0), (1.30, 0.060, 1.0),
                                                   (1.40, 0.062, 1.0)])
                                + ball(bm, (x, 0, 1.42), 0.078, PLATE),
            f"Forearm.{side}": prism(bm, (x, 0), [(0.92, 0.042, 1.0), (1.05, 0.050, 1.0),
                                                  (1.14, 0.052, 1.0)], PLATE)
                               + ball(bm, (x, 0, 1.16), 0.055),
            f"Hand.{side}": prism(bm, (x, 0), [(0.79, 0.034, 0.75), (0.90, 0.044, 0.85)]),
            f"Thigh.{side}": prism(bm, (leg_x, 0), [(0.54, 0.070, 1.0), (0.72, 0.082, 1.0),
                                                    (0.90, 0.092, 0.95)], PLATE),
            f"Shin.{side}": prism(bm, (leg_x, 0), [(0.10, 0.050, 1.0), (0.30, 0.062, 1.0),
                                                   (0.50, 0.068, 1.0)], PLATE)
                            + ball(bm, (leg_x, 0, 0.52), 0.066),
            f"Foot.{side}": box(bm, (leg_x, -0.02, 0.09), (0.10, 0.11, 0.16), SUIT)
                            + box(bm, (leg_x, -0.09, 0.03), (0.10, 0.17, 0.06), SUIT),
        })
    return parts


def build_mesh():
    bm = bmesh.new()
    parts = build_parts(bm)
    bm.verts.index_update()
    groups = {bone: [v.index for v in verts] for bone, verts in parts.items()}
    mesh = bpy.data.meshes.new("Mannequin")
    bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
    bm.to_mesh(mesh)
    bm.free()
    for spec in MATERIALS:
        mesh.materials.append(material(spec))
    for polygon in mesh.polygons:
        polygon.use_smooth = False
    obj = bpy.data.objects.new("MannequinBody", mesh)
    bpy.context.scene.collection.objects.link(obj)
    for bone, indices in groups.items():
        obj.vertex_groups.new(name=bone).add(indices, 1.0, "REPLACE")
    return obj


def build_armature():
    data = bpy.data.armatures.new("MannequinRig")
    rig = bpy.data.objects.new("Mannequin", data)
    bpy.context.scene.collection.objects.link(rig)
    bpy.context.view_layer.objects.active = rig
    bpy.ops.object.mode_set(mode="EDIT")
    for name, (head, tail, _) in BONES.items():
        bone = data.edit_bones.new(name)
        bone.head, bone.tail, bone.roll = head, tail, 0
    for name, (_, _, parent) in BONES.items():
        if parent:
            data.edit_bones[name].parent = data.edit_bones[parent]
            data.edit_bones[name].use_connect = False
    bpy.ops.object.mode_set(mode="POSE")
    for pose_bone in rig.pose.bones:
        pose_bone.rotation_mode = "XYZ"
    bpy.ops.object.mode_set(mode="OBJECT")
    return rig


def bind(body, rig):
    body.parent = rig
    modifier = body.modifiers.new("Armature", "ARMATURE")
    modifier.object = rig


def wave(phase, offset=0.0):
    return math.sin(2 * math.pi * (phase + offset))


def lift(phase, offset=0.0):
    return max(0.0, wave(phase, offset))


def bump(time, start, end):
    if time <= start or time >= end:
        return 0.0
    return math.sin(math.pi * (time - start) / (end - start))


def ramp(time, start, end):
    if time <= start:
        return 0.0
    if time >= end:
        return 1.0
    progress = (time - start) / (end - start)
    return progress * progress * (3 - 2 * progress)


def stride(phase, swing, knee, arm, elbow, lean, bounce):
    pose = {
        "Spine": (lean, 0, 0),
        "Chest": (lean * 0.5, wave(phase) * 6, 0),
        "Head": (-lean, 0, 0),
        "Hips": ((0, 0, 0), (0, 0, bounce * abs(wave(phase)))),
    }
    for side, offset in (("L", 0.0), ("R", 0.5)):
        sign = 1 if side == "L" else -1
        pose[f"Thigh.{side}"] = (-swing * wave(phase, offset), 0, 0)
        pose[f"Shin.{side}"] = (knee * lift(phase, offset - 0.25) + 5, 0, 0)
        pose[f"Foot.{side}"] = (-10 * wave(phase, offset), 0, 0)
        pose[f"UpperArm.{side}"] = (swing * arm * wave(phase, offset), 0, -sign * 6)
        pose[f"Forearm.{side}"] = (-elbow, 0, 0)
    return pose


def idle(phase):
    breath = wave(phase)
    pose = {
        "Spine": (1.5 * breath, 0, 0),
        "Chest": (-1.5 * breath, 0, 0),
        "Head": (2 * breath, 8 * wave(phase, 0.25), 0),
    }
    for side, sign in (("L", 1), ("R", -1)):
        pose[f"UpperArm.{side}"] = (2 * breath, 0, -sign * (7 + 2 * breath))
        pose[f"Forearm.{side}"] = (-8, 0, 0)
        pose[f"Thigh.{side}"] = (0, 0, -sign * 2)
    return pose


def run(phase):
    return stride(phase, swing=40, knee=75, arm=0.9, elbow=75, lean=8, bounce=0.05)


def sprint(phase):
    return stride(phase, swing=55, knee=100, arm=1.1, elbow=85, lean=16, bounce=0.07)


def push(phase):
    pose = stride(phase, swing=22, knee=45, arm=0, elbow=0, lean=28, bounce=0.02)
    pose["Hips"] = ((12, 0, 0), (0, 0, -0.06))
    for side, sign in (("L", 1), ("R", -1)):
        pose[f"UpperArm.{side}"] = (-95 - 3 * wave(phase), 0, -sign * 4)
        pose[f"Forearm.{side}"] = (-15, 0, 0)
        pose[f"Hand.{side}"] = (-70, 0, 0)
    pose["Head"] = (-30, 0, 0)
    return pose


def jump(time):
    crouch = 0.5 * bump(time, 0.0, 0.12) + bump(time, 0.8, 1.0)
    tuck = bump(time, 0.05, 0.8)
    pose = {
        "Hips": ((10 * crouch, 0, 0), (0, 0, -0.18 * crouch)),
        "Spine": (15 * crouch + 5 * tuck, 0, 0),
        "Head": (-15 * crouch, 0, 0),
    }
    for side, sign in (("L", 1), ("R", -1)):
        lead = 1.0 if side == "L" else 0.6
        pose[f"Thigh.{side}"] = (-(55 * crouch + 70 * tuck * lead), 0, 0)
        pose[f"Shin.{side}"] = (90 * crouch + 90 * tuck * lead, 0, 0)
        pose[f"Foot.{side}"] = (30 * crouch, 0, 0)
        pose[f"UpperArm.{side}"] = (40 * crouch - 120 * tuck, 0, -sign * (10 + 20 * tuck))
        pose[f"Forearm.{side}"] = (-30 - 20 * tuck, 0, 0)
    return pose


def fall(phase):
    flail = wave(phase)
    pose = {"Spine": (-5, 0, 0), "Head": (-10, 0, 0)}
    for side, sign in (("L", 1), ("R", -1)):
        pose[f"UpperArm.{side}"] = (-20 + 10 * flail * sign, 0, -sign * (70 + 10 * flail))
        pose[f"Forearm.{side}"] = (-25, 0, 0)
        pose[f"Thigh.{side}"] = (-25 + 10 * flail * sign, 0, 0)
        pose[f"Shin.{side}"] = (40, 0, 0)
    return pose


def pick_up(time):
    reach = bump(time, 0.0, 1.0)
    pose = {
        "Hips": ((20 * reach, 0, 0), (0, 0, -0.3 * reach)),
        "Spine": (35 * reach, 0, 0),
        "Chest": (15 * reach, 0, 0),
        "Head": (-20 * reach, 0, 0),
        "UpperArm.R": (-60 * reach, 0, 10 * reach),
        "Forearm.R": (-15 * reach, 0, 0),
        "Hand.R": (30 * bump(time, 0.4, 0.7), 0, 0),
        "UpperArm.L": (10 * reach, 0, -12 * reach),
        "Forearm.L": (-30 * reach, 0, 0),
    }
    for side in ("L", "R"):
        pose[f"Thigh.{side}"] = (-70 * reach, 0, 0)
        pose[f"Shin.{side}"] = (100 * reach, 0, 0)
        pose[f"Foot.{side}"] = (-30 * reach, 0, 0)
    return pose


def hang(phase):
    sway = wave(phase)
    pose = {
        "Spine": (-4, 0, 0),
        "Head": (-15, 0, 0),
    }
    for side, sign in (("L", 1), ("R", -1)):
        pose[f"UpperArm.{side}"] = (-165, 0, -sign * 8)
        pose[f"Forearm.{side}"] = (-10, 0, 0)
        pose[f"Hand.{side}"] = (-20, 0, 0)
        pose[f"Thigh.{side}"] = (-12 + 6 * sway, 0, 0)
        pose[f"Shin.{side}"] = (20 + 6 * sway, 0, 0)
        pose[f"Foot.{side}"] = (25, 0, 0)
    return pose


def shimmy(phase):
    pose = hang(0.0)
    reach = wave(phase)
    pose["Hips"] = ((0, 0, 8 * reach), (0, 0, 0))
    for side, sign in (("L", 1), ("R", -1)):
        pull = lift(phase, 0.0 if side == "L" else 0.5)
        pose[f"UpperArm.{side}"] = (-165 + 25 * pull, 0, -sign * (8 + 12 * (1 - pull)))
        pose[f"Forearm.{side}"] = (-10 - 50 * pull, 0, 0)
        pose[f"Thigh.{side}"] = (-12, 0, -sign * 8 * reach)
    return pose


def climb_up(time):
    pull = ramp(time, 0.0, 0.35)
    push = ramp(time, 0.3, 0.6)
    knee = bump(time, 0.45, 0.95)
    stand = ramp(time, 0.8, 1.0)
    lean = 40 * push * (1 - stand)
    pose = {
        "Spine": (lean, 0, 0),
        "Chest": (lean * 0.4, 0, 0),
        "Head": (-15 * (1 - stand), 0, 0),
        "Thigh.R": (-12 * (1 - push) - 95 * knee, 0, 0),
        "Shin.R": (20 * (1 - push) + 120 * knee, 0, 0),
        "Thigh.L": (-12 * (1 - push) + 20 * push * (1 - stand), 0, 0),
        "Shin.L": (20 * (1 - push) + 40 * knee, 0, 0),
    }
    for side, sign in (("L", 1), ("R", -1)):
        hold = 1 - push
        pose[f"UpperArm.{side}"] = (-165 * (1 - pull) * hold - 60 * pull * hold
                                    + 15 * push * (1 - stand), 0, -sign * 10 * (1 - stand))
        pose[f"Forearm.{side}"] = (-10 - 80 * pull * hold - 30 * push * (1 - stand), 0, 0)
    return pose


def wall_grip(reach):
    pose = {
        "Hips": ((-8, 0, 4 * reach), (0, 0, 0)),
        "Spine": (12, 0, 0),
        "Chest": (-6, 0, 0),
        "Head": (-25, 0, 0),
    }
    for side, sign in (("L", 1), ("R", -1)):
        high = reach * sign
        pose[f"UpperArm.{side}"] = (-135 - 30 * high, 0, -sign * (20 - 8 * high))
        pose[f"Forearm.{side}"] = (-45 + 30 * high, 0, 0)
        pose[f"Hand.{side}"] = (-30, 0, 0)
        knee = -high
        pose[f"Thigh.{side}"] = (-40 - 35 * knee, 0, -sign * 12)
        pose[f"Shin.{side}"] = (55 + 45 * knee, 0, 0)
        pose[f"Foot.{side}"] = (-20, 0, 0)
    return pose


def wall_idle(phase):
    return wall_grip(0.4 + 0.05 * wave(phase))


def wall_up(phase):
    return wall_grip(wave(phase))


def wall_down(phase):
    return wall_grip(wave(1.0 - phase))


ANIMATIONS = {
    "Idle": (idle, 3.0, True),
    "Run": (run, 0.7, True),
    "Sprint": (sprint, 0.55, True),
    "Push": (push, 1.2, True),
    "Fall": (fall, 0.8, True),
    "Jump": (jump, 1.0, False),
    "PickUp": (pick_up, 0.8, False),
    "Hang": (hang, 2.0, True),
    "Shimmy": (shimmy, 0.9, True),
    "ClimbUp": (climb_up, 1.0, False),
    "ClimbWallIdle": (wall_idle, 2.0, True),
    "ClimbWallUp": (wall_up, 1.2, True),
    "ClimbWallDown": (wall_down, 1.2, True),
}


def apply_pose(rig, pose):
    for pose_bone in rig.pose.bones:
        pose_bone.rotation_euler = (0, 0, 0)
        pose_bone.location = (0, 0, 0)
    for bone, value in pose.items():
        rotation, location = value if isinstance(value[0], tuple) else (value, (0, 0, 0))
        pose_bone = rig.pose.bones[bone]
        pose_bone.rotation_euler = [math.radians(angle) for angle in rotation]
        pose_bone.location = (location[0], location[2], -location[1])


def bake_action(rig, name, pose_at, seconds, loops):
    action = bpy.data.actions.new(name)
    action.use_fake_user = True
    rig.animation_data_create().action = action
    frames = round(seconds * FPS)
    for frame in range(frames + 1):
        progress = frame / frames
        apply_pose(rig, pose_at(progress % 1.0 if loops else progress))
        for pose_bone in rig.pose.bones:
            pose_bone.keyframe_insert("rotation_euler", frame=frame)
            pose_bone.keyframe_insert("location", frame=frame)
    return action


def animate(rig):
    for name, (pose_at, seconds, loops) in ANIMATIONS.items():
        bake_action(rig, name, pose_at, seconds, loops)
    rig.animation_data.action = bpy.data.actions["Idle"]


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
    body = build_mesh()
    rig = build_armature()
    bind(body, rig)
    animate(rig)
    return rig


def main():
    rig = build()
    export(rig)
    faces = len(rig.children[0].data.polygons)
    print(f"Mannequin: {faces} faces, {len(BONES)} bones, animations {list(ANIMATIONS)}")


if __name__ == "__main__":
    main()
