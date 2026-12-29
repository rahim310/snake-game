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

- **3 Distinct Game Modes:** Endless (with mix-and-match modifiers), Challenge (procedural mazes), and Free For All (shrinking-arena battle royale).
- **Smooth Rendering:** Sub-cell gliding movement, scrolling body and curved corner sprites, animated death shakes and explosions, pulsing flag glow, drifting fog-of-war (wrapping seamlessly across edges when Wrap Edges is enabled), a wandering decorative menu snake, and graceful vector fallbacks if any asset is missing.
- **Smart AI:** Time-aware flood-fill pathfinding (`Pathfinder`), food-racing Nemesis AI (`RivalAI`) that avoids poison apples and keeps out of your way, and role-based Battle Royale AI (`BattleAI`) with 3 distinct personalities and 5 difficulty tiers.
- **Responsive Controls:** 2-step input buffer for rapid turns (including pre-buffering during the 3-second countdown), full mouse and keyboard navigation across every menu, and automatic pause when the window loses focus.
- **Async Audio:** Background-loaded `.wav` sound effects with logarithmic volume scaling.
- **Persistent Storage:** Automatically saves settings (`settings.txt`), separate high scores for every Endless modifier combination, and Free For All win streaks (`best_scores.txt`) in `~/.snake/`, flushing on game over, returning to menu, and window close.

## Game Modes

### 1. Endless

Classic snake. Movement begins at `200 ms`/step and accelerates down to `100 ms`/step at normal (`100%`) speed. Obstacles spawn dynamically as you eat, 1 per apple for the first 10 apples, then 1 every 2 apples (capped at 30), while always avoiding edges, portal neighbors, and a 3-cell safe radius around your head, and never walling off any reachable cell.

Customize your run with any combination of modifiers:

- **Nemesis (`N`):** Spawns an AI rival that races you for food and raises active food on the board from 1 to 2 apples. Trapping it or forcing it into your body awards `+50` points, it respawns after 20 ticks. The nemesis uses a fixed skill (unaffected by the AI Difficulty setting).
- **Portals (`P`):** Color-coded linked portals (up to 5 color pairs) teleport snakes across the board. You start with 1 pair, every 5 apples you eat adds another pair and relocates all portals (deferring relocation until no snake body or gliding tail is crossing a portal).
- **Wrap edges (`W`):** Connects opposite edges of the grid so snakes can pass through walls (also wraps fog visibility and Nemesis vision/pathfinding).
- **Fog (`F`):** Drifting mist restricts visibility to a 6-cell radius around your head. Also limits Nemesis AI vision to food and the player within the same 6-cell radius.

### 2. Challenge

Navigate a randomly mirrored procedural maze from a straight 5-cell starting corridor to the flag. There is no food or score, the run waits for your first directional input before moving and compares your step count against the optimal shortest path.

- **Easy:** Open ground with many routes and no dead ends.
- **Medium:** Loops and wider corners with no dead ends (minimum 40–59 steps).
- **Hard:** Long winding maze with no dead ends (minimum 60–79 steps).
- **Kaizo:** A single 1-cell-wide winding corridor with no mercy.
- **Fog (`F`):** Optional modifier that tightens visibility to a 5-cell radius.

### 3. Free For All

Last snake standing against 3 AI snakes (**Red**, **Gold**, and **Purple**) in an arena starting with 10 obstacles and 4 apples. All four snakes spawn in random spots inside the four corners facing inward. There are no portals, wrap, fog, poison apples, or respawning.

- **AI Personalities:** Each rival plays a distinct role scaled by the **AI difficulty** setting:
  - **Red (Hunter):** Pressures the player, circles nearby below Hard, cuts off your path on Hard+, and actively traps you on Expert.
  - **Gold (Hoarder):** Favors golden apples and food clusters to grow large.
  - **Purple (Survivor):** Keeps away from other heads and closing edges, avoiding contested food.
- **Food & Growth:** Apples do not refill automatically when eaten. Instead, eliminated snakes drop apples on every other body cell, and waves of 2 apples spawn periodically as the arena shrinks. Simultaneous head-on collisions eliminate both snakes.
- **Shrinking Arena & Body Shrink:** Walls close in on a real-time millisecond timer (unaffected by the Speed setting), with **Initial shrink** and **Shrink every** configurable in the Free For All options popup. A flashing red border warns for the final 1.5 seconds before each shrink. Segments caught outside the wall are cut off, a snake dies only if reduced below the minimum length of 2. Every 2 shrink intervals from match start, all living snakes also lose 1 segment (down to length 2).
- **Win Streaks:** Tracks your current and best Free For All win streaks in the HUD and `best_scores.txt`.

## Items & Scoring (Endless)

Food avoids dead-end cells (requires at least 2 open neighbors) and tries to stay at least 10 cells from other active food.

