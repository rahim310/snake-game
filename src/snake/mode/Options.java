package snake.mode;

/** The main menu toggles. */
public class Options {
    private boolean nemesis;   // a rival races you for food
    private boolean portals;
    private boolean wrap;      // grid edges are connected

    public boolean isNemesis() { return nemesis; }

    public void setNemesis(boolean on) { nemesis = on; }

    public boolean isPortals() { return portals; }

    public void setPortals(boolean on) { portals = on; }

    public boolean isWrap() { return wrap; }

    public void setWrap(boolean on) { wrap = on; }
}
