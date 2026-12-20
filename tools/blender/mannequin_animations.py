"""The mannequin's animations, as poses over each clip's progress from 0 to 1.

Distances match the game: the run and sprint feet stay planted at the speeds PlayerState moves
the character, hands hang on a ledge HANDS_ABOVE_FEET above the feet and BODY_TO_WALL in front
(Ledge), grip a wall BODY_TO_WALL in front (WallFinder) while it climbs at WALL_CLIMB_SPEED
(ClimbControl), and the climb up follows ClimbPath. Clips keep the character in place.
"""

import math
from dataclasses import dataclass

from mathutils import Matrix, Vector

import mannequin_body as body
from mannequin_rig import Pose, Reach, Swing

FPS = 30
RUN_SPEED = 6.0
SPRINT_SPEED = 9.6
HANDS_ABOVE_FEET = 2.0
LEDGE_WALL = 0.3
CLIMB_WALL = 0.4
WALL_CLIMB_SPEED = 0.8
STAND_PAST_EDGE = 0.5
RISE_END = 0.6
ADVANCE_START = 0.45
SIDES = (("L", 1), ("R", -1))


def wave(phase, offset=0.0):
    return math.sin(2 * math.pi * (phase + offset))


def smooth(value):
    value = min(max(value, 0.0), 1.0)
    return value * value * (3 - 2 * value)


def as_vector(value):
    return Vector(value) if isinstance(value, (tuple, list, Vector)) else value


def track(time, keys, loop=False):
    """A smooth curve through (time, value) keys, values numbers or points."""
    keys = [(when, as_vector(value)) for when, value in keys]
    if loop:
        keys = [(keys[-2][0] - 1, keys[-2][1])] + keys + [(keys[1][0] + 1, keys[1][1])]
    else:
        keys = [keys[0]] + keys + [keys[-1]]
        time = min(max(time, keys[1][0]), keys[-2][0])
    index = next(i for i in range(1, len(keys) - 2) if time <= keys[i + 1][0])
    (t0, p0), (t1, p1), (t2, p2), (t3, p3) = keys[index - 1:index + 3]
    span = t2 - t1
    tangent1 = (p2 - p0) * (span / max(t2 - t0, 1e-6))
    tangent2 = (p3 - p1) * (span / max(t3 - t1, 1e-6))
    s = (time - t1) / span
    return ((2 * s ** 3 - 3 * s ** 2 + 1) * p1 + (s ** 3 - 2 * s ** 2 + s) * tangent1
            + (-2 * s ** 3 + 3 * s ** 2) * p2 + (s ** 3 - s ** 2) * tangent2)


def rest(name, side=1):
    return Vector(tuple(float(x) for x in body.leg(side)[name]))


ANKLE_FROM_BALL = rest("ankle") - rest("ball")
ANKLE_FROM_HEEL = rest("ankle") - rest("heel")
HEEL_TO_BALL = rest("ball").y - rest("heel").y


def pitch_matrix(degrees):
    return Matrix.Rotation(math.radians(degrees), 3, "X")


def knee_pole(side, ankle, out=0.15):
    return Vector((side * out + ankle.x, ankle.y - 1.0, 0.55))


def stand_legs(pose, bend_height=0.0):
    for name, side in SIDES:
        ankle = rest("ankle", side)
        pose.limbs[f"Leg.{name}"] = Reach(ankle, knee_pole(side, ankle))
    pose.hips.z += bend_height


@dataclass
class Gait:
    """A run, from running biomechanics: how fast the ground goes by, one stride's time, the
    share of it a foot is down, where the heel lands, the swinging thigh's angle from vertical
    and the knee's bend over the stride (degrees, forward positive), how the foot lands and
    pushes off, and how the body and arms move."""
    speed: float
    seconds: float
    contact: float
    touchdown: float
    thigh: tuple
    knee: tuple
    strike: float
    push_off: float
    lean: float
    drop: float
    bounce: float
    arm_back: float
    arm_front: float
    elbow_back: float
    elbow_front: float
    fist: float
    width: float = 0.06
    elbows_out: float = 8.0
    twist: float = 7.0

    @property
    def stance_length(self):
        return self.speed * self.seconds * self.contact


