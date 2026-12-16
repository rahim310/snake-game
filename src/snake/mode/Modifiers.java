package snake.mode;

/** What the player picks before a game: the Endless toggles and the Challenge difficulty. */
public class Modifiers {
    private boolean nemesis;   // a rival races you for food
    private boolean portals;
    private boolean wrap;      // grid edges are connected
    private boolean fog;       // you only see the area around your head
    private ChallengeDifficulty difficulty = ChallengeDifficulty.MEDIUM;

    public boolean isNemesis() { return nemesis; }

    public void setNemesis(boolean on) { nemesis = on; }

    public boolean isPortals() { return portals; }

    public void setPortals(boolean on) { portals = on; }

    public boolean isWrap() { return wrap; }

    public void setWrap(boolean on) { wrap = on; }

    public boolean isFog() { return fog; }

    public void setFog(boolean on) { fog = on; }

    public ChallengeDifficulty getDifficulty() { return difficulty; }

    public void setDifficulty(ChallengeDifficulty d) { difficulty = d; }
}
