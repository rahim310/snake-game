# Snake

A feature-rich desktop Snake game built in Java (Swing/AWT). It features smooth sub-cell gliding animations, custom pixel-art menus, procedural maze generation, layered sound effects, and competitive AI opponents on a 20×20 grid.

## Screenshots

| Main Menu | Endless Mode |
| :---: | :---: |
| ![Main Menu](screenshots/mainMenu.png) | ![Endless Mode](screenshots/endless.png) |

| Challenge Mode | Free For All |
| :---: | :---: |
| ![Challenge Mode](screenshots/challenge.png) | ![Free For All](screenshots/freeForAll.png) |

## Features

* **3 Distinct Game Modes:** Endless (with mix-and-match modifiers), Challenge (procedural mazes), and Free For All (shrinking-arena battle royale).
* **Smooth Rendering:** Sub-cell gliding movement, scrolling body and rotating corner sprites, animated death shakes and explosions, pulsing flag glow, drifting fog-of-war (wrapping seamlessly across edges when Wrap Edges is enabled), a wandering decorative menu snake, and graceful vector fallbacks if any asset is missing.
* **Smart AI:** BFS-based pathfinding (`Pathfinder`), food-racing Nemesis AI (`RivalAI`) that avoids poison apples and takes opportunistic traps, and territory-evaluating Battle Royale AI (`BattleAI`) with configurable difficulty.
* **Responsive Controls:** 2-step input buffer for rapid turns (including pre-buffering during the 3-second countdown), full mouse and keyboard navigation across every menu, and automatic pause when the window loses focus.
* **Async Audio:** Background-loaded `.wav` sound effects with  logarithmic volume scaling.
* **Persistent Storage:** Automatically saves settings (`settings.txt`) and separate high scores for every Endless modifier combination (`best_scores.txt`), flushing on game over, returning to menu, and window close.

## Game Modes

### 1. Endless

Classic snake starting at length 3 in the center of the board. Movement begins at `200 ms`/step and accelerates by `0.25 ms` per point down to `100 ms`/step at normal (`100%`) speed. Obstacles spawn dynamically as you eat, 1 per apple for the first 10 apples, then 1 every 2 apples (capped at 30), while always avoiding edges, portal neighbors, and a 3-cell safe radius around your head, and never walling off any reachable cell.

Customize your run with any combination of modifiers:

* **Nemesis (`N`):** Spawns an AI rival that races you for food and raises active food on the board from 1 to 2 apples. Trapping it or forcing it into your body awards `+50` points, it respawns after 20 ticks. The nemesis uses a fixed skill level (unaffected by the AI Difficulty setting).
* **Portals (`P`):** Color-coded linked portals (up to 5 color pairs) teleport snakes across the board. You start with 1 pair, every 5 apples you eat adds another pair and relocates all portals (deferring relocation until no snake body or gliding tail is crossing a portal).
* **Wrap edges (`W`):** Connects opposite edges of the grid so snakes can pass through walls (also wraps fog visibility, food spacing, obstacle placement checks, and Nemesis vision/pathfinding).
* **Fog (`F`):** Drifting mist restricts visibility to a 6-cell radius around your head. Also limits Nemesis AI vision to food and the player within the same 6-cell radius.

### 2. Challenge

Navigate a randomly mirrored procedural maze from a straight 5-cell starting corridor to the glowing flag at `180 ms`/step (scaled by Speed). There is no food or score, the run waits for your first directional input before moving and compares your step count against the optimal shortest path.

* **Easy:** Open ground with many routes and no dead ends.
* **Medium:** Loops and wider corners with no dead ends.
* **Hard:** Long winding maze with no dead ends.
* **Kaizo:** A single 1-cell-wide winding corridor with no mercy.
* **Fog (`F`):** Optional modifier that tightens visibility to a 5-cell radius.

### 3. Free For All

Last snake standing against 3 AI snakes (**Red**, **Gold**, and **Purple**) at `180 ms`/step (scaled by Speed) in an arena starting with 20 obstacles. There is no food, portals, wrap, fog, or respawning.

