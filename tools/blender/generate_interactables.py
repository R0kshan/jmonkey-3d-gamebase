"""Generates the low-poly physics test interactables as .glb files for jMonkeyEngine.

Run from the repository root, with either:
    python3 tools/blender/generate_interactables.py   (Blender as a module: pip install bpy)
    blender -b -P tools/blender/generate_interactables.py

Units are metres. Blender is Z-up; the glTF exporter converts to jME's Y-up.
Origins follow one rule (see docs/INTERACTABLES.md): interactables meant to move (dynamic
rigid bodies) have their origin at the centre of the mesh, because Bullet uses the origin as the
centre of mass; static interactables have it at the centre of their base, so placing them at
y = 0 sits them on the ground.
"""

import math
import random
from pathlib import Path

import bpy  # must come first: as a pip module, bpy is what makes bmesh and mathutils importable
import bmesh
from mathutils import Vector, noise

OUTPUT_DIR = Path("src/main/resources/assets/Models/Interactables")

# Colours (linear RGB) and roughness of the shared materials
STONE = ("Stone", (0.30, 0.29, 0.27), 0.9)
STONE_DARK = ("StoneDark", (0.18, 0.17, 0.16), 0.9)
WOOD = ("Wood", (0.42, 0.24, 0.10), 0.8)
WOOD_DARK = ("WoodDark", (0.20, 0.11, 0.05), 0.8)
METAL = ("Metal", (0.25, 0.25, 0.27), 0.5)
GOLD = ("Gold", (1.00, 0.66, 0.15), 0.3)
GEM = ("Gem", (0.10, 0.80, 0.35), 0.2)
RUBBER = ("Rubber", (0.80, 0.10, 0.08), 0.7)
CONCRETE = ("Concrete", (0.45, 0.45, 0.43), 0.95)
BRICK = ("Brick", (0.55, 0.18, 0.10), 0.9)
CLIMB_STONE = ("ClimbStone", (0.36, 0.34, 0.31), 0.9)
# Painted band along climbable top edges, so players can read where to grab
LEDGE_PAINT = ("LedgePaint", (0.95, 0.70, 0.03), 0.6)
ROCK_FACE = ("RockFace", (0.33, 0.27, 0.22), 0.95)
HOLD = ("Hold", (0.90, 0.35, 0.10), 0.7)

# Rock noise: how strongly and at what frequency the sphere is dented
ROCK_DENT_STRENGTH = 0.3
ROCK_DENT_FREQUENCY = 1.4
LOW_POLY_SUBDIVISIONS = 2  # icosphere with 80 faces

CRATE_FRAME_WIDTH = 0.08
LEDGE_BAND = 0.08  # height of the painted band at the top of climbable blocks
CRATE_PANEL_DEPTH = 0.03


# ---------------------------------------------------------------------------- scene helpers

def reset_scene():
    """Starts from an empty scene so each interactable exports alone."""
    bpy.ops.wm.read_factory_settings(use_empty=True)


def material(spec):
    """Returns the shared material for a (name, colour, roughness) spec, creating it once."""
    name, colour, roughness = spec
    existing = bpy.data.materials.get(name)
    if existing:
        return existing
    mat = bpy.data.materials.new(name)
    mat.diffuse_color = (*colour, 1.0)
    # Blender 5+ gives every new material a Principled BSDF node tree (Blender 4.x users: set
    # mat.use_nodes = True first)
    shader = mat.node_tree.nodes.get("Principled BSDF")
    shader.inputs["Base Color"].default_value = (*colour, 1.0)
    shader.inputs["Roughness"].default_value = roughness
    return mat


def object_from_bmesh(name, bm, materials):
    """Links a new flat-shaded object built from a bmesh to the scene."""
    mesh = bpy.data.meshes.new(name)
    # Hand-built faces may be wound either way; point every normal outwards
    bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
    bm.normal_update()
    bm.to_mesh(mesh)
    bm.free()
    for spec in materials:
        mesh.materials.append(material(spec))
    for polygon in mesh.polygons:
        polygon.use_smooth = False
    obj = bpy.data.objects.new(name, mesh)
    bpy.context.scene.collection.objects.link(obj)
    return obj


def export(obj):
    """Writes the object as <name>.glb in the interactables folder."""
    bpy.ops.object.select_all(action="DESELECT")
    obj.select_set(True)
    bpy.context.view_layer.objects.active = obj
    OUTPUT_DIR.mkdir(parents=True, exist_ok=True)
    bpy.ops.export_scene.gltf(filepath=str(OUTPUT_DIR / f"{obj.name}.glb"),
                              export_format="GLB", use_selection=True)


