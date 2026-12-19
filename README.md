# A game base for a 3D game using JMonkey

## 🟢 Status: In Development

## Context
I started this project to learn and experiment with game development using [JMonkey Engine](https://jmonkeyengine.org/). 

## Run

Run `org.project.r0kshan.Gamebase`. The game opens on a main menu: start a new game, load or delete one of your saved games, change the graphics and audio settings, or quit. In game, Escape pauses and lets you save; each game keeps its own save slot.
On macOS, do not pass `-XstartOnFirstThread`: the game does not need it.

### Benchmark mode

Run with `-Dgamebase.benchmark=true` to skip the menu and measure performance instead: the game
starts, the character sprints a square loop around the start, and the average, minimum and 1% low
FPS are logged before the game closes. The run lasts 30 seconds by default; set another length in
seconds with `-Dgamebase.benchmark.seconds=60`.

## Objective

My goal for the initial development of this 3D game base is to implement the basic and common features of a 3D video game : 
- Physics
- Controls and animation for a humanoid character able to interact with the environment, with
  keyboard and mouse or a gamepad, rebindable in Settings > Controls
- A basic settings menu


### Software Design Objectives 

- A codebase that adheres to software design principles, as well as JMonkey Engine philosophy and best practices
- Maintainability & Clean Code
- Performance testing & profiling: in game, F6 toggles the detailed profiler and the Performance
  overlay setting (Settings > Graphics) shows FPS and full stats; benchmark mode (see Run) logs
  average, minimum and 1% low FPS for a scripted run

## Credits

- Controller layouts: [SDL_GameControllerDB](https://github.com/mdqinc/SDL_GameControllerDB),
  shipped unmodified as `src/main/resources/input/gamecontrollerdb.txt` under the zlib license
  (`gamecontrollerdb-LICENSE.txt` beside it).