* **Growth on Elimination:** Forcing or trapping another snake into a fatal crash grows the killer's snake by 1 segment. Simultaneous head-on collisions eliminate both snakes.
* **Tiered AI Opponents:** Red is the sharpest, Gold is moderate, and Purple is the most error-prone, all three are scaled by the **AI difficulty** setting.
* **Shrinking Arena:** Walls close in on a real-time millisecond timer (unaffected by the Speed setting) down to a minimum `2×2` final arena. A flashing red border warns for the final 2 seconds before each shrink. Any snake with a segment outside the remaining floor is crushed (the player is checked first if everyone is crushed together).

## Items & Scoring (Endless)

Food avoids dead-end cells (requires at least 2 open neighbors) and tries to stay at least 10 cells from other active food.

| Item / Event | Effect |
| --- | --- |
| **Apple** | `+10` points, grows snake by `1` |
| **Golden Apple** | `+25` points, grows snake by `2` (`10%` spawn chance) |
| **Poison Apple** | `-15` points (score floor `0`), shrinks snake by `1` or cancels 1 pending growth (minimum length `2`). `15%` chance to spawn after you eat an apple, existing poison apples clear when you eat a regular or golden apple. Rivals also shrink if they eat one. |
| **Nemesis Kill** | `+50` points for trapping the rival or causing it to crash into your body (head-on collisions kill both with no bonus) |

Each Endless modifier combination keeps its own entry in `best_scores.txt` (e.g., `endless`, `endless+nemesis+portals`). Setting a new best during a run still counts as `New best` on Game Over even if a poison apple lowers your final score.

## Controls

### Gameplay

| State | Key | Action |
| --- | --- | --- |
| **Playing** | `Arrow Keys` / `W A S D` | Steer snake (2-step input buffer) |
| **Playing** | `Esc` | Pause |
| **Countdown** | `Arrow Keys` / `W A S D` | Pre-buffer your first turns |
| **Countdown** | `Esc` / `M` | Pause / Return to Main Menu |
| **Challenge Start** | `Arrow Keys` / `W A S D` | Start moving in that direction |
| **Challenge Start** | `Esc` / `M` | Pause / Return to Main Menu |
| **Death Animation** | `Esc` / `M` | Skip animation (`1s`) and return to Main Menu |

### Pause & Game Over

| State | Key | Action |
| --- | --- | --- |
| **Paused** | `Up` / `Down` | Move focus |
| **Paused** | `Enter` / `Space` | Activate focused button |
| **Paused** | `Esc` / `S` / `M` | Resume / Open Settings / Main Menu |
| **Game Over** | `Up` / `Down` | Move focus |
| **Game Over** | `Enter` | Play again (or activate focused button) |
| **Game Over** | `Space` | Activate focused button |
| **Game Over** | `Esc` / `M` | Return to Main Menu |

### Menus & Settings

| Screen | Key | Action |
| --- | --- | --- |
| **Main Menu** | `1` – `3` *(numpad supported)* | Select mode (Endless, Challenge, Free For All, with Num Lock off: `End`, `Down`, `Page Down`) |
| **Main Menu** | `S` | Open Settings tab |
| **Main Menu** | `Up` / `Down`, `Enter` / `Space` | Navigate and activate items |
| **Main Menu / Settings** | `Left` / `Right` (`A` / `D` in Settings) | Switch between `PLAY` and `SETTINGS` tabs when a tab is focused |
| **Endless Options** | `N` / `P` / `W` / `F` | Toggle Nemesis, Portals, Wrap edges, and Fog |
| **Endless Options** | `Enter` / `Esc` / `Backspace` | Start (or activate focused item) / Back |
| **Challenge Options** | `1` – `4` *(numpad supported)* | Select difficulty and start (`Easy`, `Medium`, `Hard`, `Kaizo`) |
| **Challenge Options** | `F` / `Esc` / `Backspace` | Toggle Fog / Back |
| **Settings** | `Up` / `Down` (`W` / `S`) | Move focus between controls |
| **Settings** | `Left` / `Right` (`A` / `D`) | Adjust focused slider |
| **Settings** | `R` | Reset defaults (all settings from Main Menu, Sound & Speed only from Pause) |
| **Settings** | `Esc` / `Backspace` | Close Settings |