RUN = Gait(speed=RUN_SPEED, seconds=0.64, contact=0.2, touchdown=-0.34,
           thigh=((0.2, -32), (0.28, -38), (0.36, -39), (0.44, -33), (0.5, -18), (0.56, 5),
                  (0.62, 32), (0.69, 54), (0.76, 60), (0.84, 53), (0.92, 44), (1.0, 36)),
           knee=((0.2, 10), (0.28, 12), (0.36, 18), (0.44, 35), (0.5, 95), (0.56, 128),
                 (0.62, 120), (0.69, 88), (0.76, 42), (0.82, 18), (0.9, 10), (1.0, 10)),
           strike=-10, push_off=50, lean=34, drop=0.05, bounce=0.045, arm_back=-50,
           arm_front=50, elbow_back=90, elbow_front=105, fist=0.85, width=0.05,
           elbows_out=10, twist=8)
SPRINT = Gait(speed=SPRINT_SPEED, seconds=0.58, contact=0.15, touchdown=-0.34,
              thigh=((0.15, -34), (0.23, -40), (0.31, -40), (0.39, -33), (0.45, -16),
                     (0.51, 8), (0.57, 36), (0.64, 60), (0.71, 66), (0.8, 57), (0.9, 45),
                     (1.0, 36)),
              knee=((0.15, 10), (0.23, 14), (0.31, 22), (0.39, 45), (0.45, 105),
                    (0.51, 135), (0.57, 128), (0.64, 95), (0.71, 50), (0.78, 22), (0.88, 10),
                    (1.0, 10)),
              strike=-6, push_off=55, lean=40, drop=0.05, bounce=0.045, arm_back=-60,
              arm_front=60, elbow_back=90, elbow_front=100, fist=0.85, width=0.05,
              elbows_out=10, twist=10)
PUSH = Gait(speed=1.3, seconds=1.2, contact=0.55, touchdown=-0.3,
            thigh=((0.55, -24), (0.72, 0), (0.88, 22), (1.0, 20)),
            knee=((0.55, 25), (0.7, 58), (0.85, 30), (1.0, 8)),
            strike=-8, push_off=40, lean=0, drop=0.1, bounce=0.012, arm_back=0, arm_front=0,
            elbow_back=0, elbow_front=0, fist=0, width=0.12)
THIGH_LENGTH = (rest("knee") - rest("hip")).length
SHIN_LENGTH = (rest("ankle") - rest("knee")).length


def stance_foot(gait, progress):
    """The ankle and foot pitch while the foot is down, rolling off the toes."""
    heel_y = gait.touchdown + gait.stance_length * progress
    pitch = track(progress, ((0, gait.strike), (0.3, 0.0), (0.55, 6.0), (1.0, gait.push_off)))
    if pitch < 0:
        heel = Vector((0, heel_y, rest("heel").z))
        ankle = heel + pitch_matrix(pitch) @ ANKLE_FROM_HEEL
    else:
        ball = Vector((0, heel_y + HEEL_TO_BALL, rest("ball").z))
        ankle = ball + pitch_matrix(pitch) @ ANKLE_FROM_BALL
    return ankle, pitch


def gait_hips(gait, phase):
    """The hips' offset: lowest in the middle of each foot's contact, highest in flight."""
    middle = gait.contact * 0.4
    return Vector((0.012 * math.cos(2 * math.pi * (phase - middle)), 0.0,
                   -gait.drop - gait.bounce * math.cos(4 * math.pi * (phase - middle))))


def swing_ankle(gait, phase):
    """Where the thigh and knee angles put the swinging ankle, under the moving hips."""
    thigh = math.radians(track(phase, gait.thigh))
    shin = thigh - math.radians(track(phase, gait.knee))
    hip = rest("hip") + gait_hips(gait, phase)
    return Vector((0, hip.y - THIGH_LENGTH * math.sin(thigh) - SHIN_LENGTH * math.sin(shin),
                   hip.z - THIGH_LENGTH * math.cos(thigh) - SHIN_LENGTH * math.cos(shin)))


def gait_foot(gait, phase):
    """The ankle, foot pitch and toe bend over a whole stride: planted while down, then
    swinging by the stride's joint angles, eased into the lift-off and landing positions."""
    if phase <= gait.contact:
        ankle, pitch = stance_foot(gait, phase / gait.contact)
        return ankle, pitch, max(pitch, 0.0)
    lift, _ = stance_foot(gait, 1.0)
    land, _ = stance_foot(gait, 0.0)
    ease = smooth((phase - gait.contact) / (1 - gait.contact))
    ankle = (swing_ankle(gait, phase)
             + (lift - swing_ankle(gait, gait.contact)) * (1 - ease)
             + (land - swing_ankle(gait, 1.0)) * ease)
    pitch = track(phase, ((gait.contact, gait.push_off), (0.35, gait.push_off + 10),
                          (0.55, 30.0), (0.75, 0.0), (0.88, -12.0), (1.0, gait.strike)))
    return ankle, pitch, 10.0


