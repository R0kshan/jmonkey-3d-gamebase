# A game base for a 3D game using JMonkey

## 🟢 Status: In Development

## Context
I started this project to learn and experiment with game development using [JMonkey Engine](https://jmonkeyengine.org/). 

## Run

Run `org.project.r0kshan.Gamebase`. The game opens on a main menu: start a new game, load or delete one of your saved games, change the graphics and audio settings, or quit. In game, Escape pauses and lets you save; each game keeps its own save slot.
On macOS, do not pass `-XstartOnFirstThread`: the game does not need it.

## Objective

My goal for the initial development of this 3D game base is to implement the basic and common features of a 3D video game : 
- Physics
- Controls and animation for a humanoid character able to interact with the environment, with
  keyboard and mouse or a gamepad, rebindable in Settings > Controls
- A basic settings menu


### Software Design Objectives 

- A codebase that adheres to software design principles, as well as JMonkey Engine philosophy and best practices
- Maintainability & Clean Code
- Performance testing & profiling (in game: F6 toggles the detailed profiler, F5 the stats overlay)

## Credits

- Controller layouts: [SDL_GameControllerDB](https://github.com/mdqinc/SDL_GameControllerDB),
  shipped unmodified as `src/main/resources/input/gamecontrollerdb.txt` under the zlib license
  (`gamecontrollerdb-LICENSE.txt` beside it).
- Character and animations: [Universal Animation Library](https://quaternius.com/packs/universalanimationlibrary.html)
  by Quaternius, CC0 (`Models/Mannequin/Mannequin-LICENSE.txt` beside the model), fitted to the
  game by `tools/blender/import_mannequin.py`.
- Scenery: [Stylized Nature MegaKit](https://quaternius.itch.io/stylized-nature-megakit) by
  Quaternius, CC0 (`Models/Nature/Nature-LICENSE.txt` beside the models), copied by
  `tools/assets/import_nature_kit.py`.
