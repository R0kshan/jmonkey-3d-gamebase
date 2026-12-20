"""The mannequin's skeleton, and posing it.

A pose places the hips, turns the spine, head, hands, fingers and toes in their own axes, and
reaches each arm and leg to a point with two-bone inverse kinematics, so feet stay planted on the
ground and hands on a ledge. Positions are in model space: metres, the feet on the origin, facing
-Y, the left side towards +X.

Bone axes, for turns:
    spine, neck, head: +X leans forward, +Y turns left, +Z bends right
    shoulders: +X shrugs up, +Z pulls back (left) or forward (right)
    hands and fingers: +X curls towards the palm; toes: +X bends them up
"""

import math
from dataclasses import dataclass, field

import bpy
from mathutils import Euler, Matrix, Vector

import mannequin_body as body

LIMBS = {"Arm": ("Shoulder", "UpperArm", "Forearm"), "Leg": ("Hips", "Thigh", "Shin")}
SIDES = {"L": 1, "R": -1}
FINGER_NAMES = ("Thumb", "Index", "Middle", "Ring", "Pinky")


def point(array):
    return Vector(tuple(float(value) for value in array))


def hinge_axis(root, joint, end):
    return (joint - root).cross(end - joint).normalized()


def z_for_x(head, tail, x_axis):
    """The Z axis that gives a bone this X axis, the one it bends or curls around."""
    return x_axis.cross((tail - head).normalized())


def spine_bones():
    return {
        "Hips": ((0, 0.012, 0.93), (0, 0.008, 1.03), None, None),
        "Spine": ((0, 0.008, 1.03), (0, 0.004, 1.2), "Hips", None),
        "Chest": ((0, 0.004, 1.2), (0, 0.016, 1.44), "Spine", None),
        "Neck": ((0, 0.02, 1.45), (0, 0.008, 1.565), "Chest", None),
        "Head": ((0, 0.008, 1.565), (0, 0.006, 1.75), "Neck", None),
    }


def arm_bones(side_name, side):
    limb = {key: point(value) for key, value in body.arm(side).items()}
    points = body.hand(side)
    palm = point(points["palm"])
    elbow_axis = hinge_axis(limb["shoulder"], limb["elbow"], limb["wrist"])
    def bone(head, tail, parent, x_axis=None):
        x_axis = x_axis or (tail - head).cross(palm).normalized()
        return head, tail, parent, z_for_x(head, tail, x_axis)

    bones = {
        f"Shoulder.{side_name}": (Vector((side * 0.035, 0.02, 1.43)), limb["shoulder"], "Chest",
                                  Vector((0, 0, 1))),
        f"UpperArm.{side_name}": bone(limb["shoulder"], limb["elbow"], f"Shoulder.{side_name}",
                                      elbow_axis),
        f"Forearm.{side_name}": bone(limb["elbow"], limb["wrist"], f"UpperArm.{side_name}",
                                     elbow_axis),
        f"Hand.{side_name}": bone(limb["wrist"], point(points["knuckles"]),
                                  f"Forearm.{side_name}"),
    }
    for finger in FINGER_NAMES:
        chain = [point(joint) for joint in points["fingers"][finger]]
        parent = f"Hand.{side_name}"
        for joint in range(3):
            name = f"{finger}{joint + 1}.{side_name}"
            bones[name] = bone(chain[joint], chain[joint + 1], parent)
            parent = name
    return bones


def leg_bones(side_name, side):
    points = {key: point(value) for key, value in body.leg(side).items()}
    knee_axis = hinge_axis(points["hip"], points["knee"], points["ankle"])
    up = Vector((0, 0, 1))
    return {
        f"Thigh.{side_name}": (points["hip"], points["knee"], "Hips",
                               z_for_x(points["hip"], points["knee"], knee_axis)),
        f"Shin.{side_name}": (points["knee"], points["ankle"], f"Thigh.{side_name}",
                              z_for_x(points["knee"], points["ankle"], knee_axis)),
        f"Foot.{side_name}": (points["ankle"], points["ball"], f"Shin.{side_name}", up),
        f"Toe.{side_name}": (points["ball"], points["tip"], f"Foot.{side_name}", up),
    }


def bone_table():
    """Each bone: head, tail, parent, and the direction its Z axis points at rest."""
    bones = {name: (Vector(head), Vector(tail), parent, roll)
             for name, (head, tail, parent, roll) in spine_bones().items()}
    for side_name, side in SIDES.items():
        bones.update(arm_bones(side_name, side))
        bones.update(leg_bones(side_name, side))
    return bones


