"""Generates the low-poly mannequin character, with its skeleton and animations, as a .glb.

Run from the repository root, with either:
    python3 tools/blender/generate_mannequin.py       (Blender as a module: pip install bpy)
    blender -b -P tools/blender/generate_mannequin.py

The mannequin matches the physics interactables: faceted, flat colours, 1 unit = 1 metre. It is
1.72 m tall, stands on the origin and faces -Y in Blender, which the glTF exporter turns into
+Z, the direction jME characters face.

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

import bpy  # must come first: as a pip module, bpy is what makes bmesh and mathutils importable
import bmesh
from mathutils import Vector

OUTPUT = Path("src/main/resources/assets/Models/Mannequin/Mannequin.glb")
FPS = 30
SIDES = 6  # faces around each limb: low-poly but still reads as round

BODY = ("MannequinBody", (0.42, 0.50, 0.62), 0.7)
JOINT = ("MannequinJoint", (0.10, 0.11, 0.13), 0.6)
ACCENT = ("MannequinAccent", (1.00, 0.45, 0.08), 0.5)
VISOR = ("MannequinVisor", (0.02, 0.03, 0.05), 0.2)

# Bone name: (head, tail, parent). Heights in metres; +X is the character's left.
BONES = {
    "Hips": ((0, 0, 0.92), (0, 0, 1.02), None),
    "Spine": ((0, 0, 1.02), (0, 0, 1.20), "Hips"),
    "Chest": ((0, 0, 1.20), (0, 0, 1.45), "Spine"),
    "Neck": ((0, 0, 1.45), (0, 0, 1.53), "Chest"),
    "Head": ((0, 0, 1.53), (0, 0, 1.72), "Neck"),
}
for side, sign in (("L", 1), ("R", -1)):
    BONES.update({
        f"UpperArm.{side}": ((sign * 0.23, 0, 1.41), (sign * 0.23, 0, 1.14), "Chest"),
        f"Forearm.{side}": ((sign * 0.23, 0, 1.14), (sign * 0.23, 0, 0.89), f"UpperArm.{side}"),
        f"Hand.{side}": ((sign * 0.23, 0, 0.89), (sign * 0.23, 0, 0.78), f"Forearm.{side}"),
        f"Thigh.{side}": ((sign * 0.10, 0, 0.92), (sign * 0.10, 0, 0.50), "Hips"),
        f"Shin.{side}": ((sign * 0.10, 0, 0.50), (sign * 0.10, 0, 0.08), f"Thigh.{side}"),
        f"Foot.{side}": ((sign * 0.10, 0, 0.08), (sign * 0.10, -0.14, 0.04), f"Shin.{side}"),
    })


# ---------------------------------------------------------------------------- model

def material(spec):
    """Returns the shared material for a (name, colour, roughness) spec, creating it once."""
    name, colour, roughness = spec
    mat = bpy.data.materials.get(name) or bpy.data.materials.new(name)
    mat.diffuse_color = (*colour, 1.0)
    shader = mat.node_tree.nodes.get("Principled BSDF")
    shader.inputs["Base Color"].default_value = (*colour, 1.0)
    shader.inputs["Roughness"].default_value = roughness
    return mat


MATERIALS = [BODY, JOINT, ACCENT, VISOR]


def prism(bm, centre, bottom, top, radius_bottom, radius_top, depth_scale=1.0, mat=BODY,
          sides=SIDES):
    """Adds a tapered, capped prism standing between two heights, returns its vertices.

    depth_scale flattens it front to back (torso, feet); centre is its (x, y) position.
    """
    x, y = centre
    rings = []
    for radius, height in ((radius_bottom, bottom), (radius_top, top)):
        ring = []
        for i in range(sides):
            angle = 2 * math.pi * (i + 0.5) / sides
            ring.append(bm.verts.new((x + radius * math.cos(angle),
                                      y + radius * math.sin(angle) * depth_scale, height)))
        rings.append(ring)
    lower, upper = rings
    faces = [bm.faces.new(list(reversed(lower))), bm.faces.new(upper)]
    for i in range(sides):
        j = (i + 1) % sides
        faces.append(bm.faces.new((lower[i], lower[j], upper[j], upper[i])))
    for face in faces:
        face.material_index = MATERIALS.index(mat)
    return lower + upper


def ball(bm, centre, radius, mat=JOINT):
    """Adds a low-poly joint ball, returns its vertices."""
    result = bmesh.ops.create_icosphere(bm, subdivisions=1, radius=radius)
    bmesh.ops.translate(bm, vec=Vector(centre), verts=result["verts"])
    for face in {f for v in result["verts"] for f in v.link_faces}:
        face.material_index = MATERIALS.index(mat)
    return result["verts"]


def box(bm, centre, size, mat):
    """Adds an axis-aligned box, returns its vertices."""
    result = bmesh.ops.create_cube(bm, size=1.0)
    bmesh.ops.scale(bm, vec=Vector(size), verts=result["verts"])
    bmesh.ops.translate(bm, vec=Vector(centre), verts=result["verts"])
    for face in {f for v in result["verts"] for f in v.link_faces}:
        face.material_index = MATERIALS.index(mat)
    return result["verts"]


def build_parts(bm):
    """Builds every body part; returns {bone name: vertices bound to it}."""
    parts = {
        "Hips": prism(bm, (0, 0), 0.84, 1.02, 0.15, 0.16, 0.65),
        "Spine": prism(bm, (0, 0), 1.02, 1.21, 0.14, 0.17, 0.6)
                 + ball(bm, (0, 0, 1.02), 0.12),
        "Chest": prism(bm, (0, 0), 1.21, 1.45, 0.18, 0.23, 0.55)
                 + box(bm, (0, -0.1, 1.33), (0.12, 0.04, 0.08), ACCENT),
        "Neck": prism(bm, (0, 0), 1.44, 1.54, 0.045, 0.045, mat=JOINT),
        "Head": prism(bm, (0, 0), 1.53, 1.72, 0.10, 0.09, 1.0, sides=8)
                + box(bm, (0, -0.075, 1.645), (0.13, 0.05, 0.05), VISOR),
    }
    for side, sign in (("L", 1), ("R", -1)):
        x = sign * 0.23
        leg_x = sign * 0.10
        parts.update({
            f"UpperArm.{side}": prism(bm, (x, 0), 1.15, 1.39, 0.045, 0.06)
                                + ball(bm, (x, 0, 1.41), 0.07),
            f"Forearm.{side}": prism(bm, (x, 0), 0.90, 1.13, 0.035, 0.045)
                               + ball(bm, (x, 0, 1.14), 0.05),
            f"Hand.{side}": prism(bm, (x, 0), 0.79, 0.88, 0.035, 0.03, 0.7)
                            + ball(bm, (x, 0, 0.89), 0.04),
            f"Thigh.{side}": prism(bm, (leg_x, 0), 0.52, 0.88, 0.06, 0.085),
            f"Shin.{side}": prism(bm, (leg_x, 0), 0.09, 0.49, 0.045, 0.06)
                            + ball(bm, (leg_x, 0, 0.50), 0.065),
            f"Foot.{side}": box(bm, (leg_x, -0.05, 0.04), (0.10, 0.25, 0.08), JOINT),
        })
    return parts


def build_mesh():
    """Creates the mannequin's mesh object, with one vertex group per bone."""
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
    """Creates the skeleton described in BONES."""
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
    """Skins the mesh to the skeleton through its vertex groups."""
    body.parent = rig
    modifier = body.modifiers.new("Armature", "ARMATURE")
    modifier.object = rig


