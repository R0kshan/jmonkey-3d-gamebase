"""Builds the game's character from Quaternius's Universal Animation Library (CC0).

Imports the library's mannequin and the clips the game plays, renames them to the game's clip
names (CharacterClip) and fits them to the game: root motion is removed, as the game moves the
body; loops are retimed so the feet keep pace with the game's run, sprint, shimmy and wall-climb
speeds; and the climbing clips are placed so the hands meet ledges and walls where the game
holds the body. The distances match the game's (PlayerState, ClimbControl, Ledge, WallFinder,
ClimbPath), so change both together. Exports Models/Mannequin/Mannequin.glb.

Run from the repository root with python3 (bpy installed), with the library's
R0kshan/quaternius-universal-animation-library repository cloned next to this one, or pass the
path of its UAL1_RM.glb:
    python3 tools/blender/import_mannequin.py [UAL1_RM.glb]
"""

import sys
from dataclasses import dataclass
from pathlib import Path

import bpy
from bpy_extras import anim_utils
from mathutils import Vector

LIBRARY = Path("../quaternius-universal-animation-library/Unreal-Godot/UAL1_RM.glb")
OUTPUT = Path("src/main/resources/assets/Models/Mannequin/Mannequin.glb")
ROOT = "root"
ROOT_LOCATION = f'pose.bones["{ROOT}"].location'
GRIP = ("middle_01_l", "middle_01_r")
HOLDS = ("middle_01_l", "middle_01_r", "ball_l", "ball_r")

RUN_SPEED = 6.0
SPRINT_SPEED = 9.6
SHIMMY_SPEED = 1.2
WALL_CLIMB_SPEED = 0.8
HANDS_ABOVE_FEET = 2.0
LEDGE_BODY_TO_WALL = 0.3
STAND_PAST_EDGE = 0.5
WALL_BODY_TO_WALL = 0.4
CLIMB_SECONDS = 1.0
RISE_END = 0.6
ADVANCE_START = 0.45

GROUND, LEDGE, WALL, CLIMB_UP = "ground", "ledge", "wall", "climb up"


@dataclass(frozen=True)
class Clip:
    """A library clip the game plays: the speed its feet must keep or its length, and where
    the game holds the body while it plays."""
    source: str
    speed: float = 0.0
    seconds: float = 0.0
    place: str = GROUND


CLIPS = {
    "Idle": Clip("Idle_Loop"),
    "Run": Clip("Jog_Fwd_Loop"),
    "Sprint": Clip("Jog_Fwd_Loop"),
    "Push": Clip("Push_Loop"),
    "Jump": Clip("Jump_Start"),
    "Fall": Clip("Jump_Loop"),
    "PickUp": Clip("PickUp_Table"),
    "Hang": Clip("Climb_Idle_Loop", place=LEDGE),
    "Climb_Left": Clip("Climb_Left_Loop", speed=SHIMMY_SPEED, place=LEDGE),
    "Climb_Right": Clip("Climb_Right_Loop", speed=SHIMMY_SPEED, place=LEDGE),
    "StrafeLeft": Clip("Jog_Left_Loop"),
    "StrafeRight": Clip("Jog_Right_Loop"),
    "ClimbUp": Clip("ClimbLedge", seconds=CLIMB_SECONDS, place=CLIMB_UP),
    "ClimbWallIdle": Clip("Climb_Idle_Loop", place=WALL),
    "ClimbWallUp": Clip("Climb_Up_Loop", speed=WALL_CLIMB_SPEED, place=WALL),
    "ClimbWallDown": Clip("Climb_Down_Loop", speed=WALL_CLIMB_SPEED, place=WALL),
    "WalkBack": Clip("Jog_Bwd_Loop"),
}


def import_library(path):
    """The library's armature, its mannequin mesh bound to it, and its clips."""
    bpy.ops.wm.read_factory_settings(use_empty=True)
    bpy.ops.import_scene.gltf(filepath=str(path))
    rig = next(obj for obj in bpy.data.objects if obj.type == "ARMATURE")
    for obj in list(bpy.data.objects):
        if obj is not rig and obj.parent is not rig:
            bpy.data.objects.remove(obj)
    return rig


def curves(action):
    return anim_utils.action_get_channelbag_for_slot(action, action.slots[0]).fcurves


def frame_range(action):
    start, end = action.frame_range
    return int(start), int(end)


def root_motion(action):
    """Where the library's root motion takes the body at each frame of a clip."""
    root = [curve for curve in curves(action) if curve.data_path == ROOT_LOCATION]
    start, end = frame_range(action)
    return [Vector([root[axis].evaluate(frame) for axis in range(3)])
            for frame in range(start, end + 1)]


def remove_root(action):
    for curve in [curve for curve in curves(action) if curve.data_path.startswith(
            f'pose.bones["{ROOT}"]')]:
        curves(action).remove(curve)


def rest_root(rig):
    root = rig.pose.bones[ROOT]
    root.location = (0, 0, 0)
    root.rotation_quaternion = (1, 0, 0, 0)
    root.scale = (1, 1, 1)


