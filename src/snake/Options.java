package snake;

/** The toggles on the main menu. They apply to every mode that accepts them (see GameMode.acceptsToggles). */
public class Options {
    private boolean nemesis;
    private boolean portals;
    private boolean wrap;

    /** A rival snake races you for food, and there are two foods on the map. */
    public boolean isNemesis() { return nemesis; }

    public void setNemesis(boolean on) { nemesis = on; }

    /** Two pairs of portals: enter one, come out of the other. */
    public boolean isPortals() { return portals; }

    public void setPortals(boolean on) { portals = on; }

    /** The edges of the grid are connected, like in Pac-Man: leave on one side, come back on the other. */
    public boolean isWrap() { return wrap; }

    public void setWrap(boolean on) { wrap = on; }
}