All buttons, tabs, toggles, and sliders also support mouse hover, clicking, and dragging. Focus follows the mouse pointer.

## Settings

Accessible from the **SETTINGS** tab on the main menu. During a game, only **Sound** and **Speed** appear in the Pause menu so active match rules stay unchanged. Changes are debounced and saved to `settings.txt`.

| Setting | Key | Range (Step) | Default | Notes |
| --- | --- | --- | --- | --- |
| **Sound** | `volume` | `0%` (Muted) – `100%` (`5%`) | `70%` | Previews `swish.wav` on release if changed |
| **Speed** | `speed` | `50%` – `150%` (`10%`) | `100%` | Scales tick delay (hard floor `20 ms`) |
| **Arena shrink** | `shrink` | `3.0s` – `15.0s` (`0.4s`) | `5.0s` | Free For All only (real-time, main menu only) |
| **AI difficulty** | `ai_level` | `1` – `5` (`1`) | `3` (`Normal`) | Free For All only (main menu only) |

**AI difficulty levels (mistake/blunder scale relative to Normal):** `1` Very easy (`140%`), `2` Easy (`120%`), `3` Normal (`100%`), `4` Hard (`50%`), `5` Expert (`0%`).

## Getting Started

### Prerequisites

* **Java Development Kit (JDK) 8** or newer.

### Build & Run

From the `snake/` project root directory:

**Linux / macOS:**

```bash
mkdir -p out
javac -d out $(find src -name "*.java")
java -cp out snake.Main
```

**Windows (PowerShell):**

```powershell
mkdir -Force out
javac -d out (Get-ChildItem -Recurse -Filter *.java src | ForEach-Object FullName)
java -cp out snake.Main
```

> **Note:** The window is fixed at `664×702` pixels (`20×20` grid of `32 px` cells, plus a `50 px` top HUD bar and `12 px` borders).

## Assets & Fallbacks

* **Sprites (`assets/*.png`):** `background.png`, `icon.png`, `head.png`, `body.png`, `bodyCorner.png`, `tail.png`, `food.png`, `golden_food.png`, `bad_food.png`, `obstacle.png`, `explosion.png`, and `flag.png`. Rival skins (Red, Gold, Purple) are procedurally hue-shifted from the base snake sprites via `SpriteTools.tint` while keeping low-saturation pixels (eyes and outlines) unchanged.
* **Audio (`assets/*.wav`):** `apple.wav` (eat), `enchanted.wav` (golden apple), `poison.wav` (poison apple), `explosion.wav` (crash/death), `swish.wav` (turn & volume preview), `portal.wav` (teleport), and `victory.wav` (Challenge win).
* **Discovery & Fallbacks:** `Assets.find` searches `./assets`, `../assets`, and then walks up parent directories from the compiled classes. If any image or `.wav` file is missing or unreadable, a warning is logged to `stderr` and the game falls back to built-in shapes/colors or silence.

## Project Structure

```text
snake/
├── assets/                 # PNG sprites and WAV sound effects
├── screenshots/            # Gameplay screenshots for README
└── src/
    └── snake/
        ├── Main.java       # Entry point, JFrame setup, window icon & save-on-close
        ├── ai/             # Pathfinder (BFS), RivalAI, BattleAI, MenuWanderer
        ├── control/        # GameController, GameState, input handlers, menus, MenuSnake
        ├── core/           # Grid math, Layout geometry, Direction, Snake entity
        ├── game/           # Game loop, Board, and rule managers (Food, Portals, Obstacles, Mazes, Rivals, Shrink)
        ├── mode/           # GameMode interface, Endless, Challenge, FreeForAll, Modifiers
        ├── render/         # GamePanel, Renderer, gliding snake, fog, HUD, item & death renderers
        ├── resources/      # Asset/sprite loader, Skins, async Sounds, SpriteTools
        ├── storage/        # PropertiesFile, Settings, ScoreBoard persistence
        └── ui/             # Custom pixel-art Popup, layout/painter, MenuButton, Slider, PixelIcons, PixelStyle
```

Runtime files (`best_scores.txt` and `settings.txt`) are generated automatically in the current working directory where `java` is launched.