# ---------------------------------------------------------------------------- shape builders

def lathe(profile, segments, z_offset=0.0):
    """Turns a (radius, height) profile around the Z axis, capping both ends.

    A radius of 0 at either end closes it to a point instead of a cap.
    """
    bm = bmesh.new()
    rings = []
    for radius, height in profile:
        if radius == 0:
            rings.append([bm.verts.new((0, 0, height + z_offset))])
            continue
        rings.append([bm.verts.new((radius * math.cos(2 * math.pi * i / segments),
                                    radius * math.sin(2 * math.pi * i / segments),
                                    height + z_offset)) for i in range(segments)])
    for lower, upper in zip(rings, rings[1:]):
        for i in range(segments):
            j = (i + 1) % segments
            if len(lower) == 1:
                bm.faces.new((lower[0], upper[i], upper[j]))
            elif len(upper) == 1:
                bm.faces.new((lower[i], lower[j], upper[0]))
            else:
                bm.faces.new((lower[i], lower[j], upper[j], upper[i]))
    if len(rings[0]) > 1:
        bm.faces.new(list(reversed(rings[0])))
    if len(rings[-1]) > 1:
        bm.faces.new(rings[-1])
    return bm


def extrude_profile(profile, width):
    """Extrudes a closed (y, z) side profile along X, centring the base on the origin."""
    bm = bmesh.new()
    half = width / 2
    depths = [y for y, _ in profile]
    middle = (min(depths) + max(depths)) / 2
    left = [bm.verts.new((-half, y - middle, z)) for y, z in profile]
    right = [bm.verts.new((half, y - middle, z)) for y, z in profile]
    bm.faces.new(list(reversed(left)))
    bm.faces.new(right)
    count = len(profile)
    for i in range(count):
        j = (i + 1) % count
        bm.faces.new((left[i], left[j], right[j], right[i]))
    return bm


def centre_on_origin(bm, dynamic):
    """Moves the mesh so its bounding box follows the origin rule in the module docstring."""
    lows = [min(v.co[i] for v in bm.verts) for i in range(3)]
    highs = [max(v.co[i] for v in bm.verts) for i in range(3)]
    shift = Vector(-(lo + hi) / 2 for lo, hi in zip(lows, highs))
    if not dynamic:
        shift.z = -lows[2]
    bmesh.ops.translate(bm, vec=shift, verts=bm.verts)
    return bm


def box(size, center=(0, 0, 0)):
    """Axis-aligned box of the given (x, y, z) size."""
    bm = bmesh.new()
    bmesh.ops.create_cube(bm, size=1.0)
    bmesh.ops.scale(bm, vec=Vector(size), verts=bm.verts)
    bmesh.ops.translate(bm, vec=Vector(center), verts=bm.verts)
    return bm


def add_box(bm, size, center, material_index):
    """Adds an axis-aligned box to an existing bmesh, with one material for all its faces."""
    result = bmesh.ops.create_cube(bm, size=1.0)
    bmesh.ops.scale(bm, vec=Vector(size), verts=result["verts"])
    bmesh.ops.translate(bm, vec=Vector(center), verts=result["verts"])
    for face in {f for v in result["verts"] for f in v.link_faces}:
        face.material_index = material_index


def add_climb_block(bm, width, depth, height, centre_y=0.0, base=0.0):
    """Adds a stone block whose top edge carries the painted ledge band."""
    body = height - LEDGE_BAND
    add_box(bm, (width, depth, body), (0, centre_y, base + body / 2), 0)
    add_box(bm, (width, depth, LEDGE_BAND), (0, centre_y, base + body + LEDGE_BAND / 2), 1)


def dented_sphere(radius, scale, seed, dynamic):
    """Low-poly rock: an icosphere dented by noise, then squashed by scale."""
    bm = bmesh.new()
    bmesh.ops.create_icosphere(bm, subdivisions=LOW_POLY_SUBDIVISIONS, radius=radius)
    rng = random.Random(seed)
    offset = Vector((rng.uniform(0, 100), rng.uniform(0, 100), rng.uniform(0, 100)))
    for vert in bm.verts:
        dent = noise.noise(vert.co * ROCK_DENT_FREQUENCY / radius + offset)
        vert.co *= 1 + ROCK_DENT_STRENGTH * dent
        vert.co = Vector(c * s for c, s in zip(vert.co, scale))
    return centre_on_origin(bm, dynamic)


# ---------------------------------------------------------------------------- interactables

def rock(name, radius, scale, seed):
    """Static rock resting on the ground."""
    return object_from_bmesh(name, dented_sphere(radius, scale, seed, dynamic=False), [STONE])


