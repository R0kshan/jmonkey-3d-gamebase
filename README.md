# A game base for a 3D game using JMonkey

## 🟢 Status: In Development

## Context
I started this project to learn and experiment with game development using [JMonkey Engine](https://jmonkeyengine.org/). 

## Run

Run `org.project.r0kshan.example.Gamebase`. The game opens on a main menu: start a new game, load or delete one of your saved games, change the graphics and audio settings, or quit. In game, Escape pauses and lets you save; each game keeps its own save slot.
On macOS, do not pass `-XstartOnFirstThread`: the game does not need it.

## Starting a game from this base

The repository is a template. Everything under `org.project.r0kshan` is a generic part of the
base, except the `example` package: the demo game, and the only place with game content.

1. Copy the repository, and rename the `example` package after your game.
2. List your actions in a `ControlAction` enum, with their default bindings, and say which one
   plays each part of the player's controls (`PlayerControl`).
3. Give the base your content: your character's `CharacterModel` and `CharacterBody`, your
   objects as an `InteractableType` enum, your sounds as `AudioAsset`s, your ground material,
   and what you save as a `SaveFormat`.
4. Change the menus, the session and the assets of the example to your game's.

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
