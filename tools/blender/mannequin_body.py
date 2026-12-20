"""The mannequin's anatomy: where its joints are, and its body as one blended shape.

The body is built from pieces, one for each bone that carries flesh: head, neck, chest,
abdomen, pelvis, and for each limb its segments down to every finger joint. Each piece is a
signed distance field of ellipsoids and tapered capsules; the pieces blend into one continuous
body, softly along the trunk and limbs and only slightly between the fingers and toes so they
stay apart. generate_mannequin.py turns the body into a mesh and uses the pieces again to tell
which bones move each part of it. 1 unit = 1 metre; the body stands on the origin in an
A-pose, facing -Y, its left side towards +X.
"""

import math

import numpy as np

HEIGHT = 1.75
VOXEL = 0.0025
BODY_BLEND = 0.02
FINGER_BLEND = 0.003
ARM_DROP = math.radians(32)
UPPER_ARM = 0.29
FOREARM = 0.255
FINGERS = (("Index", -0.032, 0.09), ("Middle", -0.011, 0.098), ("Ring", 0.011, 0.093),
           ("Pinky", 0.031, 0.076))
FINGER_RADII = (0.0112, 0.0106, 0.0099, 0.0092)
THUMB_RADII = (0.015, 0.0135, 0.0118, 0.0105)


def vec(*xyz):
    return np.array(xyz, float)


def unit(vector):
    return vector / np.linalg.norm(vector)


def arm(side):
    """Shoulder, elbow and wrist, with the arm's direction and the way its palm faces."""
    shoulder = vec(side * 0.19, 0.012, 1.42)
    direction = vec(side * math.cos(ARM_DROP), 0, -math.sin(ARM_DROP))
    palm = vec(-side * math.sin(ARM_DROP), 0, -math.cos(ARM_DROP))
    elbow = shoulder + direction * UPPER_ARM + vec(0, 0.012, 0)
    wrist = elbow + direction * FOREARM + vec(0, -0.018, 0)
    return {"shoulder": shoulder, "elbow": elbow, "wrist": wrist, "direction": direction,
            "palm": palm}


def hand(side):
    """The knuckles and finger joints, from the knuckle to the tip, and the thumb's."""
    limb = arm(side)
    wrist, direction, palm = limb["wrist"], limb["direction"], limb["palm"]
    thumb_side = vec(0, -1, 0)
    fingers = {}
    for name, offset, length in FINGERS:
        knuckle = wrist + direction * 0.088 + thumb_side * offset
        along = unit(direction + thumb_side * offset * 1.5 + palm * 0.05)
        points = [knuckle]
        for joint in range(3):
            step = unit(along + palm * 0.08 * (joint + 1))
            points.append(points[-1] + step * length / 3)
        fingers[name] = points
    base = wrist + direction * 0.016 + thumb_side * 0.014 + palm * 0.012
    thumb = [base, base + direction * 0.038 + thumb_side * 0.022 + palm * 0.014]
    thumb.append(thumb[-1] + direction * 0.032 + thumb_side * 0.01 + palm * 0.012)
    thumb.append(thumb[-1] + direction * 0.026 + thumb_side * 0.003 + palm * 0.008)
    fingers["Thumb"] = thumb
    knuckles = wrist + direction * 0.088
    return {"wrist": wrist, "knuckles": knuckles, "fingers": fingers, "palm": palm}


def leg(side):
    """Hip, knee, ankle and the foot's heel, ball and toe tip."""
    return {"hip": vec(side * 0.1, 0.012, 0.9), "knee": vec(side * 0.115, -0.004, 0.49),
            "ankle": vec(side * 0.128, 0.022, 0.085), "heel": vec(side * 0.128, 0.04, 0.036),
            "ball": vec(side * 0.142, -0.13, 0.024), "tip": vec(side * 0.148, -0.205, 0.02)}


def round_cone(px, py, pz, a, b, r1, r2):
    ba = b - a
    l2 = ba @ ba
    rr = r1 - r2
    a2 = l2 - rr * rr
    il2 = 1.0 / l2
    pax, pay, paz = px - a[0], py - a[1], pz - a[2]
    y = pax * ba[0] + pay * ba[1] + paz * ba[2]
    z = y - l2
    qx, qy, qz = pax * l2 - ba[0] * y, pay * l2 - ba[1] * y, paz * l2 - ba[2] * y
    x2 = qx * qx + qy * qy + qz * qz
    y2 = y * y * l2
    z2 = z * z * l2
    k = math.copysign(1.0, rr) * rr * rr * x2
    end = np.sqrt(x2 + z2) * il2 - r2
    start = np.sqrt(x2 + y2) * il2 - r1
    side = (np.sqrt(x2 * a2 * il2) + y * rr) * il2 - r1
    return np.where(np.sign(z) * a2 * z2 > k, end,
                    np.where(np.sign(y) * a2 * y2 < k, start, side))