def boulder():
    """Dynamic round rock that can roll down the ramp."""
    return object_from_bmesh("Boulder", dented_sphere(0.6, (1, 1, 0.95), 7, dynamic=True),
                             [STONE_DARK])


def crate():
    """1 m dynamic wooden crate: a dark frame around recessed lighter panels."""
    bm = box((1, 1, 1))
    inset = bmesh.ops.inset_individual(bm, faces=list(bm.faces), thickness=CRATE_FRAME_WIDTH)
    panels = [f for f in bm.faces if f not in inset["faces"]]
    for face in panels:
        face.material_index = 1
    for face in panels:
        bmesh.ops.translate(bm, vec=-face.normal * CRATE_PANEL_DEPTH, verts=face.verts)
    return object_from_bmesh("Crate", bm, [WOOD_DARK, WOOD])


def barrel():
    """Dynamic barrel with bulging staves; good for rolling and toppling tests."""
    profile = [(0.26, -0.45), (0.30, -0.25), (0.32, 0.0), (0.30, 0.25), (0.26, 0.45)]
    return object_from_bmesh("Barrel", lathe(profile, 12), [WOOD])


def ball():
    """Dynamic 0.25 m radius ball for bouncing and rolling."""
    bm = bmesh.new()
    bmesh.ops.create_uvsphere(bm, u_segments=16, v_segments=8, radius=0.25)
    return object_from_bmesh("Ball", bm, [RUBBER])


def brick():
    """Dynamic small block for stacking and tower-toppling tests."""
    return object_from_bmesh("Brick", box((0.4, 0.2, 0.2)), [BRICK])


def plank():
    """Dynamic long thin board: seesaw, bridge or lever tests."""
    return object_from_bmesh("Plank", box((2.0, 0.3, 0.08)), [WOOD])


def coin():
    """Collectible coin standing on its edge, centred, so it can spin around its up axis."""
    obj = object_from_bmesh("Coin", lathe([(0.2, -0.02), (0.2, 0.02)], 16), [GOLD])
    obj.rotation_euler = (math.pi / 2, 0, 0)
    apply_rotation(obj)
    return obj


def gem():
    """Collectible six-sided gem, centred."""
    profile = [(0, -0.2), (0.15, 0.05), (0.09, 0.15), (0, 0.15)]
    return object_from_bmesh("Gem", centre_on_origin(lathe(profile, 6), dynamic=True), [GEM])


def pillar():
    """Static 3 m pillar with base and capital, origin at its base."""
    profile = [(0.45, 0.0), (0.45, 0.2), (0.3, 0.25), (0.3, 2.75), (0.45, 2.8), (0.45, 3.0)]
    return object_from_bmesh("Pillar", lathe(profile, 8), [CONCRETE])


def ramp():
    """Static 2 m wide wedge rising 1 m over 3 m (about 18 degrees), for slope tests."""
    profile = [(0, 0), (3, 0), (3, 1)]
    return object_from_bmesh("Ramp", extrude_profile(profile, 2.0), [CONCRETE])


def steep_ramp():
    """Static wedge at 45 degrees: a character controller should slide back down it."""
    profile = [(0, 0), (1.5, 0), (1.5, 1.5)]
    return object_from_bmesh("RampSteep", extrude_profile(profile, 2.0), [CONCRETE])


def stairs(name, steps, step_height, step_depth):
    """Static stairs, for testing the character controller's step height."""
    profile = [(0, 0)]
    for i in range(steps):
        profile += [(i * step_depth, (i + 1) * step_height),
                    ((i + 1) * step_depth, (i + 1) * step_height)]
    profile.append((steps * step_depth, 0))
    return object_from_bmesh(name, extrude_profile(profile, 2.0), [CONCRETE])


def wall():
    """Static 4 m x 2 m wall, origin at the centre of its base."""
    return object_from_bmesh("Wall", box((4, 0.3, 2), center=(0, 0, 1)), [CONCRETE])


def climb_block(name, width, depth, height):
    """Static block to climb, origin at the centre of its base."""
    bm = bmesh.new()
    add_climb_block(bm, width, depth, height)
    return object_from_bmesh(name, bm, [CLIMB_STONE, LEDGE_PAINT])


def climb_tower():
    """Three 2 m tiers stepping back, each leaving a ledge with room to stand on.

    The front is -Y in Blender (+Z in jME); each tier sits on the back of the one below.
    """
    bm = bmesh.new()
    add_climb_block(bm, 4.0, 4.0, 2.0)
    add_climb_block(bm, 4.0, 2.6, 2.0, centre_y=0.7, base=2.0)
    add_climb_block(bm, 4.0, 1.3, 2.0, centre_y=1.35, base=4.0)
    return object_from_bmesh("ClimbTower", bm, [CLIMB_STONE, LEDGE_PAINT])