def gait_legs(pose, gait, phase):
    for name, side in SIDES:
        leg_phase = (phase + (0.0 if name == "L" else 0.5)) % 1.0
        ankle, pitch, toes = gait_foot(gait, leg_phase)
        ankle.x = side * gait.width
        pose.limbs[f"Leg.{name}"] = Reach(ankle, knee_pole(side, ankle, 0.04))
        pose.feet[name] = (pitch, 0.0, side * 5)
        pose.turn(f"Toe.{name}", x=toes)


def gait_pose(gait, phase):
    """A run: the pelvis turns with the forward leg and the chest against it, the head stays
    level, and each arm swings with the opposite leg, further back than forward."""
    pose = Pose()
    pose.hips = gait_hips(gait, phase)
    stride = math.cos(2 * math.pi * phase)
    middle = gait.contact * 0.4
    pose.hips_turn = (gait.lean * 0.35, -5 * math.cos(2 * math.pi * (phase - middle)),
                      -gait.twist * stride)
    pose.turn("Spine", x=gait.lean * 0.35, y=0.8 * gait.twist * stride)
    pose.turn("Chest", x=gait.lean * 0.3, y=0.9 * gait.twist * stride)
    pose.turn("Neck", x=-gait.lean * 0.15, y=-0.3 * gait.twist * stride)
    pose.turn("Head", x=-gait.lean * 0.3, y=-0.4 * gait.twist * stride)
    gait_legs(pose, gait, phase)
    for name, side in SIDES:
        back = math.cos(2 * math.pi * (phase + (0.0 if name == "L" else 0.5)))
        middle_swing = (gait.arm_front + gait.arm_back) / 2
        reach = (gait.arm_front - gait.arm_back) / 2
        middle_bend = (gait.elbow_front + gait.elbow_back) / 2
        bend_range = (gait.elbow_front - gait.elbow_back) / 2
        pose.limbs[f"Arm.{name}"] = Swing(swing=middle_swing - reach * back,
                                          spread=gait.elbows_out - 5 * back,
                                          bend=middle_bend - bend_range * back)
        pose.turn(f"Shoulder.{name}", z=4 * back)
        pose.curl(name, gait.fist)
    return pose


def run(phase):
    return gait_pose(RUN, phase)


def sprint(phase):
    return gait_pose(SPRINT, phase)


def idle(phase):
    breath = wave(phase)
    pose = Pose()
    pose.hips = Vector((0.012 * wave(phase, 0.25), 0, -0.012 + 0.003 * breath))
    pose.hips_turn = (0, 1.5 * wave(phase, 0.25), 0)
    pose.turn("Spine", x=1.5 + breath, z=-1.5 * wave(phase, 0.25))
    pose.turn("Chest", x=-1.5 * breath)
    pose.turn("Head", x=2 * breath, y=7 * wave(phase, 0.15))
    stand_legs(pose)
    for name, side in SIDES:
        pose.limbs[f"Arm.{name}"] = Swing(swing=4 + 2 * breath, spread=9, bend=14)
        pose.turn(f"Shoulder.{name}", x=-3 + breath)
        pose.curl(name, 0.25, thumb=0.15)
    return pose


def push(phase):
    pose = Pose()
    pose.hips = Vector((0.02 * wave(phase), -0.05,
                        -PUSH.drop + PUSH.bounce * math.cos(4 * math.pi * phase)))
    pose.hips_turn = (22, 0, -5 * math.cos(2 * math.pi * phase))
    pose.turn("Spine", x=12, y=3 * math.cos(2 * math.pi * phase))
    pose.turn("Chest", x=6)
    pose.turn("Neck", x=-18)
    pose.turn("Head", x=-20)
    gait_legs(pose, PUSH, phase)
    for name, side in SIDES:
        shove = 0.025 * wave(phase, 0.0 if name == "L" else 0.5)
        hand = Vector((side * 0.2, -0.62 - shove, 1.2))
        pose.limbs[f"Arm.{name}"] = Reach(hand, Vector((side * 0.7, -0.2, 0.8)))
        pose.turn(f"Hand.{name}", x=-65)
        pose.turn(f"Shoulder.{name}", z=-side * 8)
        pose.curl(name, 0.05)
    return pose