| Item / Event | Effect |
| --- | --- |
| **Apple** | `+10` points, grows snake by `1` |
| **Golden Apple** | `+25` points, grows snake by `2` (`10%` to replace a normal apple) |
| **Poison Apple** | `-15` points, shrinks snake by `1` or cancels 1 pending growth (minimum length `2`). `15%` chance to spawn after you eat an apple, existing poison apples clear when you eat a regular or golden apple. Rivals also shrink if they eat one. |
| **Nemesis Kill** | `+50` points for trapping the rival or causing it to crash into your body (head-on collisions kill both with no bonus) |

Each Endless modifier combination keeps its own entry in `best_scores.txt` (e.g., `endless`, `endless+nemesis+portals`). Setting a new best during a run still counts as `New best` on Game Over even if a poison apple lowers your final score.

## Controls

- **Steer:** `Arrow Keys` or `W A S D` (2-step buffer, pre-buffers during countdown, starts Challenge).
- **Navigation & focus:** `Up`/`Down` (`W`/`S` in Settings and Free For All options) move focus, `Left`/`Right` (`A`/`D` in Settings and Free For All options) switch `PLAY`/`SETTINGS` tabs when focused or adjust sliders, `Enter`/`Space` activate (`Enter` also starts from mode popups and replays on Game Over).
- **Quick picks:** `1`–`3` on Main Menu (numpad + `End`/`Down`/`PgDn` supported) pick a mode, `1`–`4` in Challenge pick difficulty, `N`/`P`/`W`/`F` toggle Endless modifiers (`F` toggles Fog in Challenge).
- **Pause, settings & menu:** `Esc` pauses/resumes/closes/backs out (and skips the `1s` death animation), `Backspace` backs out/closes, `S` opens Settings (from Main Menu or Pause), `R` resets defaults (Sound & Speed only during Pause), `M` returns to Main Menu from countdown, Challenge start, death, pause, or Game Over.
- **Mouse:** Hover, click, and drag are supported everywhere, focus follows the pointer.

## Settings

Accessible from the **SETTINGS** tab on the main menu (arena timing sliders appear in the **Free For All** options popup). During a game, only **Sound** and **Speed** appear in the Pause menu so active match rules stay unchanged. Changes are debounced and saved to `settings.txt`.

| Setting | Key | Range (Step) | Default | Notes |
| --- | --- | --- | --- | --- |
| **Sound** | `volume` | `0%` – `100%` (`5%`) | `70%` | Previews `swish.wav` on release if changed |
| **Speed** | `speed` | `50%` – `150%` (`10%`) | `100%` | Scales tick delay |
| **AI difficulty** | `ai_level` | `1` – `5` (`1`) | `3` (`Normal`) | Free For All only |
| **Initial shrink** | `first_shrink` | `5s` – `60s` (`1s`) | `10s` | Free For All options popup (real-time) |
| **Shrink every** | `shrink` | `2.5s` – `15.0s` (`0.1s`) | `5.0s` | Free For All options popup (real-time) |

**AI difficulty tiers:** `1` Very easy (wanders, only the hoarder chases apples), `2` Easy (heads straight at apples, even into pockets), `3` Normal (pathfinds around obstacles and avoids dead ends), `4` Hard (clears shrinks cleanly, prefers open space, hunter cuts ahead of you), `5` Expert (anticipates cut-offs, claims territory, reacts faster under pressure).

## Getting Started

### Prerequisites

- **Java Development Kit (JDK) 8** or newer.

### Build & Run from Source

From the `snake-game/` project root directory:

**Linux / macOS:**

```bash
mkdir -p out
javac -d out -sourcepath src src/snake/Main.java
java -cp out snake.Main
```

**Windows (PowerShell):**

```powershell
mkdir -Force out
javac -d out -sourcepath src src/snake/Main.java
java -cp out snake.Main
```

To package a JAR archive locally:

```bash
mkdir -p build/classes dist
javac -d build/classes -sourcepath src src/snake/Main.java
jar cfe dist/snake.jar snake.Main -C build/classes .
cp -R assets dist/assets
java -jar dist/snake.jar
```

## Project Structure

```text
snake-game/
├── assets/                 # PNG sprites and WAV sound effects
├── screenshots/            # Gameplay screenshots for README
└── src/
    └── snake/
        ├── Main.java       # Entry point, JFrame setup, window icon & save-on-close
        ├── ai/             # Pathfinder (time-aware flood fill), RivalAI, BattleAI, MenuWanderer
        ├── control/        # GameController, GameState, input handlers, menus, MenuSnake
        ├── core/           # Grid math, Layout geometry, Direction, Snake entity
        ├── game/           # Game loop, Board, and rule managers (Food, Portals, Obstacles, Mazes, Rivals, Shrink)
        ├── mode/           # GameMode interface, Endless, Challenge, FreeForAll, Modifiers
        ├── render/         # GamePanel, Renderer, gliding snake, fog, HUD, item & death renderers
        ├── resources/      # Asset/sprite loader, Skins, async Sounds, SpriteTools
        ├── storage/        # PropertiesFile, Settings, ScoreBoard persistence
        └── ui/             # Custom pixel-art Popup, layout/painter, MenuButton, Slider, PixelIcons, PixelStyle
```

Runtime files (`best_scores.txt` and `settings.txt`) are generated automatically in `~/.snake/` (under your home directory).