def mean_position(rig, action, bones, first_only=False):
    """The average position of some bones over a clip, or on its first frame, with the root
    at rest."""
    rig.animation_data.action = action
    rest_root(rig)
    start, end = frame_range(action)
    frames = range(start, start + 1 if first_only else end + 1)
    total = Vector()
    for frame in frames:
        bpy.context.scene.frame_set(frame)
        for bone in bones:
            total += rig.matrix_world @ rig.pose.bones[bone].head
    return total / (len(frames) * len(bones))


def smooth_step(value):
    value = min(max(value, 0.0), 1.0)
    return value * value * (3 - 2 * value)


def climb_path(progress, rise):
    """ClimbPath.position from the hanging feet to standing on top, as a Blender offset."""
    advance = smooth_step((progress - ADVANCE_START) / (1 - ADVANCE_START))
    return Vector((0, -advance * (LEDGE_BODY_TO_WALL + STAND_PAST_EDGE),
                   smooth_step(progress / RISE_END) * rise))


def ledge_offset(rig, action, first_only=False):
    """Moves the body so its higher hand grips the ledge edge where the game holds it."""
    grip = max((mean_position(rig, action, (hand,), first_only) for hand in GRIP),
               key=lambda position: position.z)
    return Vector((-grip.x, -LEDGE_BODY_TO_WALL - grip.y, HANDS_ABOVE_FEET - grip.z))


def wall_offset(rig, action):
    """Moves the body so its hands and feet touch the wall where the game holds it."""
    holds = mean_position(rig, action, HOLDS)
    return Vector((-holds.x, -WALL_BODY_TO_WALL - holds.y, 0.0))


def climb_up_offsets(rig, action, motion):
    """Per frame: the body rises with the clip's own root motion and moves over the edge with
    the game's climb path, from the hang to standing on top, less where the game has moved the
    feet by then."""
    start = ledge_offset(rig, action, first_only=True)
    end = climb_path(1, HANDS_ABOVE_FEET)
    rise = motion[-1].z - motion[0].z
    offsets = []
    for frame, position in enumerate(motion):
        game = climb_path(frame / (len(motion) - 1), HANDS_ABOVE_FEET)
        over = game.y / end.y
        risen = (position.z - motion[0].z) / rise
        seen = Vector((start.x * (1 - over), start.y + (end.y - start.y) * over,
                       start.z + (end.z - start.z) * risen))
        offsets.append(seen - game)
    return offsets


def key_root(action, offsets):
    start, _ = frame_range(action)
    bag = anim_utils.action_get_channelbag_for_slot(action, action.slots[0])
    for axis in range(3):
        curve = bag.fcurves.new(ROOT_LOCATION, index=axis, group_name=ROOT)
        for frame, offset in enumerate(offsets):
            curve.keyframe_points.insert(start + frame, offset[axis]).interpolation = "LINEAR"


def retime(action, factor):
    """Plays a clip factor times faster."""
    start, end = frame_range(action)
    for curve in curves(action):
        for key in curve.keyframe_points:
            key.co.x = start + (key.co.x - start) / factor
            key.handle_left.x = start + (key.handle_left.x - start) / factor
            key.handle_right.x = start + (key.handle_right.x - start) / factor
    action.frame_start, action.frame_end = start, start + (end - start) / factor
    action.use_frame_range = True


def speed_factor(clip, motion):
    fps = bpy.context.scene.render.fps
    seconds = (len(motion) - 1) / fps
    if clip.speed:
        # Total path length for looping clips, not net displacement
        total = sum((motion[i+1] - motion[i]).length for i in range(len(motion)-1))
        avg_speed = total / seconds if seconds > 0 else 0
        return clip.speed / avg_speed if avg_speed > 0 else 1.0
    return seconds / clip.seconds if clip.seconds else 1.0


def build_clip(rig, name, clip):
    source = bpy.data.actions[clip.source]
    action = source.copy()
    action.name = name
    action.use_fake_user = True
    motion = root_motion(source)
    remove_root(action)
    frames = len(motion)
    if clip.place == LEDGE:
        key_root(action, [ledge_offset(rig, action)] * frames)
    elif clip.place == WALL:
        key_root(action, [wall_offset(rig, action)] * frames)
    elif clip.place == CLIMB_UP:
        key_root(action, climb_up_offsets(rig, action, motion))
    retime(action, speed_factor(clip, motion))
    return action


def build(library):
    rig = import_library(library)
    clips = [build_clip(rig, name, clip) for name, clip in CLIPS.items()]
    for action in list(bpy.data.actions):
        if action not in clips:
            bpy.data.actions.remove(action)
    rig.animation_data.action = bpy.data.actions["Idle"]
    return rig


def export(rig):
    bpy.ops.object.select_all(action="SELECT")
    bpy.context.view_layer.objects.active = rig
    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    bpy.ops.export_scene.gltf(filepath=str(OUTPUT), export_format="GLB",
                              export_animations=True, export_animation_mode="ACTIONS",
                              export_force_sampling=True, export_frame_step=1)


def main():
    library = Path(sys.argv[-1]) if len(sys.argv) > 1 else LIBRARY
    rig = build(library)
    export(rig)
    mesh = rig.children[0].data
    triangles = sum(len(polygon.vertices) - 2 for polygon in mesh.polygons)
    print(f"Mannequin: {triangles} triangles, {len(rig.data.bones)} bones, "
          f"animations {list(CLIPS)}")


if __name__ == "__main__":
    main()