def jump(time):
    tuck = track(time, ((0, 0.0), (0.12, 0.2), (0.4, 1.0), (0.65, 0.8), (1.0, 0.15)))
    reach = track(time, ((0, 0.6), (0.2, 1.0), (0.55, 0.7), (1.0, 0.3)))
    pose = Pose()
    pose.hips_turn = (6 * tuck, 0, 0)
    pose.turn("Spine", x=8 * tuck)
    pose.turn("Head", x=-10 * tuck)
    for name, side in SIDES:
        lead = 1.0 if name == "L" else 0.65
        pose.limbs[f"Leg.{name}"] = Swing(swing=10 + 70 * tuck * lead, spread=4,
                                          bend=15 + 95 * tuck * lead)
        pose.feet[name] = (track(time, ((0, 45.0), (0.4, 20.0), (1.0, 10.0))), 0, 0)
        pose.limbs[f"Arm.{name}"] = Swing(swing=40 + 90 * reach, spread=25 + 15 * reach,
                                          bend=30 + 20 * tuck)
        pose.curl(name, 0.3)
    return pose


def fall(phase):
    pose = Pose()
    pose.turn("Spine", x=-6)
    pose.turn("Head", x=-12)
    for name, side in SIDES:
        flail = wave(phase, 0.0 if name == "L" else 0.5)
        pose.limbs[f"Arm.{name}"] = Swing(swing=25 + 15 * flail, spread=65 + 10 * flail,
                                          bend=35 + 10 * flail)
        pose.limbs[f"Leg.{name}"] = Swing(swing=25 + 15 * flail, spread=6, bend=50 - 15 * flail)
        pose.feet[name] = (20, 0, 0)
        pose.curl(name, 0.35)
    return pose


def pick_up(time):
    reach = smooth(time / 0.45) * (1 - smooth((time - 0.6) / 0.4))
    grab = smooth((time - 0.35) / 0.15)
    pose = Pose()
    pose.turn("Spine", x=35 * reach)
    pose.turn("Chest", x=18 * reach, y=-8 * reach)
    pose.turn("Neck", x=-8 * reach)
    pose.turn("Head", x=-12 * reach)
    pose.limbs["Arm.R"] = Swing(swing=55 * reach, spread=6, bend=12 + 10 * (1 - reach))
    pose.limbs["Arm.L"] = Swing(swing=8, spread=14, bend=35 * reach + 12)
    pose.curl("R", 0.2 + 0.6 * grab * (1 - smooth((time - 0.9) / 0.1)))
    pose.curl("L", 0.25)
    stand_legs(pose, -0.3 * reach)
    return pose


def ledge_hands(pose):
    for name, side in SIDES:
        wrist = Vector((side * 0.21, -LEDGE_WALL - 0.015, HANDS_ABOVE_FEET + 0.02))
        pose.limbs[f"Arm.{name}"] = Reach(wrist, wrist + Vector((side * 0.5, 0.6, -0.4)))
        pose.turn(f"Hand.{name}", x=35)
        pose.turn(f"Shoulder.{name}", x=14)
        pose.curl(name, 0.55, thumb=0.3)


def hang_body(pose, sway):
    pose.hips = Vector((0, -0.17, 0.12))
    pose.hips_turn = (-6 + 2 * sway, 0, 0)
    pose.turn("Spine", x=-3)
    pose.turn("Chest", x=-4)
    pose.turn("Neck", x=-8)
    pose.turn("Head", x=-12)
    for name, side in SIDES:
        pose.limbs[f"Leg.{name}"] = Swing(swing=10 + 5 * sway, spread=4, bend=22 + 6 * sway)
        pose.feet[name] = (30, 0, 0)


def hang(phase):
    pose = Pose()
    hang_body(pose, wave(phase))
    ledge_hands(pose)
    return pose