def build_armature(name):
    table = bone_table()
    data = bpy.data.armatures.new(f"{name}Rig")
    rig = bpy.data.objects.new(name, data)
    bpy.context.scene.collection.objects.link(rig)
    bpy.context.view_layer.objects.active = rig
    bpy.ops.object.mode_set(mode="EDIT")
    for bone_name, (head, tail, _, roll) in table.items():
        bone = data.edit_bones.new(bone_name)
        bone.head, bone.tail = head, tail
        if roll is not None:
            bone.align_roll(roll)
    for bone_name, (_, _, parent, _) in table.items():
        if parent:
            data.edit_bones[bone_name].parent = data.edit_bones[parent]
    bpy.ops.object.mode_set(mode="OBJECT")
    for pose_bone in rig.pose.bones:
        pose_bone.rotation_mode = "QUATERNION"
    return rig


@dataclass
class Reach:
    """An arm or leg reaching its wrist or ankle to a point, its elbow or knee towards a pole."""
    target: Vector
    pole: Vector


@dataclass
class Swing:
    """An arm or leg posed by angles from hanging straight down, turned with its parent bone.

    swing: forward in degrees; spread: away from the body; bend: the elbow or knee;
    twist: turns the elbow or knee out around the upper bone.
    """
    swing: float = 0.0
    spread: float = 0.0
    bend: float = 0.0
    twist: float = 0.0


@dataclass
class Pose:
    """Where the hips go and how they turn (world degrees: pitch, roll, yaw), the other bones'
    turns in their own axes (degrees), each limb's Reach or Swing, and each foot's world turn."""
    hips: Vector = field(default_factory=Vector)
    hips_turn: tuple = (0.0, 0.0, 0.0)
    turns: dict = field(default_factory=dict)
    limbs: dict = field(default_factory=dict)
    feet: dict = field(default_factory=dict)

    def turn(self, bone, x=0.0, y=0.0, z=0.0):
        old = self.turns.get(bone, (0.0, 0.0, 0.0))
        self.turns[bone] = (old[0] + x, old[1] + y, old[2] + z)

    def curl(self, side_name, amount, thumb=None):
        """Closes a hand: 0 is open, 1 a fist, its thumb wrapped over the curled fingers."""
        thumb = amount if thumb is None else thumb
        side = SIDES[side_name]
        for finger in FINGER_NAMES[1:]:
            for joint, angle in enumerate((85, 100, 65)):
                self.turn(f"{finger}{joint + 1}.{side_name}", angle * amount)
        self.turn(f"Thumb1.{side_name}", -30 * thumb, 0, -60 * side * thumb)
        self.turn(f"Thumb2.{side_name}", 60 * thumb)
        self.turn(f"Thumb3.{side_name}", 30 * thumb)


def rotation(degrees):
    return Euler([math.radians(angle) for angle in degrees], "XYZ").to_matrix()


def solve_two_bones(root, target, pole, upper, lower):
    """The joint, the reached end and both bones' rotations, bending towards the pole."""
    offset = target - root
    distance = min(max(offset.length, abs(upper - lower) + 1e-4), (upper + lower) * 0.9995)
    along = offset.normalized()
    end = root + along * distance
    sideways = (pole - root) - along * (pole - root).dot(along)
    sideways.normalize()
    cos_angle = (upper * upper + distance * distance - lower * lower) / (2 * upper * distance)
    sin_angle = math.sqrt(max(0.0, 1 - cos_angle * cos_angle))
    joint = root + along * upper * cos_angle + sideways * upper * sin_angle
    axis = hinge_axis(root, joint, end)
    rotations = []
    for start, stop in ((root, joint), (joint, end)):
        y_axis = (stop - start).normalized()
        rotations.append(Matrix((axis, y_axis, axis.cross(y_axis))).transposed())
    return joint, end, rotations