def squashed_cone(px, py, pz, a, b, r1, r2, depth):
    """A round cone, its cross-sections squashed from front to back by depth (under 1)."""
    return round_cone(px, a[1] + (py - a[1]) / depth, pz, a, b, r1, r2) * depth


def ellipsoid(px, py, pz, centre, radii):
    x = (px - centre[0]) / radii[0]
    y = (py - centre[1]) / radii[1]
    z = (pz - centre[2]) / radii[2]
    k0 = np.sqrt(x * x + y * y + z * z)
    k1 = np.sqrt((x / radii[0]) ** 2 + (y / radii[1]) ** 2 + (z / radii[2]) ** 2)
    return k0 * (k0 - 1.0) / np.maximum(k1, 1e-9)


class Shapes:
    """The body's shapes, each with how softly it blends into the ones before it."""

    def __init__(self):
        self.items = []

    def cone(self, a, b, r1, r2, blend):
        a, b = vec(*a), vec(*b)
        low = np.minimum(a - r1, b - r2)
        high = np.maximum(a + r1, b + r2)
        self.items.append((round_cone, (a, b, r1, r2), blend, low, high))

    def oval(self, a, b, r1, r2, depth, blend):
        a, b = vec(*a), vec(*b)
        low = np.minimum(a - r1, b - r2)
        high = np.maximum(a + r1, b + r2)
        self.items.append((squashed_cone, (a, b, r1, r2, depth), blend, low, high))

    def blob(self, centre, radii, blend):
        centre, radii = vec(*centre), vec(*radii)
        self.items.append((ellipsoid, (centre, radii), blend, centre - radii, centre + radii))


SIDES = (("L", 1), ("R", -1))


def head(shapes):
    shapes.oval((0, -0.012, 1.575), (0, 0.006, 1.66), 0.06, 0.088, 1.12, 0.0)
    shapes.blob((0, -0.034, 1.545), (0.044, 0.04, 0.034), 0.03)


def neck(shapes):
    shapes.cone((0, 0.02, 1.43), (0, 0.016, 1.58), 0.05, 0.044, 0.0)


def chest(shapes):
    shapes.oval((0, 0.008, 1.12), (0, 0.006, 1.33), 0.118, 0.165, 0.7, 0.0)
    shapes.oval((0, 0.006, 1.33), (0, 0.014, 1.42), 0.165, 0.15, 0.7, 0.0)
    for side in (1, -1):
        shapes.blob((side * 0.075, -0.055, 1.345), (0.088, 0.042, 0.065), 0.05)
        shapes.cone((side * 0.04, 0.026, 1.48), (side * 0.155, 0.018, 1.435), 0.058, 0.05, 0.05)
        shapes.blob((side * 0.1, 0.035, 1.27), (0.05, 0.056, 0.1), 0.04)


def abdomen(shapes):
    shapes.oval((0, 0.01, 0.99), (0, 0.008, 1.14), 0.118, 0.112, 0.8, 0.0)


def pelvis(shapes):
    shapes.oval((0, 0.014, 0.94), (0, 0.01, 1.01), 0.12, 0.105, 0.8, 0.0)
    for side in (1, -1):
        shapes.cone((side * 0.045, 0.014, 0.95), (side * 0.082, 0.012, 0.885), 0.084, 0.08,
                    0.04)
        shapes.blob((side * 0.054, 0.05, 0.9), (0.05, 0.042, 0.058), 0.04)


def upper_arm(shapes, side):
    limb = arm(side)
    shoulder, elbow, direction = limb["shoulder"], limb["elbow"], limb["direction"]
    shapes.blob(shoulder + direction * 0.03, (0.07, 0.068, 0.07), 0.0)
    shapes.cone(shoulder + direction * 0.04, elbow, 0.056, 0.042, 0.04)
    shapes.blob(shoulder + direction * 0.15 + vec(0, -0.016, 0), (0.056, 0.045, 0.05), 0.03)


def forearm(shapes, side):
    limb = arm(side)
    elbow, wrist = limb["elbow"], limb["wrist"]
    bulk = elbow + (wrist - elbow) * 0.3
    shapes.blob(elbow, (0.042, 0.042, 0.042), 0.0)
    shapes.cone(elbow, bulk, 0.043, 0.05, 0.0)
    shapes.cone(bulk, wrist, 0.05, 0.03, 0.0)


def palm(shapes, side):
    limb = arm(side)
    wrist, direction = limb["wrist"], limb["direction"]
    points = hand(side)
    thumb_side = vec(0, -1, 0)
    shapes.blob(wrist, (0.028, 0.028, 0.028), 0.0)
    for name, offset, _ in FINGERS:
        shapes.cone(wrist + direction * 0.008 + thumb_side * offset * 0.6,
                    points["fingers"][name][0], 0.016, 0.0115, 0.014)


def finger_joint(shapes, side, finger, joint):
    chain = hand(side)["fingers"][finger]
    radii = THUMB_RADII if finger == "Thumb" else FINGER_RADII
    shapes.cone(chain[joint], chain[joint + 1], radii[joint], radii[joint + 1], 0.0)