def shimmy(phase):
    pose = Pose()
    hang_body(pose, 0.0)
    pose.hips.x = 0.05 * wave(phase)
    pose.hips_turn = (-6, -4 * wave(phase), 0)
    for name, side in SIDES:
        step = smooth(phase * 2 % 1.0) if (phase < 0.5) == (name == "L") else 0.0
        lift = math.sin(math.pi * step)
        wrist = Vector((side * (0.21 + 0.05 * lift) + 0.04 * wave(phase), -LEDGE_WALL - 0.015,
                        HANDS_ABOVE_FEET + 0.02 + 0.03 * lift))
        pose.limbs[f"Arm.{name}"] = Reach(wrist, wrist + Vector((side * 0.5, 0.6, -0.4)))
        pose.turn(f"Hand.{name}", x=35 - 25 * lift)
        pose.turn(f"Shoulder.{name}", x=14)
        pose.curl(name, 0.55 - 0.35 * lift, thumb=0.3)
        pose.limbs[f"Leg.{name}"] = Swing(swing=10, spread=4 + 10 * wave(phase) * side,
                                          bend=22)
    return pose


def climb_origin(time):
    """Where ClimbPath has moved the feet, from the hanging position, facing the wall."""
    rise = smooth(time / RISE_END)
    advance = smooth((time - ADVANCE_START) / (1 - ADVANCE_START))
    return Vector((0, -(LEDGE_WALL + STAND_PAST_EDGE) * advance, HANDS_ABOVE_FEET * rise))


def climb_up(time):
    """Pulls up, presses over the edge, brings the right knee onto it and stands, the hands
    staying on the ledge until they let go."""
    origin = climb_origin(time)
    top = HANDS_ABOVE_FEET
    stand = Vector((0, -(LEDGE_WALL + STAND_PAST_EDGE), top))
    hips_world = track(time, ((0, (0, -0.17, 0.12)), (0.25, (0, -0.21, 0.62)),
                              (0.45, (0, -0.12, 1.15)), (0.62, (0, -0.4, 1.42)),
                              (0.8, (0, -0.66, top - 0.3)), (1.0, stand)))
    pose = Pose()
    pose.hips = hips_world - origin
    lean = track(time, ((0, -6.0), (0.25, 5.0), (0.45, 38.0), (0.62, 30.0), (0.8, 12.0),
                        (1.0, 0.0)))
    pose.hips_turn = (lean, 0, 0)
    pose.turn("Spine", x=lean * 0.4)
    pose.turn("Head", x=track(time, ((0, -20.0), (0.4, -25.0), (0.7, -10.0), (1.0, 0.0))))
    let_go = smooth((time - 0.47) / 0.15)
    for name, side in SIDES:
        on_ledge = Vector((side * 0.21, -LEDGE_WALL - 0.015, top + 0.02))
        beside = hips_world + Vector((side * 0.23, 0.0, 0.92))
        wrist = on_ledge.lerp(beside, let_go) - origin
        elbows_up = track(time, ((0, -0.4), (0.3, -0.1), (0.45, 0.6), (0.7, 0.2), (1.0, -0.5)))
        pose.limbs[f"Arm.{name}"] = Reach(wrist, wrist + Vector((side * 0.5, 0.7, elbows_up)))
        pose.turn(f"Hand.{name}", x=35 * (1 - let_go) - 40 * track(
            time, ((0, 0.0), (0.35, 0.0), (0.5, 1.0), (0.62, 1.0), (0.8, 0.0))))
        pose.turn(f"Shoulder.{name}", x=14 * (1 - let_go))
        pose.curl(name, 0.55 * (1 - let_go) + 0.25 * let_go, thumb=0.3)
    right = track(time, ((0, (-0.1, -0.2, 0.24)), (0.25, (-0.1, -0.27, 0.86)),
                         (0.45, (-0.1, -0.27, 1.6)), (0.52, (-0.1, -0.27, top + 0.14)),
                         (0.58, (-0.1, -0.44, top + 0.15)), (0.64, (-0.1, -0.5, top + 0.085)),
                         (0.82, (-0.1, -0.5, top + 0.085)),
                         (0.92, (-0.11, -0.72, top + 0.16)), (1.0, stand + rest("ankle", -1))))
    left = track(time, ((0, (0.1, -0.2, 0.24)), (0.3, (0.1, -0.27, 0.88)),
                        (0.5, (0.1, -0.22, 1.38)), (0.64, (0.1, -0.1, 1.65)),
                        (0.72, (0.1, -0.16, top + 0.16)), (0.8, (0.1, -0.55, top + 0.2)),
                        (0.88, (0.11, -0.76, top + 0.085)),
                        (1.0, stand + rest("ankle"))))
    for name, side, ankle in (("R", -1, right), ("L", 1, left)):
        local = ankle - origin
        pose.limbs[f"Leg.{name}"] = Reach(local, knee_pole(side, local, 0.1))
        on_top = ankle.z > top + 0.05
        pose.feet[name] = (0.0 if on_top else 25.0, 0, 0)
    return pose