# ---------------------------------------------------------------------------- animation

def wave(phase, offset=0.0):
    """Sine over one loop: phase 0..1 gives one full swing."""
    return math.sin(2 * math.pi * (phase + offset))


def lift(phase, offset=0.0):
    """Positive half of a sine, 0 elsewhere: knees and elbows only bend one way."""
    return max(0.0, wave(phase, offset))


def bump(time, start, end):
    """Smooth 0 -> 1 -> 0 between two times (0..1), 0 outside: one-shot movements."""
    if time <= start or time >= end:
        return 0.0
    return math.sin(math.pi * (time - start) / (end - start))


def ramp(time, start, end):
    """Smooth 0 -> 1 between two times (0..1): 0 before, 1 after."""
    if time <= start:
        return 0.0
    if time >= end:
        return 1.0
    progress = (time - start) / (end - start)
    return progress * progress * (3 - 2 * progress)


def stride(phase, swing, knee, arm, elbow, lean, bounce):
    """Pose for a walking or running gait; legs and arms swing in opposition."""
    pose = {
        "Spine": (lean, 0, 0),
        "Chest": (lean * 0.5, wave(phase) * 6, 0),
        "Head": (-lean, 0, 0),
        "Hips": ((0, 0, 0), (0, 0, bounce * abs(wave(phase)))),
    }
    for side, offset in (("L", 0.0), ("R", 0.5)):
        sign = 1 if side == "L" else -1
        pose[f"Thigh.{side}"] = (-swing * wave(phase, offset), 0, 0)
        # The knee bends while the leg comes forward, then straightens for the landing
        pose[f"Shin.{side}"] = (knee * lift(phase, offset - 0.25) + 5, 0, 0)
        pose[f"Foot.{side}"] = (-10 * wave(phase, offset), 0, 0)
        pose[f"UpperArm.{side}"] = (swing * arm * wave(phase, offset), 0, -sign * 6)
        pose[f"Forearm.{side}"] = (-elbow, 0, 0)
    return pose


