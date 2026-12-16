# SM3

An unofficial PC launcher for a 2007 mobile phone game. It runs your own copy of the
Spider-Man 3 phone game (Java, 352 x 416, version 1.0.6) on Windows, in wide screen, with
PC keys, controllers and a list of old bugs fixed.

![Swinging between the buildings, in wide screen](docs/screenshots/swing.jpg)

**This is a fan project. It is not made, approved or supported by Sony, Marvel or the makers
of the game. All names and the game's artwork belong to their owners. The game is not
included, and neither are any of its picture or sound files: you need your own copy. Please do
not ask where to download it.**

The project is free and takes no money.

## Download

Get `SM3-1.3-windows.zip` from the [Releases](../../releases) page, unzip it and start
`SM3.exe`. Nothing has to be installed.

1. Press **Choose game file...** and pick your own game `.jar`. The choice is remembered.
2. Press **Play**.

Windows may say "Windows protected your PC" the first time, as it does for any small program
without a paid certificate: **More info**, then **Run anyway**.

## What it does

| On the phone | On the PC with SM3 |
|---|---|
| ![The phone's narrow screen](docs/screenshots/phone.jpg) | ![The same place in wide screen](docs/screenshots/wide.jpg) |

**Screen**
- Wide screen that shows more of the level, not a stretched picture
- Full screen and a choice of window sizes
- Smooth motion (60 pictures a second) or the game's own pace

**Controls**
- Keyboard keys you can change
- Xbox, PlayStation and most other controllers, with rumble on Xbox controllers
- The hints in the game show the buttons of whatever you are playing with
- Jump and Up are two separate keys. On walls, Up and Down climb and Jump jumps off

**Game**
- Every setting is inside the game's own menus, in its own lettering and six languages
- Music and effects volume
- Your own, more detailed pictures, if you have or make them (see `textures/READ ME.txt`)
- Actions: *Quick* shortens the waits before a jump, a web and a raised gun. The animations
  and the running and jumping speed stay as they were. *Original* plays exactly as on the phone

## New moves

The phone game never had these. Each one is taught once, in the game, the first time it can be
used. Settings > Display > New moves switches them off.

| Move | How |
|---|---|
| Ground slam | In the air, hold Down and press A: a web from each hand, then feet first into the ground |
| Wall web | With a webbed enemy further away: towards him + A webs him to the next wall |
| Pull | With a webbed enemy further away: away from him + A pulls him over, dazed |
| Lamp hang | With a webbed enemy near a street lamp: Up + A hangs him from it in a cocoon |
| Slam into another | With a webbed enemy on one side and a second enemy on the other: away from the webbed one + A throws him over the head into the second |
| Ceiling takedown | Under a ceiling with an enemy below: E pulls him up and leaves him there in a cocoon |

![The ground slam](docs/screenshots/slam.jpg)
![An enemy hanging from a street lamp](docs/screenshots/lamp.jpg)
![An enemy webbed to a wall](docs/screenshots/wallweb.jpg)
![The ceiling takedown](docs/screenshots/takedown.jpg)

## More pictures

![A fight on a roof](docs/screenshots/fight.jpg)
![Climbing a wall](docs/screenshots/wall.jpg)
![The Display page in the game's own menu](docs/screenshots/settings.jpg)

*The wide screenshots show redrawn pictures from a `textures` folder. Those are not part of
this project; without them the game looks as it did on the phone.*

## Bugs fixed

- The web no longer stays in the air for ever with the player stuck holding it
- A web ball no longer hangs in mid-air and pulls the next swing to it
- Swing, dive and web now work in the air while left or right is held
- An enemy standing on exactly the same spot no longer makes both unable to hit each other
- A move that would end inside a building now stops in front of it
- Enemies shoot from as far as they did on the phone, not from half a wide screen away
- The main menu list scrolls properly on a wide screen

Your game file is never changed: the fixes are applied in memory while it runs.

## Keys

| Key | What it does |
|---|---|
| Arrow keys | move, climb, menus |
| S or Space | jump, swing, jump off a wall |
| A or Enter | punch, shoot web, OK |
| E | ceiling takedown |
| D | the word at the bottom left (Select, Skip, Play) |
| Esc | pause; Back in menus |
| F11 | full screen |
| F12 | save a picture of the screen |

| Controller | What it does |
|---|---|
| Stick or D-pad | move, climb |
| A (Cross) | jump, swing |
| X (Square) | punch, shoot web |
| RB (R1) | ceiling takedown |
| B (Circle) | back |
| Y (Triangle) | skip |
| Start (Options) | pause |

Save games are in `Saved Games\SM3` in your Windows user folder, so a newer version keeps them.

## Branches

Each version has its own branch: `web-1`, then `web-2`, and so on.

| Branch | Version |
|---|---|
| `web-1` | 1.2, the first public version |
| `web-2` | 1.3, new moves |

## Building

You need Windows and a Java JDK, version 22 or newer, on the PATH (or set `JDK_HOME`).

- `run.bat` starts it from the sources.
- `build.bat` makes `dist\SM3` with `SM3.exe` and its own Java inside.

How it works: `src\javax\microedition` is a small version of the phone's Java library written
for the PC, and `src\pc` holds everything that is new. `GameLoader` adjusts the game while it
loads, `Fixes` holds the bug fixes, `Moves` the new moves, `Input` the keys and `Pads` the controllers.

## Found a bug?

Open an issue with the level, what you were doing and, if you can, a picture (F12).

## Thanks

Ans-kun, HNNobody, Claude