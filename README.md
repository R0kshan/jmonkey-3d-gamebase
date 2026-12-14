# A game base for a 3D game using JMonkey

## 🟢 Status: In Development

## Context
I started this project to learn and experiment with game development using [JMonkey Engine](https://jmonkeyengine.org/). 

## Run

Run `org.project.r0kshan.Gamebase`. The game opens on a main menu: start a new game, load or delete one of your saved games, change the graphics and audio settings, or quit. In game, Escape pauses and lets you save; each game keeps its own save slot.
On macOS, do not pass `-XstartOnFirstThread`: the game does not need it.

## Starting a new game from this base

This repository is a starter project: copy it, then replace the demo's content with your game's.
The code stays direct, so each change is made in place. These are the places to change:

| What | Where |
|---|---|
| The game's name (window title, settings and save folder) | `Gamebase.NAME` |
| What the player can do, and its default bindings | `GameAction` |
| The character's model, speeds and capsule | the constants at the top of `player/PlayerState` |
| The character's animation clip names | `character/CharacterClip` |
| The ground material and the lights | the constants at the top of `SceneState` |
| The kinds of object in the world | `interactables/InteractableType` |
| Where the objects go | `interactables/InteractableLayout` |
| The music and sound effects | `audio/Music` and `audio/Sound` |
| The menus, and moving between them and the game | `GameFlow` |
| What a game session holds | `GameSession` |
| What is saved, and how | `save/SaveGame` and `save/SaveGameFormat` |
| Models, materials, textures and sounds | `src/main/resources/assets/` |

The rest (input and gamepads, menus, settings, save slots, physics, climbing, interaction) is
reusable as it is.

## Objective

My goal for the initial development of this 3D game base is to implement the following features: 
- Physics
- Controls and animation for a humanoid character able to interact with the environment, with
  keyboard and mouse or a gamepad, rebindable in Settings > Controls
- A basic settings menu

> More features may be added later on, such as a randomized landscape.

### Software Design Objectives 

- A codebase that adheres to software design principles, as well as JMonkey Engine philosophy and best practices
- Maintainability & Clean Code
- Performance testing & profiling (in game: F6 toggles the detailed profiler, F5 the stats overlay)

## Credits

- Controller layouts: [SDL_GameControllerDB](https://github.com/mdqinc/SDL_GameControllerDB),
  shipped unmodified as `src/main/resources/input/gamecontrollerdb.txt` under the zlib license
  (`gamecontrollerdb-LICENSE.txt` beside it).