def wall_hold(pose, hands, feet, look):
    pose.hips.y = -0.13
    pose.hips.z = -0.02
    pose.hips_turn = (-4, 0, 0)
    pose.turn("Spine", x=-4)
    pose.turn("Chest", x=-3)
    pose.turn("Neck", x=-12, y=look * 0.4)
    pose.turn("Head", x=-14, y=look * 0.6)
    for name, side in SIDES:
        wrist = hands[name]
        pose.limbs[f"Arm.{name}"] = Reach(wrist, wrist + Vector((side * 0.3, 0.3, -0.9)))
        pose.turn(f"Hand.{name}", x=25)
        pose.curl(name, 0.6, thumb=0.35)
        ankle = feet[name]
        pose.limbs[f"Leg.{name}"] = Reach(ankle, ankle + Vector((side * 0.9, -0.4, 0.35)))
        pose.feet[name] = (8, 0, side * 15)
        pose.turn(f"Toe.{name}", x=-8)


WALL_HAND_Y = -CLIMB_WALL + 0.035
WALL_FOOT_Y = -CLIMB_WALL + 0.17
CLIMB_SECONDS = 1.2
HAND_HIGH, FOOT_HIGH = 1.82, 0.62
PLANTED = 0.6
CLIMB_TRAVEL = WALL_CLIMB_SPEED * CLIMB_SECONDS * PLANTED


def limb_height(phase, high):
    """A hand or foot planted on the wall while the body climbs past it, then reaching up."""
    if phase < PLANTED:
        return high - CLIMB_TRAVEL * phase / PLANTED
    reach = smooth((phase - PLANTED) / (1 - PLANTED))
    return high - CLIMB_TRAVEL + CLIMB_TRAVEL * reach


def reaching(phase):
    return phase >= PLANTED


def wall_climb(phase):
    pose = Pose()
    hands, feet = {}, {}
    look = 0.0
    for name, side in SIDES:
        hand_phase = (phase + (0.0 if name == "L" else 0.5)) % 1.0
        foot_phase = (phase + (0.55 if name == "L" else 0.05)) % 1.0
        out = 0.04 * math.sin(math.pi * smooth((hand_phase - PLANTED) / (1 - PLANTED)))
        hands[name] = Vector((side * (0.24 + out), WALL_HAND_Y - out,
                              limb_height(hand_phase, HAND_HIGH)))
        feet[name] = Vector((side * 0.16, WALL_FOOT_Y + out,
                             limb_height(foot_phase, FOOT_HIGH)))
        if reaching(hand_phase):
            look = side * 25 * math.sin(math.pi * (hand_phase - PLANTED) / (1 - PLANTED))
    wall_hold(pose, hands, feet, look)
    pose.hips.x = 0.045 * wave(phase, 0.3)
    pose.hips_turn = (-4, 3 * wave(phase, 0.3), 4 * wave(phase))
    return pose


def wall_idle(phase):
    breath = 0.006 * wave(phase)
    hands = {"L": Vector((0.24, WALL_HAND_Y, 1.8 + breath)),
             "R": Vector((-0.23, WALL_HAND_Y, 1.52 + breath))}
    feet = {"L": Vector((0.16, WALL_FOOT_Y, 0.2)), "R": Vector((-0.16, WALL_FOOT_Y, 0.48))}
    pose = Pose()
    wall_hold(pose, hands, feet, 6 * wave(phase, 0.25))
    pose.hips.z += breath
    return pose


def wall_down(phase):
    return wall_climb(1.0 - phase)


ANIMATIONS = {
    "Idle": (idle, 3.0, True),
    "Run": (run, RUN.seconds, True),
    "Sprint": (sprint, SPRINT.seconds, True),
    "Push": (push, 1.2, True),
    "Fall": (fall, 0.8, True),
    "Jump": (jump, 1.0, False),
    "PickUp": (pick_up, 0.8, False),
    "Hang": (hang, 2.0, True),
    "Shimmy": (shimmy, 0.9, True),
    "ClimbUp": (climb_up, 1.0, False),
    "ClimbWallIdle": (wall_idle, 2.0, True),
    "ClimbWallUp": (wall_climb, CLIMB_SECONDS, True),
    "ClimbWallDown": (wall_down, CLIMB_SECONDS, True),
}
