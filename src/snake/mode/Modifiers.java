package snake.mode;

import java.util.HashSet;
import java.util.Set;

/** What the player picks before a game: mode toggles (including per-mode Fog) and the Challenge difficulty. */
public class Modifiers {
    private boolean nemesis;   // a rival races you for food
    private boolean portals;
    private boolean wrap;      // grid edges are connected
    private final Set<String> fogModes = new HashSet<>();
    private ChallengeDifficulty difficulty = ChallengeDifficulty.MEDIUM;

    public boolean isNemesis() { return nemesis; }

    public void setNemesis(boolean on) { nemesis = on; }

    public boolean isPortals() { return portals; }

    public void setPortals(boolean on) { portals = on; }

    public boolean isWrap() { return wrap; }

    public void setWrap(boolean on) { wrap = on; }

    public boolean isFog(GameMode mode) {
        return mode != null && fogModes.contains(mode.id());
    }

    public void setFog(GameMode mode, boolean on) {
        if (mode == null) return;
        if (on) fogModes.add(mode.id());
        else fogModes.remove(mode.id());
    }

    public ChallengeDifficulty getDifficulty() { return difficulty; }

    public void setDifficulty(ChallengeDifficulty d) { difficulty = d; }
}
