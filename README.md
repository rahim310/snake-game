# Snake

A feature-rich desktop Snake game built in Java (Swing/AWT) with zero external dependencies. It features smooth sub-cell gliding animations, custom pixel-art menus, procedural maze generation, sound effects, and competitive AI opponents.

## Screenshots

| Main Menu | Endless Mode |
| :---: | :---: |
| ![Main Menu](screenshots/mainMenu.png) | ![Endless Mode](screenshots/endless.png) |

| Challenge Mode | Free For All |
| :---: | :---: |
| ![Challenge Mode](screenshots/challenge.png) | ![Free For All](screenshots/freeForAll.png) |

## Features

* **3 Distinct Game Modes:** Endless (with mix-and-match modifiers), Challenge (procedural mazes), and Free For All (shrinking-arena battle royale).

* **Smooth Rendering:** Sub-cell gliding movement, scrolling body/corner sprites, animated death shakes/explosions, drifting fog-of-war, and graceful vector fallbacks if any asset is missing.

* **Smart AI:** BFS-based pathfinding (`Pathfinder`), food-racing Nemesis AI (`RivalAI`), and territory-evaluating Battle Royale AI (`BattleAI`) with configurable difficulty.

* **Responsive Controls:** 2-step input buffer for rapid turns, plus full mouse and keyboard shortcut support across all menus.

* **Persistent Storage:** Automatically saves settings (`settings.txt`) and separate high scores for every mode and modifier combination (`best_scores.txt`).

## Game Modes

### 1. Endless

Classic snake that gradually speeds up as your score increases, with obstacles spawning dynamically as you eat. Customize your run with any combination of modifiers:

* **Nemesis (`N`):** An AI rival races you for food. Outmaneuvering and trapping it awards bonus points before it respawns.

* **Portals (`P`):** Color-coded linked portals teleport snakes across the board. New pairs appear and relocate every 5 apples eaten (up to 5 pairs).

* **Wrap Edges (`W`):** Connects opposite edges of the grid so you can pass through walls.

* **Fog (`F`):** Drifting mist restricts visibility to a 6-cell radius around your head (also limits Nemesis AI vision).

### 2. Challenge

Navigate a procedurally generated maze from the starting corridor to the glowing flag. The game waits for your first directional input before starting and compares your step count against the optimal shortest path when you win.

* **Easy:** Open ground with many routes.

* **Medium:** Loops and wider corners (minimum 40 steps).

* **Hard:** Long winding maze with no dead ends (minimum 60 steps).

* **Kaizo:** A single 1-cell-wide winding corridor with no mercy.

* **Fog (`F`):** Optional modifier that limits visibility to a tight 5-cell radius.

### 3. Free For All

Last snake standing against 3 AI snakes (Red, Gold, and Purple) in an obstacle-filled arena that periodically shrinks. Watch for the flashing red border warning before the walls close in.

## Items & Scoring (Endless)

| Item | Effect |
| ----- | ----- |
| **Apple** | `+10` points, grows snake by `1` |
| **Golden Apple** | `+25` points, grows snake by `2` (10% spawn chance) |
| **Poison Apple** | `-15` points, shrinks snake by `1` (15% chance to spawn alongside the apple) |
| **Nemesis Kill** | `+50` points for trapping/blocking the rival snake |

## Controls

### Gameplay

| Key | Action |
| ----- | ----- |
| `Arrow Keys` / `W A S D` | Steer snake (also starts Challenge mode) |
| `Esc` | Pause / Resume |
| `M` | Return to Main Menu (during countdown, pause, or game over) |
| `Enter` | Play Again (on Game Over screen) |

### Menus & Settings

| Key | Action |
| ----- | ----- |
| `1` – `3` | Select game mode (or `1` – `4` for Challenge difficulty) |
| `N` / `P` / `W` / `F` | Toggle Nemesis, Portals, Wrap Edges, and Fog modifiers |
| `S` | Open Settings |
| `Up` / `Down` (`W` / `S`) | Move focus between settings sliders |
| `Left` / `Right` (`A` / `D`) | Adjust focused slider |
| `R` | Reset settings to defaults |
| `Esc` / `Backspace` | Close options or settings |

All menu buttons, tabs, toggles, and sliders also support mouse clicks and dragging.

## Settings

Accessible from the **SETTINGS** tab on the main menu (Audio & Speed can also be adjusted from the pause menu):

* **Sound:** `0%` – `100%`

* **Speed:** `50%` – `150%`

* **Arena Shrink Pace:** `3.0s` – `15.0s` (Free For All)

* **AI Difficulty:** Very Easy, Easy, Normal, Hard, Expert (Free For All)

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

> **Note:** The asset loader automatically locates the `assets/` directory relative to the working directory or compiled classes. If any sprite or `.wav` file is missing, the game will log a warning and fall back to built-in shapes/colors or silence.

## Project Structure

```text
snake/
├── assets/                 # PNG sprites and WAV sound effects
├── screenshots/            # Gameplay screenshots for README
└── src/
    └── snake/
        ├── Main.java       # Application entry point & JFrame setup
        ├── ai/             # Pathfinder (BFS), RivalAI, BattleAI, MenuWanderer
        ├── control/        # GameController, GameState, input handlers, menus
        ├── core/           # Grid math, Layout constants, Direction, Snake entity
        ├── game/           # Game loop, Board, and rule managers (Food, Portals, Mazes, etc.)
        ├── mode/           # GameMode interface, Endless, Challenge, FreeForAll, Modifiers
        ├── render/         # GamePanel, Renderer, smooth snake/fog/HUD/death renderers
        ├── resources/      # Asset/sprite loader, Skins, Sounds, SpriteTools
        ├── storage/        # PropertiesFile, Settings, ScoreBoard persistence
        └── ui/             # Custom pixel-art Popup, MenuButton, Slider, PixelStyle
```

Runtime files (`best_scores.txt`, `settings.txt`) are generated automatically.
