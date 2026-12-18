package snake.game;

import java.awt.Point;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Random;
import snake.core.Direction;
import snake.core.Layout;
import snake.core.Snake;
import snake.mode.ChallengeDifficulty;

/**
 * Builds the Challenge board.
 *
 * It carves a random maze on a coarse grid of "rooms" (every other cell). The difficulty decides
 * how much of it becomes floor:
 *   Kaizo  - only the route to the flag: one winding corridor, one cell wide.
 *   Hard   - long winding maze with dead ends turned into loops (or pruned if they shortcut).
 *   Medium - maze with loops and wider corners.
 *   Easy   - most walls knocked out and many corners opened: an open field with rocks in it.
 * The flag is always reachable, because the maze spans every room.
 */
final class ChallengeManager {
    private static final int ROOMS_X = (Layout.COLS + 1) / 2;
    private static final int ROOMS_Y = (Layout.ROWS + 1) / 2;
    private static final int LEAD_IN = 2;        // rooms before the maze: the first 5 cells are a straight line
    private static final int PLAYER_LENGTH = 3;  // must fit in the straight start
    private static final int ATTEMPTS = 20;      // the maze with the longest route wins
    private static final int MAX_ATTEMPTS = 60;  // retries when enforcing targetMin
    private static final int MIN_NEIGHBOURS_TO_WIDEN = 2;

    /** A random maze on the grid of rooms. */
    private static final class Maze {
        final int startRow;
        final Point[][] parent = new Point[ROOMS_X][ROOMS_Y];
        final boolean[][] reached = new boolean[ROOMS_X][ROOMS_Y];   // rooms of the maze, not the lead-in
        List<Point> solution;   // rooms from the lead-in to the flag room

        Maze(int startRow) {
            this.startRow = startRow;
        }
    }

    private final Board board;
    private final Random random;
    private int shortestPath;

    ChallengeManager(Board board, Random random) {
        this.board = board;
        this.random = random;
    }

    /** Steps from the player's head to the flag. */
    int shortestPath() {
        return shortestPath;
    }

