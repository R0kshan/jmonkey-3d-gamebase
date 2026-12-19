"""The mannequin's anatomy: where its joints are, and its body as smooth blended shapes.

The body is a signed distance field: ellipsoids for muscle masses and tapered capsules for
limbs, blended together. generate_mannequin.py turns it into a surface and remeshes it into
even quads. 1 unit = 1 metre; the body stands on the origin in an A-pose, facing -Y, its left
side towards +X.
"""

import math

import numpy as np

HEIGHT = 1.75
VOXEL = 0.0035
ARM_DROP = math.radians(32)
UPPER_ARM = 0.29
FOREARM = 0.255
FINGERS = (("Index", -0.032, 0.09), ("Middle", -0.011, 0.098), ("Ring", 0.011, 0.093),
           ("Pinky", 0.031, 0.076))
FINGER_RADII = (0.0098, 0.0092, 0.0086, 0.008)
THUMB_RADII = (0.017, 0.0125, 0.0102, 0.0084)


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
        along = unit(direction + thumb_side * offset * 4.0 + palm * 0.05)
        points = [knuckle]
        for joint in range(3):
            step = unit(along + palm * 0.08 * (joint + 1))
            points.append(points[-1] + step * length / 3)
        fingers[name] = points
    base = wrist + direction * 0.012 + thumb_side * 0.016 + palm * 0.006
    thumb = [base, base + direction * 0.035 + thumb_side * 0.03 + palm * 0.012]
    thumb.append(thumb[-1] + direction * 0.03 + thumb_side * 0.022 + palm * 0.01)
    thumb.append(thumb[-1] + direction * 0.026 + thumb_side * 0.012 + palm * 0.008)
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


TORSO = (((0, 0.014, 0.95), 0.133), ((0, 0.006, 1.08), 0.128), ((0, 0.006, 1.28), 0.152),
         ((0, 0.014, 1.42), 0.132))
TORSO_DEPTH = 0.7


def torso(shapes):
    for (a, r1), (b, r2) in zip(TORSO, TORSO[1:]):
        shapes.oval(a, b, r1, r2, TORSO_DEPTH, 0.0)
    for side in (1, -1):
        shapes.blob((side * 0.055, 0.05, 0.875), (0.05, 0.042, 0.058), 0.04)
        shapes.cone((side * 0.04, 0.026, 1.48), (side * 0.175, 0.018, 1.425), 0.056, 0.052,
                    0.06)
    shapes.cone((0, 0.028, 1.4), (0, 0.034, 1.59), 0.068, 0.046, 0.045)
    shapes.oval((0, -0.012, 1.59), (0, 0.012, 1.664), 0.056, 0.088, 1.16, 0.03)
    shapes.cone((0, 0.006, 1.59), (0, -0.067, 1.548), 0.05, 0.021, 0.03)


def arm_shapes(shapes, side):
    limb = arm(side)
    shoulder, elbow, wrist = limb["shoulder"], limb["elbow"], limb["wrist"]
    direction = limb["direction"]
    shapes.blob(shoulder + direction * 0.025 + vec(0, 0, 0.012), (0.066, 0.064, 0.066), 0.045)
    shapes.cone(shoulder + direction * 0.03, elbow, 0.056, 0.041, 0.04)
    forearm_bulk = elbow + (wrist - elbow) * 0.3
    shapes.cone(elbow, forearm_bulk, 0.042, 0.045, 0.0)
    shapes.cone(forearm_bulk, wrist, 0.045, 0.03, 0.0)
    points = hand(side)
    thumb_side = vec(0, -1, 0)
    for name, offset, _ in FINGERS:
        chain = points["fingers"][name]
        shapes.cone(wrist + direction * 0.008 + thumb_side * offset * 0.6, chain[0],
                    0.014, 0.0098, 0.012)
        for joint in range(3):
            shapes.cone(chain[joint], chain[joint + 1], FINGER_RADII[joint],
                        FINGER_RADII[joint + 1], 0.003 if joint == 0 else 0.0)
    thumb = points["fingers"]["Thumb"]
    for joint in range(3):
        shapes.cone(thumb[joint], thumb[joint + 1], THUMB_RADII[joint], THUMB_RADII[joint + 1],
                    0.008 if joint == 0 else 0.0)


def leg_shapes(shapes, side):
    points = leg(side)
    hip, knee, ankle = points["hip"], points["knee"], points["ankle"]
    heel, ball, tip = points["heel"], points["ball"], points["tip"]
    thigh_middle = vec(side * 0.1, 0.0, 0.695)
    thigh_top = vec(side * 0.06, 0.02, 0.97)
    shapes.cone(thigh_top, thigh_middle, 0.076, 0.066, 0.06)
    shapes.cone(thigh_middle, knee, 0.066, 0.052, 0.0)
    calf = vec(side * 0.12, 0.022, 0.36)
    shapes.cone(knee, calf, 0.051, 0.057, 0.0)
    shapes.cone(calf, ankle, 0.057, 0.035, 0.0)
    shapes.cone(ankle, heel, 0.037, 0.038, 0.02)
    for inner in (-0.022, 0.022):
        shapes.cone(heel + vec(side * inner * 0.5, 0, 0), ball + vec(side * inner, 0, 0),
                    0.036, 0.026, 0.025)
    shapes.cone(ball, tip, 0.029, 0.019, 0.015)


def body_shapes():
    shapes = Shapes()
    torso(shapes)
    for side in (1, -1):
        arm_shapes(shapes, side)
        leg_shapes(shapes, side)
    return shapes.items


def smooth_min(a, b, blend):
    if blend <= 0:
        return np.minimum(a, b)
    weight = np.clip(0.5 + 0.5 * (b - a) / blend, 0.0, 1.0)
    return b + (a - b) * weight - blend * weight * (1.0 - weight)


def distance_field():
    """The body's signed distance on a grid of VOXEL steps, and the grid's lowest corner."""
    low = vec(-0.84, -0.26, -0.01)
    high = vec(0.84, 0.2, HEIGHT + 0.02)
    axes = [np.arange(low[i], high[i] + VOXEL, VOXEL) for i in range(3)]
    values = np.full([len(axis) for axis in axes], 1.0, np.float32)
    for shape, args, blend, box_low, box_high in body_shapes():
        margin = blend + 3 * VOXEL
        cells = tuple(slice(max(0, int((box_low[i] - margin - low[i]) / VOXEL)),
                            min(len(axes[i]), int((box_high[i] + margin - low[i]) / VOXEL) + 2))
                      for i in range(3))
        px = axes[0][cells[0]][:, None, None]
        py = axes[1][cells[1]][None, :, None]
        pz = axes[2][cells[2]][None, None, :]
        values[cells] = smooth_min(values[cells], shape(px, py, pz, *args), blend)
    soles = 0.002 - axes[2][None, None, :]
    return np.maximum(values, soles), low
