package snake.mode;

public enum ChallengeDifficulty {
    EASY("Easy", "Open ground, many routes", false, 0.70, 0.45, 0, 0),
    MEDIUM("Medium", "Loops and wider corners", false, 0.32, 0.22, 40, 59),
    HARD("Hard", "Long winding maze, no dead ends", false, 0.16, 0.12, 60, 79),
    KAIZO("Kaizo", "One winding corridor, no mercy", true, 0.0, 0.0, 0, 0);

    private final String label;
    private final String description;
    private final boolean solutionOnly;
    private final double loopShare;
    private final double pillarShare;
    private final int minSteps;
    private final int maxTargetSteps;

    ChallengeDifficulty(String label, String description, boolean solutionOnly,
                        double loopShare, double pillarShare, int minSteps, int maxTargetSteps) {
        this.label = label;
        this.description = description;
        this.solutionOnly = solutionOnly;
        this.loopShare = loopShare;
        this.pillarShare = pillarShare;
        this.minSteps = minSteps;
        this.maxTargetSteps = maxTargetSteps;
    }

    public String label() { return label; }

    public String description() { return description; }

    /** Only the route to the flag is floor, everything else is rock. */
    public boolean solutionOnly() { return solutionOnly; }

    /** Share of the walls between maze rooms that are knocked out, giving extra routes. */
    public double loopShare() { return loopShare; }

    /** Share of the corner pillars that are opened, which widens the corridors. */
    public double pillarShare() { return pillarShare; }

    /** Minimum shortest path in steps from the start head to the flag (0 = no minimum). */
    public int minSteps() { return minSteps; }

    /** Upper end of the randomized per-board floor (boards may still finish longer). */
    public int maxTargetSteps() { return maxTargetSteps; }
}