def idle(phase):
    """Breathing and a slow look around."""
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
    """Jog that matches the game's 6 m/s run."""
    return stride(phase, swing=40, knee=75, arm=0.9, elbow=75, lean=8, bounce=0.05)


def sprint(phase):
    """Longer strides, more lean and arm drive for the sprint key."""
    return stride(phase, swing=55, knee=100, arm=1.1, elbow=85, lean=16, bounce=0.07)


def push(phase):
    """Leaning into something heavy with both arms out front, short heavy steps."""
    pose = stride(phase, swing=22, knee=45, arm=0, elbow=0, lean=28, bounce=0.02)
    pose["Hips"] = ((12, 0, 0), (0, 0, -0.06))
    for side, sign in (("L", 1), ("R", -1)):
        # Arms reach forward to about chest height, even with the body leaning
        pose[f"UpperArm.{side}"] = (-95 - 3 * wave(phase), 0, -sign * 4)
        pose[f"Forearm.{side}"] = (-15, 0, 0)
        pose[f"Hand.{side}"] = (-70, 0, 0)
    pose["Head"] = (-30, 0, 0)
    return pose


def jump(time):
    """Spring, tuck in the air, brace for landing: as long as the jump's time in the air.

    The game launches the body the moment Space is pressed, so the clip starts already
    springing upwards instead of crouching first.
    """
    crouch = 0.5 * bump(time, 0.0, 0.12) + bump(time, 0.8, 1.0)
    tuck = bump(time, 0.05, 0.8)
    pose = {
        "Hips": ((10 * crouch, 0, 0), (0, 0, -0.18 * crouch)),
        "Spine": (15 * crouch + 5 * tuck, 0, 0),
        "Head": (-15 * crouch, 0, 0),
    }
    for side, sign in (("L", 1), ("R", -1)):
        # The leading leg tucks higher than the trailing one
        lead = 1.0 if side == "L" else 0.6
        pose[f"Thigh.{side}"] = (-(55 * crouch + 70 * tuck * lead), 0, 0)
        pose[f"Shin.{side}"] = (90 * crouch + 90 * tuck * lead, 0, 0)
        pose[f"Foot.{side}"] = (30 * crouch, 0, 0)
        pose[f"UpperArm.{side}"] = (40 * crouch - 120 * tuck, 0, -sign * (10 + 20 * tuck))
        pose[f"Forearm.{side}"] = (-30 - 20 * tuck, 0, 0)
    return pose


def fall(phase):
    """Arms out for balance and legs slightly bent, while airborne without jumping."""
    flail = wave(phase)
    pose = {"Spine": (-5, 0, 0), "Head": (-10, 0, 0)}
    for side, sign in (("L", 1), ("R", -1)):
        pose[f"UpperArm.{side}"] = (-20 + 10 * flail * sign, 0, -sign * (70 + 10 * flail))
        pose[f"Forearm.{side}"] = (-25, 0, 0)
        pose[f"Thigh.{side}"] = (-25 + 10 * flail * sign, 0, 0)
        pose[f"Shin.{side}"] = (40, 0, 0)
    return pose


def pick_up(time):
    """Bend down, grab with the right hand, stand back up."""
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
    """Hanging from a ledge by both hands, legs dangling and swaying a little."""
    sway = wave(phase)
    pose = {
        "Spine": (-4, 0, 0),
        "Head": (-15, 0, 0),
    }
    for side, sign in (("L", 1), ("R", -1)):
        # Arms straight up and slightly forward, hands on the edge in front of the face
        pose[f"UpperArm.{side}"] = (-165, 0, -sign * 8)
        pose[f"Forearm.{side}"] = (-10, 0, 0)
        pose[f"Hand.{side}"] = (-20, 0, 0)
        pose[f"Thigh.{side}"] = (-12 + 6 * sway, 0, 0)
        pose[f"Shin.{side}"] = (20 + 6 * sway, 0, 0)
        pose[f"Foot.{side}"] = (25, 0, 0)
    return pose


def shimmy(phase):
    """Moving sideways along a ledge, hand over hand, hips swinging with each reach."""
    pose = hang(0.0)
    reach = wave(phase)
    pose["Hips"] = ((0, 0, 8 * reach), (0, 0, 0))
    for side, sign in (("L", 1), ("R", -1)):
        # One arm bends to pull while the other reaches out along the edge
        pull = lift(phase, 0.0 if side == "L" else 0.5)
        pose[f"UpperArm.{side}"] = (-165 + 25 * pull, 0, -sign * (8 + 12 * (1 - pull)))
        pose[f"Forearm.{side}"] = (-10 - 50 * pull, 0, 0)
        pose[f"Thigh.{side}"] = (-12, 0, -sign * 8 * reach)
    return pose


