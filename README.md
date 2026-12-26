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

Get `SM3-1.8-windows.zip` from the [Releases](../../releases) page, unzip it and start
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
- 60 pictures a second, and everybody glides from one pose to the next. Or the game's own pace

**Controls**
- Keyboard keys you can change
- Xbox, PlayStation and most other controllers, with rumble on Xbox controllers
- The hints in the game show the buttons of whatever you are playing with
- Jump and Up are two separate keys. On walls, Up and Down climb and Jump jumps off

**Game**
- Every setting is inside the game's own menus, in its own lettering and six languages
- Three ways to play: the original game, the original with your own pictures, or everything new
- Easy, Normal and Hard
- Music and effects volume
- A short health bar with the score, the enemies beaten and the time beside it
- Your own, more detailed pictures, if you have or make them (see `textures/READ ME.txt`)
- Actions: *Quick* shortens the waits before a jump, a web and a raised gun. The animations
  and the running and jumping speed stay as they were. *Original* plays exactly as on the phone

## New moves

The phone game never had these. Each one is taught once, in the game, the first time it can be
used. Settings > Display > New moves switches them off. The whole list is in
[docs/MOVES.md](docs/MOVES.md) and in the game under **Moves**.

Most of them are bought with skill points in the pause menu, under **Moves and skills**.
Hands, webs, takedowns, dodges and special moves have their own buttons: A, D, E, W and Q. Near an enemy the game shows which
moves can be done now, with the buttons.

| | |
|---|---|
| Dodges | Rolls, flips and spins on W, in the air and on the ground |
| Combos | Moves run into one another: spider sting with a swing kick or a bite, flip kick, maximum spider, swing a webbed enemy or a thing around; they work with nobody near too |
| Send it back | The spider-sense warns of rockets and bombs; D webs them and returns them to the sender. On a wall or a ceiling he leaps clear |
| Both suits | Suplex (E), leg sweep (Down + A), throw a bench or crate (E beside it), ground slam (in the air, Down + D), web strike (towards him + E), web a big man's feet (Down + D), let yourself down from a ceiling (Down + D) |
| Red suit: ties them up | Web yank, two at once, the spider-sense counter, over his back, web blast (full WEB bar, Q), web up, web to the wall, hang from a street lamp |
| Black suit: hits hard | Venom spikes (in the air, Q), spike burst (Q), both with a full SPIKES bar, spikes all around, rage (full bar, Right + Q), ground pound, smash and web to the wall, ceiling smash |
| Keeping it fair | Strong moves need a full bar or cost health, repeated throws are blocked, some men tear the web, witnesses call the others |
| Gang leaders | Some levels have a leader with his own health bar |
| Bosses | The Goblin, Sandman and Venom have new moves and weak points, and there is a last fight against all three |
| After a boss | He dances |

The black suit's moves show a little blood on the ground, never on him.
Settings > Display > Blood switches it off. The game decides which suit he wears in each level;
once the story is finished, holding Q changes it at any time.

![The ground slam](docs/screenshots/slam.jpg)
![An enemy hanging from a street lamp](docs/screenshots/lamp.jpg)
![An enemy webbed to a wall](docs/screenshots/wallweb.jpg)
![The ceiling takedown](docs/screenshots/takedown.jpg)
![The ground pound of the black suit](docs/screenshots/pound.jpg)
![An enemy webbed up by the red suit](docs/screenshots/webup.jpg)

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
- He no longer keeps walking after the key was let go
- Enemies shoot from as far as they did on the phone, not from half a wide screen away
- The main menu list scrolls properly on a wide screen

Your game file is never changed: the fixes are applied in memory while it runs.

## Keys

| Key | What it does |
|---|---|
| Arrow keys | move, climb, menus |
| S or Space | jump, swing, jump off a wall |
| A or Enter | punch; OK in menus |
| D | web and the web moves; in menus the word at the bottom left (Select, Skip, Play) |
| E | takedowns and the special moves |
| W | dodge: rolls, flips and spins |
| Q | special moves that use a bar; hold it to change the suit, when the story is finished |
| Esc | pause; Back in menus |
| F11 | full screen |
| F12 | save a picture of the screen |

| Controller | What it does |
|---|---|
| Stick or D-pad | move, climb |
| A (Cross) | jump, swing; OK in menus |
| X (Square) | punch |
| B (Circle) | web; back in menus |
| Y (Triangle) | takedown; skip in menus |
| RB (R1) | dodge |
| RT (R2) | special moves |
| LB (L1) | the other suit, when the story is finished |
| Start (Options) | pause |

Save games are in `Saved Games\SM3` in your Windows user folder, so a newer version keeps them.

## Branches

Each version has its own branch: `web-1`, then `web-2`, and so on.

| Branch | Version |
|---|---|
| `web-1` | 1.2, the first public version |
| `web-2` | 1.3, new moves |
| `web-3` | 1.4, a red and a black set of moves, new health strip |
| `web-4` | 1.5, hands, webs and takedowns on their own buttons, combos, rockets, venom moves |
| `web-5` | 1.6, suplex, web blast, leg sweep, throwing benches and crates, boss fights with new moves, gang leaders, alarms, a price for strong moves |
| `web-6` | 1.8, 60 pictures a second with smooth movements, skill tree, difficulties, dodges, moves that run into one another. Before that 1.7, red suit moves from the films, new web strike and flips, spin aside in the air, suit change with Q, perch, web on the feet, a Goblin who flies and fights with his hands, a one-minute bomb, defeated enemies stay |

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