class Rig:
    """Turns poses into each bone's pose matrix."""

    def __init__(self, rig):
        self.rest = {bone.name: bone.matrix_local.copy() for bone in rig.data.bones}
        self.parent = {bone.name: bone.parent.name if bone.parent else None
                       for bone in rig.data.bones}
        self.length = {bone.name: bone.length for bone in rig.data.bones}
        self.order = [bone.name for bone in rig.data.bones]
        self.worst_miss = 0.0

    def local_rest(self, name):
        return self.rest[self.parent[name]].inverted() @ self.rest[name]

    def child_final(self, finals, name, basis):
        return finals[self.parent[name]] @ self.local_rest(name) @ basis

    def head_of(self, finals, name):
        return (finals[self.parent[name]] @ self.local_rest(name)).translation

    def swing_reach(self, finals, side_name, limb, spec):
        parent, upper_name, lower_name = (bone if bone == "Hips" else f"{bone}.{side_name}"
                                          for bone in LIMBS[limb])
        side = SIDES[side_name]
        frame = finals[parent].to_3x3() @ self.rest[parent].to_3x3().inverted()
        aim = rotation((-spec.swing, 0, 0)) @ rotation((0, -side * spec.spread, 0))
        upper_dir = aim @ Vector((0, 0, -1))
        hinge = aim @ Vector((-1 if limb == "Arm" else 1, 0, 0))
        hinge = Matrix.Rotation(math.radians(spec.twist * side), 3, upper_dir) @ hinge
        bend = max(spec.bend, 2.0)
        lower_dir = Matrix.Rotation(math.radians(bend), 3, hinge) @ upper_dir
        root = self.head_of(finals, upper_name)
        joint = root + frame @ upper_dir * self.length[upper_name]
        target = joint + frame @ lower_dir * self.length[lower_name]
        pole = joint + (joint - (root + target) / 2).normalized() * 0.5
        return Reach(target, pole)

    def solve_limb(self, finals, bases, pose, side_name, limb):
        _, upper_name, lower_name = LIMBS[limb]
        upper_name, lower_name = f"{upper_name}.{side_name}", f"{lower_name}.{side_name}"
        spec = pose.limbs.get(f"{limb}.{side_name}", Swing())
        if isinstance(spec, Swing):
            spec = self.swing_reach(finals, side_name, limb, spec)
        root = self.head_of(finals, upper_name)
        joint, end, (upper_rot, lower_rot) = solve_two_bones(
            root, spec.target, spec.pole, self.length[upper_name], self.length[lower_name])
        self.worst_miss = max(self.worst_miss, (end - spec.target).length)
        for name, head, turn in ((upper_name, root, upper_rot), (lower_name, joint, lower_rot)):
            finals[name] = Matrix.Translation(head) @ turn.to_4x4()
            parent_final = finals[self.parent[name]]
            bases[name] = (parent_final @ self.local_rest(name)).inverted() @ finals[name]
        return end

    def solve(self, pose):
        """Each bone's matrix_basis for this pose."""
        finals, bases = {}, {}
        hips_rest = self.rest["Hips"]
        finals["Hips"] = (Matrix.Translation(hips_rest.translation + pose.hips)
                          @ (rotation(pose.hips_turn) @ hips_rest.to_3x3()).to_4x4())
        bases["Hips"] = hips_rest.inverted() @ finals["Hips"]
        ends = {}
        for name in self.order:
            if name in finals:
                continue
            kind = name.split(".")[0]
            side_name = name.split(".")[-1]
            if kind in ("UpperArm", "Thigh"):
                limb = "Arm" if kind == "UpperArm" else "Leg"
                ends[name] = self.solve_limb(finals, bases, pose, side_name, limb)
            elif kind == "Foot":
                self.place_foot(finals, bases, pose, side_name, ends[f"Thigh.{side_name}"])
            elif kind not in ("Forearm", "Shin"):
                basis = rotation(pose.turns.get(name, (0, 0, 0))).to_4x4()
                bases[name] = basis
                finals[name] = self.child_final(finals, name, basis)
        return bases

    def place_foot(self, finals, bases, pose, side_name, ankle):
        name = f"Foot.{side_name}"
        rest = self.rest[name]
        turn = rotation(pose.feet.get(side_name, (0, 0, 0)))
        finals[name] = Matrix.Translation(ankle) @ (turn @ rest.to_3x3()).to_4x4()
        parent_final = finals[self.parent[name]]
        bases[name] = (parent_final @ self.local_rest(name)).inverted() @ finals[name]


def bake(rig, name, pose_at, frames, loops):
    """Bakes a clip: pose_at(progress) for each frame, progress from 0 to 1. Returns the action
    and how far, in metres, a hand or foot fell furthest short of where the pose reached."""
    solver = Rig(rig)
    action = bpy.data.actions.new(name)
    action.use_fake_user = True
    rig.animation_data_create().action = action
    previous = {}
    for frame in range(frames + 1):
        progress = frame / frames
        bases = solver.solve(pose_at(progress % 1.0 if loops else progress))
        for bone_name, basis in bases.items():
            pose_bone = rig.pose.bones[bone_name]
            pose_bone.matrix_basis = basis
            quaternion = pose_bone.rotation_quaternion.copy()
            if bone_name in previous and quaternion.dot(previous[bone_name]) < 0:
                quaternion.negate()
                pose_bone.rotation_quaternion = quaternion
            previous[bone_name] = quaternion
            pose_bone.keyframe_insert("rotation_quaternion", frame=frame)
            pose_bone.keyframe_insert("location", frame=frame)
    return action, solver.worst_miss
