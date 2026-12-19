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
ARM_DROP = math.radians(40)
UPPER_ARM = 0.29
FOREARM = 0.255
FINGERS = (("Index", -0.03, 0.083), ("Middle", -0.01, 0.09), ("Ring", 0.01, 0.086),
           ("Pinky", 0.029, 0.07))
FINGER_RADII = (0.0092, 0.0084, 0.0076, 0.0066)
THUMB_RADII = (0.016, 0.0115, 0.0095, 0.0078)


def vec(*xyz):
    return np.array(xyz, float)


def unit(vector):
    return vector / np.linalg.norm(vector)


def arm(side):
    """Shoulder, elbow and wrist, with the arm's direction and the way its palm faces."""
    shoulder = vec(side * 0.185, 0.012, 1.415)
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
    return {"hip": vec(side * 0.094, 0.012, 0.9), "knee": vec(side * 0.104, -0.004, 0.49),
            "ankle": vec(side * 0.112, 0.022, 0.085), "heel": vec(side * 0.112, 0.035, 0.036),
            "ball": vec(side * 0.125, -0.125, 0.024), "tip": vec(side * 0.13, -0.19, 0.02)}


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

    def blob(self, centre, radii, blend):
        centre, radii = vec(*centre), vec(*radii)
        self.items.append((ellipsoid, (centre, radii), blend, centre - radii, centre + radii))


def torso(shapes):
    shapes.blob((0, 0.008, 1.3), (0.145, 0.1, 0.15), 0.0)
    shapes.blob((0, 0.0, 1.11), (0.117, 0.083, 0.13), 0.07)
    shapes.blob((0, 0.012, 0.95), (0.128, 0.092, 0.1), 0.06)
    for side in (1, -1):
        shapes.blob((side * 0.062, 0.052, 0.89), (0.062, 0.05, 0.075), 0.035)
        shapes.blob((side * 0.072, -0.045, 1.345), (0.08, 0.035, 0.055), 0.07)
        shapes.blob((side * 0.098, 0.035, 1.27), (0.05, 0.06, 0.11), 0.05)
        shapes.blob((side * 0.055, 0.07, 1.33), (0.07, 0.035, 0.08), 0.03)
        shapes.cone((side * 0.03, 0.025, 1.47), (side * 0.17, 0.018, 1.425), 0.052, 0.052, 0.045)
    shapes.cone((0, 0.022, 1.43), (0, 0.006, 1.58), 0.06, 0.052, 0.035)
    shapes.blob((0, 0.012, 1.655), (0.077, 0.096, 0.1), 0.02)
    shapes.blob((0, -0.03, 1.59), (0.058, 0.062, 0.068), 0.03)


def arm_shapes(shapes, side):
    limb = arm(side)
    shoulder, elbow, wrist = limb["shoulder"], limb["elbow"], limb["wrist"]
    direction = limb["direction"]
    shapes.blob(shoulder + direction * 0.02 + vec(0, 0, 0.01), (0.058, 0.057, 0.06), 0.03)
    shapes.cone(shoulder + direction * 0.03, elbow, 0.047, 0.035, 0.03)
    forearm_bulk = elbow + (wrist - elbow) * 0.35
    shapes.cone(elbow, forearm_bulk, 0.036, 0.039, 0.015)
    shapes.cone(forearm_bulk, wrist, 0.039, 0.026, 0.015)
    points = hand(side)
    thumb_side = vec(0, -1, 0)
    for name, offset, _ in FINGERS:
        chain = points["fingers"][name]
        shapes.cone(wrist + direction * 0.008 + thumb_side * offset * 0.6, chain[0],
                    0.014, 0.0098, 0.012)
        for joint in range(3):
            shapes.cone(chain[joint], chain[joint + 1], FINGER_RADII[joint],
                        FINGER_RADII[joint + 1], 0.003)
    thumb = points["fingers"]["Thumb"]
    for joint in range(3):
        shapes.cone(thumb[joint], thumb[joint + 1], THUMB_RADII[joint], THUMB_RADII[joint + 1],
                    0.008 if joint == 0 else 0.003)


def leg_shapes(shapes, side):
    points = leg(side)
    hip, knee, ankle = points["hip"], points["knee"], points["ankle"]
    heel, ball, tip = points["heel"], points["ball"], points["tip"]
    thigh_middle = vec(side * 0.102, 0.003, 0.68)
    shapes.cone(hip, thigh_middle, 0.08, 0.066, 0.035)
    shapes.cone(thigh_middle, knee, 0.066, 0.048, 0.03)
    shapes.blob(vec(side * 0.106, -0.02, 0.64), (0.054, 0.05, 0.13), 0.03)
    shapes.blob(knee + vec(0, -0.02, 0.005), (0.04, 0.03, 0.04), 0.02)
    shapes.cone(knee, ankle, 0.048, 0.03, 0.02)
    shapes.blob(vec(side * 0.106, 0.03, 0.36), (0.05, 0.048, 0.11), 0.03)
    shapes.cone(ankle, heel, 0.032, 0.034, 0.015)
    for inner in (-0.02, 0.02):
        shapes.cone(heel + vec(side * inner * 0.5, 0, 0), ball + vec(side * inner, 0, 0),
                    0.033, 0.024, 0.02)
    shapes.cone(ball, tip, 0.026, 0.017, 0.012)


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