def climb_up(time):
    """From hanging to standing on the ledge: pull up, push down, knee over, stand.

    The game moves the character up and over the edge during the clip, so the clip only
    poses the body: rising during the first 60%, moving forward from 45% to the end.
    """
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
        # Arms come down from overhead, then push on the ledge beside the body
        hold = 1 - push
        pose[f"UpperArm.{side}"] = (-165 * (1 - pull) * hold - 60 * pull * hold
                                    + 15 * push * (1 - stand), 0, -sign * 10 * (1 - stand))
        pose[f"Forearm.{side}"] = (-10 - 80 * pull * hold - 30 * push * (1 - stand), 0, 0)
    return pose


def wall_grip(reach):
    """Pose on a climbing wall; reach -1..1 swaps which arm and leg are high.

    Climbers move opposite limbs together: left hand up with right foot up, then the other
    pair. reach = 1 is left hand high, right knee high.
    """
    pose = {
        # Hips in close to the wall, chest leaning back a little to look up
        "Hips": ((-8, 0, 4 * reach), (0, 0, 0)),
        "Spine": (12, 0, 0),
        "Chest": (-6, 0, 0),
        "Head": (-25, 0, 0),
    }
    for side, sign in (("L", 1), ("R", -1)):
        high = reach * sign  # 1 when this arm is the high one
        pose[f"UpperArm.{side}"] = (-135 - 30 * high, 0, -sign * (20 - 8 * high))
        pose[f"Forearm.{side}"] = (-45 + 30 * high, 0, 0)
        pose[f"Hand.{side}"] = (-30, 0, 0)
        # The opposite leg steps up: bent high when this arm is low
        knee = -high
        pose[f"Thigh.{side}"] = (-40 - 35 * knee, 0, -sign * 12)
        pose[f"Shin.{side}"] = (55 + 45 * knee, 0, 0)
        pose[f"Foot.{side}"] = (-20, 0, 0)
    return pose


def wall_idle(phase):
    """Holding on to a climbing wall, breathing, one hand a little higher."""
    return wall_grip(0.4 + 0.05 * wave(phase))


def wall_up(phase):
    """Climbing up: each pair of opposite limbs reaches up in turn. One loop is two moves."""
    return wall_grip(wave(phase))


def wall_down(phase):
    """Climbing down: the same moves as climbing up, played backwards."""
    return wall_grip(wave(1.0 - phase))


# Name in the game: (pose function, seconds, loops)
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
    """Sets every bone from a {bone: rotation degrees or (rotation, location)} pose."""
    for pose_bone in rig.pose.bones:
        pose_bone.rotation_euler = (0, 0, 0)
        pose_bone.location = (0, 0, 0)
    for bone, value in pose.items():
        rotation, location = value if isinstance(value[0], tuple) else (value, (0, 0, 0))
        pose_bone = rig.pose.bones[bone]
        pose_bone.rotation_euler = [math.radians(angle) for angle in rotation]
        # Pose-bone locations are in the bone's own axes; Hips points up, so its Y is world Z
        pose_bone.location = (location[0], location[2], -location[1])


def bake_action(rig, name, pose_at, seconds, loops):
    """Keys every bone on every frame of one animation, into its own action."""
    action = bpy.data.actions.new(name)
    action.use_fake_user = True
    rig.animation_data_create().action = action
    frames = round(seconds * FPS)
    for frame in range(frames + 1):
        progress = frame / frames
        # Loops end where they start; one-shots run from the start pose to the end pose
        apply_pose(rig, pose_at(progress % 1.0 if loops else progress))
        for pose_bone in rig.pose.bones:
            pose_bone.keyframe_insert("rotation_euler", frame=frame)
            pose_bone.keyframe_insert("location", frame=frame)
    return action


def animate(rig):
    """Creates every animation in ANIMATIONS as an action on the rig."""
    for name, (pose_at, seconds, loops) in ANIMATIONS.items():
        bake_action(rig, name, pose_at, seconds, loops)
    rig.animation_data.action = bpy.data.actions["Idle"]


def export(rig):
    """Writes the rig, its mesh and every action to the .glb."""
    bpy.ops.object.select_all(action="SELECT")
    bpy.context.view_layer.objects.active = rig
    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    bpy.ops.export_scene.gltf(filepath=str(OUTPUT), export_format="GLB",
                              export_animations=True, export_animation_mode="ACTIONS",
                              export_force_sampling=True, export_frame_step=1)


def build():
    """Builds the whole rigged, animated mannequin in an empty scene."""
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