def thigh(shapes, side):
    points = leg(side)
    middle = vec(side * 0.102, 0.0, 0.68)
    shapes.cone(points["hip"] + vec(0, 0, -0.03), middle, 0.056, 0.066, 0.0)
    shapes.cone(middle, points["knee"] + vec(0, 0, 0.04), 0.066, 0.045, 0.0)
    shapes.blob(vec(side * 0.106, -0.022, 0.66), (0.055, 0.045, 0.13), 0.03)


def shin(shapes, side):
    points = leg(side)
    knee, ankle = points["knee"], points["ankle"]
    calf = vec(side * 0.12, 0.022, 0.36)
    shapes.blob(knee, (0.046, 0.046, 0.046), 0.0)
    shapes.blob(knee + vec(0, -0.032, 0.01), (0.03, 0.019, 0.032), 0.01)
    shapes.cone(knee, calf, 0.044, 0.05, 0.0)
    shapes.cone(calf, ankle, 0.05, 0.031, 0.0)
    shapes.blob(vec(side * 0.118, 0.034, 0.37), (0.043, 0.04, 0.09), 0.03)


def foot(shapes, side):
    points = leg(side)
    ankle, heel, ball = points["ankle"], points["heel"], points["ball"]
    shapes.blob(ankle, (0.036, 0.036, 0.036), 0.0)
    shapes.cone(ankle, heel, 0.036, 0.038, 0.02)
    shapes.blob(vec(side * 0.135, -0.04, 0.06), (0.036, 0.065, 0.03), 0.03)
    for inner in (-0.022, 0.0, 0.022):
        shapes.cone(heel + vec(side * inner * 0.5, 0, 0), ball + vec(side * inner, 0, 0),
                    0.036, 0.03, 0.03)


def toes(shapes, side):
    points = leg(side)
    for inner in (-0.022, 0.0, 0.022):
        shapes.cone(points["ball"] + vec(side * inner, 0, 0),
                    points["tip"] + vec(side * inner * 0.8, 0.025, 0), 0.026, 0.018, 0.02)


def pieces():
    """Each piece: the bone it follows, its shapes, and how softly it blends into the body."""
    built = {}

    def piece(bone, build, *args, blend=BODY_BLEND):
        shapes = Shapes()
        build(shapes, *args)
        built[bone] = (shapes.items, blend)

    piece("Head", head)
    piece("Neck", neck)
    piece("Chest", chest)
    piece("Spine", abdomen)
    piece("Hips", pelvis)
    for name, side in SIDES:
        piece(f"UpperArm.{name}", upper_arm, side)
        piece(f"Forearm.{name}", forearm, side)
        piece(f"Hand.{name}", palm, side)
        for finger in ("Thumb",) + tuple(finger for finger, _, _ in FINGERS):
            for joint in range(3):
                piece(f"{finger}{joint + 1}.{name}", finger_joint, side, finger, joint,
                      blend=FINGER_BLEND)
        piece(f"Thigh.{name}", thigh, side)
        piece(f"Shin.{name}", shin, side)
        piece(f"Foot.{name}", foot, side)
        piece(f"Toe.{name}", toes, side, blend=FINGER_BLEND)
    return built


def smooth_min(a, b, blend):
    if blend <= 0:
        return np.minimum(a, b)
    weight = np.clip(0.5 + 0.5 * (b - a) / blend, 0.0, 1.0)
    return b + (a - b) * weight - blend * weight * (1.0 - weight)


def piece_distance(items, px, py, pz):
    """A piece's signed distance at the given points."""
    values = np.full(np.broadcast_shapes(px.shape, py.shape, pz.shape), 1.0, np.float32)
    for shape, args, blend, _, _ in items:
        values = smooth_min(values, shape(px, py, pz, *args), blend)
    return values


def distance_field():
    """The whole body's signed distance on a grid of VOXEL steps, and the grid's corner."""
    built = pieces().values()
    margin = BODY_BLEND + 4 * VOXEL
    low = np.min([box_low for items, _ in built for *_, box_low, _ in items], axis=0) - margin
    high = np.max([box_high for items, _ in built for *_, box_high in items], axis=0) + margin
    axes = [np.arange(low[i], high[i] + VOXEL, VOXEL) for i in range(3)]
    values = np.full([len(axis) for axis in axes], 1.0, np.float32)
    for items, blend in built:
        piece_low = np.min([box_low for *_, box_low, _ in items], axis=0) - margin
        piece_high = np.max([box_high for *_, box_high in items], axis=0) + margin
        start = np.maximum(((piece_low - low) / VOXEL).astype(int), 0)
        stop = np.minimum(((piece_high - low) / VOXEL).astype(int) + 1, values.shape)
        region = tuple(slice(first, last) for first, last in zip(start, stop))
        piece = piece_distance(items, axes[0][region[0], None, None],
                               axes[1][None, region[1], None], axes[2][None, None, region[2]])
        values[region] = smooth_min(values[region], piece, blend)
    soles = 0.002 - axes[2][None, None, :]
    return np.maximum(values, soles), low