    void build(ChallengeDifficulty difficulty) {
        int flagOffset = canOffsetFlag() && random.nextBoolean() ? 1 : 0;
        int minSteps = difficulty.minSteps();
        if (minSteps <= 0) {
            Maze best = null;
            for (int attempt = 0; attempt < ATTEMPTS; attempt++) {
                Maze maze = carve();
                if (best == null || maze.solution.size() > best.solution.size()) best = maze;
            }
            place(best, layFloor(best, difficulty, 0, flagOffset), flagOffset);
            return;
        }

        // Roll once per board so retries do not bias toward smaller targets.
        int targetMin = pickTargetMin(minSteps, difficulty.maxTargetSteps(), flagOffset);
        Maze bestMaze = null;
        boolean[][] bestFloor = null;
        int bestSteps = -1;

        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            Maze maze = carve();
            int rawSteps = 2 * (maze.solution.size() - 2) + flagOffset;
            if (rawSteps < targetMin && bestMaze != null) continue;

            boolean[][] floor = layFloor(maze, difficulty, targetMin, flagOffset);
            int steps = stepsToFlag(floor, startHead(maze), Direction.RIGHT, flagCell(maze, flagOffset));
            boolean startHasEscape = floorExits(floor, 0, 2 * maze.startRow) >= 2;

            if (steps >= targetMin && startHasEscape) {
                place(maze, floor, flagOffset);
                return;
            }
            if (steps > bestSteps) {
                bestMaze = maze;
                bestFloor = floor;
                bestSteps = steps;
            }
        }
        place(bestMaze, bestFloor, flagOffset);
    }

    /** True when there is an extra border column past the last room column (even grid width). */
    private static boolean canOffsetFlag() {
        return 2 * (ROOMS_X - 1) + 1 < Layout.COLS;
    }

    /** Picks a uniform target floor in [minSteps, maxTargetSteps] matching the board's path parity. */
    private int pickTargetMin(int minSteps, int maxTargetSteps, int flagOffset) {
        int parity = flagOffset & 1;   // startHead (2, 2 * startRow) is always even
        int first = (minSteps & 1) == parity ? minSteps : minSteps + 1;
        int max = Math.max(minSteps, maxTargetSteps);
        int last = (max & 1) == parity ? max : max - 1;
        if (last < first) return first;
        return first + 2 * random.nextInt((last - first) / 2 + 1);
    }

    /** Randomized depth-first search: long, winding passages. It reaches every room. */
    private Maze carve() {
        Maze maze = new Maze(random.nextInt(ROOMS_Y));
        int startRow = maze.startRow;
        Point flagRoom = new Point(ROOMS_X - 1, random.nextInt(ROOMS_Y));
        Point root = new Point(LEAD_IN, startRow);

        boolean[][] visited = maze.reached;
        // The lead-in rooms stay out of the maze, so the corridor leaves them in a straight line.
        for (int i = 0; i < LEAD_IN; i++) visited[i][startRow] = true;

        Deque<Point> stack = new ArrayDeque<>();
        visited[root.x][root.y] = true;
        stack.push(root);
        while (!stack.isEmpty()) {
            Point room = stack.peek();
            List<Point> options = unvisitedNeighbours(room, visited);
            if (options.isEmpty()) {
                stack.pop();
                continue;
            }
            Point next = options.get(random.nextInt(options.size()));
            visited[next.x][next.y] = true;
            maze.parent[next.x][next.y] = room;
            stack.push(next);
        }
        for (int i = 0; i < LEAD_IN; i++) visited[i][startRow] = false;

        List<Point> rooms = new ArrayList<>();
        for (Point r = flagRoom; r != null; r = maze.parent[r.x][r.y]) rooms.add(r);   // flag back to root
        for (int i = LEAD_IN - 1; i >= 0; i--) rooms.add(new Point(i, startRow));
        Collections.reverse(rooms);
        maze.solution = rooms;
        return maze;
    }

    private static List<Point> unvisitedNeighbours(Point room, boolean[][] visited) {
        List<Point> out = new ArrayList<>();
        for (Direction d : Direction.values()) {
            int x = room.x + d.dx;
            int y = room.y + d.dy;
            if (x >= 0 && x < ROOMS_X && y >= 0 && y < ROOMS_Y && !visited[x][y]) {
                out.add(new Point(x, y));
            }
        }
        return out;
    }

    /** Which cells are floor, before any mirroring. */
    private boolean[][] layFloor(Maze maze, ChallengeDifficulty difficulty, int targetMin, int flagOffset) {
        boolean[][] floor = new boolean[Layout.COLS][Layout.ROWS];
        for (Point cell : toCells(maze.solution)) floor[cell.x][cell.y] = true;
        Point flag = flagCell(maze, flagOffset);
        floor[flag.x][flag.y] = true;
        if (difficulty.solutionOnly()) return floor;

        // The whole maze: every room, joined to the room it was reached from.
        for (int x = 0; x < ROOMS_X; x++) {
            for (int y = 0; y < ROOMS_Y; y++) {
                Point parent = maze.parent[x][y];
                if (parent != null) join(floor, parent, new Point(x, y));
            }
        }

        Point start = startHead(maze);
        Point flagRoom = maze.solution.get(maze.solution.size() - 1);

        eliminateDeadEnds(floor, maze, flagRoom, targetMin, start, flag);
        if (difficulty.loopShare() > 0) {
            openLoops(floor, maze, difficulty.loopShare(), targetMin, start, flag);
        }
        if (difficulty.pillarShare() > 0) {
            widenCorners(floor, difficulty.pillarShare(), targetMin, start, flag);
        }
        return floor;
    }

    /**
     * Turns dead-end rooms into loops that preserve targetMin, picking the neighbor that keeps the
     * shortest path longest. If every neighbor would create a shortcut below targetMin, the dead-end
     * room is pruned back into rock instead.
     */
    private void eliminateDeadEnds(boolean[][] floor, Maze maze, Point flagRoom,
                                   int minSteps, Point startHead, Point flagCell) {
        List<Point> rooms = new ArrayList<>();
        for (int x = 0; x < ROOMS_X; x++) {
            for (int y = 0; y < ROOMS_Y; y++) {
                rooms.add(new Point(x, y));
            }
        }

        boolean changed = true;
        while (changed) {
            changed = false;
            Collections.shuffle(rooms, random);

            for (Point room : rooms) {
                if (room.equals(flagRoom)) continue;
                if (!floor[2 * room.x][2 * room.y]) continue;
                if (floorExits(floor, 2 * room.x, 2 * room.y) >= 2) continue;

                Point bestNeighbor = pickLoopNeighbor(floor, maze, room, minSteps, startHead, flagCell);
                if (bestNeighbor != null) {
                    floor[room.x + bestNeighbor.x][room.y + bestNeighbor.y] = true;
                    changed = true;
                } else if (!(room.y == maze.startRow && room.x < LEAD_IN)) {
                    pruneRoom(floor, room);
                    changed = true;
                }
            }
        }
    }

    private Point pickLoopNeighbor(boolean[][] floor, Maze maze, Point room,
                                   int minSteps, Point startHead, Point flagCell) {
        List<Direction> dirs = new ArrayList<>(Arrays.asList(Direction.values()));
        Collections.shuffle(dirs, random);

        Point best = null;
        int bestSteps = -1;
        boolean bestIsDeadEnd = false;

        for (Direction d : dirs) {
            int nx = room.x + d.dx;
            int ny = room.y + d.dy;
            if (nx < 0 || nx >= ROOMS_X || ny < 0 || ny >= ROOMS_Y) continue;
            if (nx == LEAD_IN - 1 && ny == maze.startRow) continue;   // keeps the starting corridor straight
            if (!floor[2 * nx][2 * ny]) continue;                     // do not reconnect to pruned rooms
            if (floor[room.x + nx][room.y + ny]) continue;

            int gx = room.x + nx;
            int gy = room.y + ny;
            int steps = 0;
            if (minSteps > 0) {
                floor[gx][gy] = true;
                steps = stepsToFlag(floor, startHead, Direction.RIGHT, flagCell);
                floor[gx][gy] = false;
                if (steps < minSteps) continue;
            }

            boolean isDeadEnd = floorExits(floor, 2 * nx, 2 * ny) < 2;
            if (best == null || steps > bestSteps || (steps == bestSteps && isDeadEnd && !bestIsDeadEnd)) {
                best = new Point(nx, ny);
                bestSteps = steps;
                bestIsDeadEnd = isDeadEnd;
            }
        }
        return best;
    }

    private static void pruneRoom(boolean[][] floor, Point room) {
        int cx = 2 * room.x;
        int cy = 2 * room.y;
        floor[cx][cy] = false;
        for (Direction d : Direction.values()) {
            int gx = cx + d.dx;
            int gy = cy + d.dy;
            if (gx >= 0 && gx < Layout.COLS && gy >= 0 && gy < Layout.ROWS) {
                floor[gx][gy] = false;
            }
        }
    }

    private static int floorExits(boolean[][] floor, int cx, int cy) {
        int exits = 0;
        for (Direction d : Direction.values()) {
            int nx = cx + d.dx;
            int ny = cy + d.dy;
            if (nx >= 0 && nx < Layout.COLS && ny >= 0 && ny < Layout.ROWS && floor[nx][ny]) {
                exits++;
            }
        }
        return exits;
    }

    /** Tries opening a share of remaining walls without retrying past rejected shortcuts. */
    private void openLoops(boolean[][] floor, Maze maze, double share, int minSteps,
                           Point startHead, Point flagCell) {
        List<Point[]> walls = new ArrayList<>();
        for (int x = 0; x < ROOMS_X; x++) {
            for (int y = 0; y < ROOMS_Y; y++) {
                if (!maze.reached[x][y] || !floor[2 * x][2 * y]) continue;
                if (x + 1 < ROOMS_X && maze.reached[x + 1][y]
                        && floor[2 * (x + 1)][2 * y] && !floor[2 * x + 1][2 * y]) {
                    walls.add(new Point[] { new Point(x, y), new Point(x + 1, y) });
                }
                if (y + 1 < ROOMS_Y && maze.reached[x][y + 1]
                        && floor[2 * x][2 * (y + 1)] && !floor[2 * x][2 * y + 1]) {
                    walls.add(new Point[] { new Point(x, y), new Point(x, y + 1) });
                }
            }
        }
        Collections.shuffle(walls, random);

        int attempts = Math.min(walls.size(), (int) Math.round(walls.size() * share));
        for (int i = 0; i < attempts; i++) {
            Point[] wall = walls.get(i);
            int gx = wall[0].x + wall[1].x;
            int gy = wall[0].y + wall[1].y;
            floor[gx][gy] = true;
            if (minSteps > 0 && stepsToFlag(floor, startHead, Direction.RIGHT, flagCell) < minSteps) {
                floor[gx][gy] = false;
            }
        }
    }

    /**
     * Opens the rock pillars (the cells between four rooms) that touch at least two floor cells,
     * without creating shortcuts below minSteps.
     */
    private void widenCorners(boolean[][] floor, double share, int minSteps,
                              Point startHead, Point flagCell) {
        List<Point> pillars = new ArrayList<>();
        for (int x = 1; x < Layout.COLS - 1; x += 2) {
            for (int y = 1; y < Layout.ROWS - 1; y += 2) {
                int open = 0;
                for (Direction d : Direction.values()) {
                    if (floor[x + d.dx][y + d.dy]) open++;
                }
                if (open >= MIN_NEIGHBOURS_TO_WIDEN && random.nextDouble() < share) {
                    pillars.add(new Point(x, y));
                }
            }
        }
        Collections.shuffle(pillars, random);

        for (Point p : pillars) {
            floor[p.x][p.y] = true;
            if (minSteps > 0 && stepsToFlag(floor, startHead, Direction.RIGHT, flagCell) < minSteps) {
                floor[p.x][p.y] = false;
            }
        }
    }

    /** Room (i, j) is the cell (2i, 2j). The gap between two rooms is the cell halfway. */
    private static void join(boolean[][] floor, Point a, Point b) {
        floor[2 * a.x][2 * a.y] = true;
        floor[2 * b.x][2 * b.y] = true;
        floor[a.x + b.x][a.y + b.y] = true;
    }

    private static List<Point> toCells(List<Point> rooms) {
        List<Point> cells = new ArrayList<>();
        Point previous = null;
        for (Point room : rooms) {
            if (previous != null) cells.add(new Point(previous.x + room.x, previous.y + room.y));
            cells.add(new Point(2 * room.x, 2 * room.y));
            previous = room;
        }
        return cells;
    }

    private static Point startHead(Maze maze) {
        return new Point(PLAYER_LENGTH - 1, 2 * maze.startRow);
    }

    private static Point flagCell(Maze maze, int flagOffset) {
        Point flagRoom = maze.solution.get(maze.solution.size() - 1);
        return new Point(2 * flagRoom.x + flagOffset, 2 * flagRoom.y);
    }

    private void place(Maze maze, boolean[][] floor, int flagOffset) {
        boolean flipX = random.nextBoolean();
        boolean flipY = random.nextBoolean();

        board.obstacles.clear();
        for (int c = 0; c < Layout.COLS; c++) {
            for (int r = 0; r < Layout.ROWS; r++) {
                Point source = mirror(c, r, flipX, flipY);
                if (!floor[source.x][source.y]) board.obstacles.add(new Point(c, r));
            }
        }

        int row = 2 * maze.startRow;
        List<Point> body = new ArrayList<>();   // head first
        for (int i = PLAYER_LENGTH - 1; i >= 0; i--) body.add(mirror(i, row, flipX, flipY));
        Direction facing = flipX ? Direction.LEFT : Direction.RIGHT;
        board.player = new Snake(body, facing);

        Point goal = flagCell(maze, flagOffset);
        board.flag = mirror(goal.x, goal.y, flipX, flipY);
        shortestPath = stepsToFlag(floor, startHead(maze), Direction.RIGHT, goal);   // mirroring keeps distances
    }

    private static Point mirror(int x, int y, boolean flipX, boolean flipY) {
        return new Point(flipX ? Layout.COLS - 1 - x : x, flipY ? Layout.ROWS - 1 - y : y);
    }

    /** Breadth-first search over (cell, heading) states so the snake can loop back through its start. */
    private static int stepsToFlag(boolean[][] floor, Point from, Direction facing, Point flag) {
        Direction[] dirs = Direction.values();
        int dirCount = dirs.length;
        int states = Layout.COLS * Layout.ROWS * dirCount;
        int[] dist = new int[states];
        Arrays.fill(dist, -1);

        int[] queue = new int[states];
        int head = 0;
        int tail = 0;

        int start = (from.y * Layout.COLS + from.x) * dirCount + facing.ordinal();
        dist[start] = 0;
        queue[tail++] = start;

        while (head < tail) {
            int state = queue[head++];
            int dHere = dist[state];
            int cell = state / dirCount;
            int x = cell % Layout.COLS;
            int y = cell / Layout.COLS;
            if (x == flag.x && y == flag.y) return dHere;

            Direction heading = dirs[state % dirCount];
            for (Direction d : dirs) {
                if (d.isOpposite(heading)) continue;
                int nx = x + d.dx;
                int ny = y + d.dy;
                if (nx < 0 || nx >= Layout.COLS || ny < 0 || ny >= Layout.ROWS) continue;
                if (!floor[nx][ny]) continue;
                int next = (ny * Layout.COLS + nx) * dirCount + d.ordinal();
                if (dist[next] >= 0) continue;
                dist[next] = dHere + 1;
                queue[tail++] = next;
            }
        }
        return -1;
    }
}
