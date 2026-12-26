"""Copies the scenery the landscape uses from Quaternius's Stylized Nature MegaKit (CC0).

Copies the kit's glTF models listed in MODELS into assets/Models/Nature, with the textures they
use resized to at most TEXTURE_SIZE pixels; textures without transparency become JPEG files.
The landscape's scatter rules (landscape.Scenery) name these models, so change both together.

Run from the repository root (Pillow installed), with R0kshan/3d-model-assets cloned next to
this repository, or pass the path of the kit's glTF folder:
    python3 tools/assets/import_nature_kit.py [path/to/glTF]
"""

import json
import shutil
import sys
from pathlib import Path

from PIL import Image

KIT = Path("../3d-model-assets/Stylized Nature MegaKit[Standard]/glTF")
OUTPUT = Path("src/main/resources/assets/Models/Nature")
LICENSE = "License_Standard.txt"
TEXTURE_SIZE = 1024
JPEG_QUALITY = 88
OPAQUE = 255

MODELS = (
    [f"CommonTree_{index}" for index in range(1, 6)]
    + [f"Pine_{index}" for index in range(1, 6)]
    + [f"TwistedTree_{index}" for index in range(1, 6)]
    + [f"DeadTree_{index}" for index in range(1, 6)]
    + [f"Rock_Medium_{index}" for index in range(1, 4)]
    + [f"Pebble_Round_{index}" for index in range(1, 6)]
    + [f"Pebble_Square_{index}" for index in range(1, 7)]
    + ["Bush_Common", "Bush_Common_Flowers", "Fern_1", "Plant_1", "Plant_1_Big", "Plant_7",
       "Plant_7_Big", "Clover_1", "Clover_2", "Flower_3_Group", "Flower_4_Group",
       "Grass_Common_Short", "Grass_Common_Tall", "Grass_Wispy_Short", "Grass_Wispy_Tall",
       "Mushroom_Common", "Mushroom_Laetiporus"]
)


def has_transparency(image):
    return image.mode in ("RGBA", "LA") and image.getchannel("A").getextrema()[0] < OPAQUE


def copy_texture(source, output):
    """Writes a texture at most TEXTURE_SIZE wide, as JPEG when it is opaque; returns its name."""
    image = Image.open(source)
    image.thumbnail((TEXTURE_SIZE, TEXTURE_SIZE), Image.Resampling.LANCZOS)
    if has_transparency(image):
        name = source.name
        image.save(output / name)
    else:
        name = source.with_suffix(".jpg").name
        image.convert("RGB").save(output / name, quality=JPEG_QUALITY)
    return name


def copy_model(kit, name, output, textures):
    model = json.loads((kit / f"{name}.gltf").read_text())
    for image in model.get("images", []):
        source = kit / image["uri"]
        if source.name not in textures:
            textures[source.name] = copy_texture(source, output)
        image["uri"] = textures[source.name]
        image["mimeType"] = "image/png" if image["uri"].endswith(".png") else "image/jpeg"
    for buffer in model["buffers"]:
        shutil.copyfile(kit / buffer["uri"], output / buffer["uri"])
    (output / f"{name}.gltf").write_text(json.dumps(model, indent=1))


def main():
    kit = Path(sys.argv[1]) if len(sys.argv) > 1 else KIT
    if OUTPUT.exists():
        shutil.rmtree(OUTPUT)
    OUTPUT.mkdir(parents=True)
    textures = {}
    for name in MODELS:
        copy_model(kit, name, OUTPUT, textures)
    shutil.copyfile(kit.parent / LICENSE, OUTPUT / "Nature-LICENSE.txt")
    size = sum(path.stat().st_size for path in OUTPUT.iterdir())
    print(f"Nature: {len(MODELS)} models, {len(textures)} textures, {size / 1e6:.1f} MB")


if __name__ == "__main__":
    main()