def rock_wall():
    """Static 6 m rock face to climb freely, with handholds and a flat top to pull up onto.

    The front (-Y in Blender, +Z in jME) is a grid pushed in and out by noise, so its faces
    stay close to vertical: a climbing surface, not ledges. The holds are rounded so their
    tops are not flat enough to count as ledges either.
    """
    width, height, depth = 6.0, 6.0, 1.2
    columns, rows = 12, 12
    bm = bmesh.new()
    rng = random.Random(11)
    offset = Vector((rng.uniform(0, 100), rng.uniform(0, 100), 0))
    front = []
    for row in range(rows + 1):
        line = []
        for column in range(columns + 1):
            x = -width / 2 + width * column / columns
            z = height * row / rows
            inner = 0 < column < columns and 0 < row < rows
            dent = noise.noise(Vector((x * 1.1, z * 1.1, 0)) + offset) if inner else 0.0
            line.append(bm.verts.new((x, -depth / 2 + 0.25 * dent, z)))
        front.append(line)
    for row in range(rows):
        for column in range(columns):
            bm.faces.new((front[row][column], front[row][column + 1],
                          front[row + 1][column + 1], front[row + 1][column]))
    back = [bm.verts.new((x, depth / 2, z)) for x, z in
            ((-width / 2, 0), (width / 2, 0), (width / 2, height), (-width / 2, height))]
    bm.faces.new(back)
    # Close the block: top, bottom and sides join the front's border to the back
    bottom_edge = front[0]
    top_edge = front[rows]
    left_edge = [line[0] for line in front]
    right_edge = [line[columns] for line in front]
    bm.faces.new(bottom_edge + [back[1], back[0]])
    top = bm.faces.new(list(reversed(top_edge)) + [back[3], back[2]])
    top.material_index = 1
    bm.faces.new(list(reversed(left_edge)) + [back[0], back[3]])
    bm.faces.new(right_edge + [back[2], back[1]])
    # Holds: a staggered grid, jittered, on the face
    for row in range(1, 10):
        for column in range(5):
            x = -2.4 + column * 1.2 + (0.6 if row % 2 else 0) + rng.uniform(-0.2, 0.2)
            z = row * 0.6 + rng.uniform(-0.15, 0.15)
            if abs(x) > width / 2 - 0.3:
                continue
            hold = bmesh.ops.create_icosphere(bm, subdivisions=1, radius=0.12)
            bmesh.ops.scale(bm, vec=Vector((1.3, 0.6, 1.0)), verts=hold["verts"])
            bmesh.ops.translate(bm, vec=Vector((x, -depth / 2 - 0.02, z)),
                                verts=hold["verts"])
            for face in {f for v in hold["verts"] for f in v.link_faces}:
                face.material_index = 2
    # The holds stick out of the front: re-centre so the base stays centred on the origin
    return object_from_bmesh("RockWall", centre_on_origin(bm, dynamic=False),
                             [ROCK_FACE, LEDGE_PAINT, HOLD])


def apply_rotation(obj):
    """Bakes the object's rotation into the mesh so the exported node is unrotated."""
    bpy.ops.object.select_all(action="DESELECT")
    obj.select_set(True)
    bpy.context.view_layer.objects.active = obj
    bpy.ops.object.transform_apply(location=False, rotation=True, scale=False)


INTERACTABLES = [
    lambda: rock("RockSmall", 0.4, (1.0, 0.8, 0.7), 1),
    lambda: rock("RockMedium", 0.9, (1.2, 1.0, 0.75), 2),
    lambda: rock("RockLarge", 1.8, (1.3, 1.0, 0.6), 3),
    boulder, crate, barrel, ball, brick, plank, coin, gem, pillar, ramp, steep_ramp,
    lambda: stairs("Stairs", 5, 0.2, 0.35),
    lambda: stairs("StairsTall", 4, 0.5, 0.5),
    wall,
    # Climbable: low enough to climb straight onto, to grab standing, to grab by jumping
    lambda: climb_block("ClimbBlockLow", 2.0, 1.5, 1.2),
    lambda: climb_block("ClimbBlock", 2.0, 2.0, 2.0),
    lambda: climb_block("LedgeWall", 8.0, 1.0, 3.2),
    climb_tower,
    rock_wall,
]


def main():
    for build in INTERACTABLES:
        reset_scene()
        obj = build()
        export(obj)
        size = tuple(round(d, 2) for d in obj.dimensions)
        print(f"{obj.name}: {len(obj.data.polygons)} faces, size {size}")


if __name__ == "__main__":
    main()
