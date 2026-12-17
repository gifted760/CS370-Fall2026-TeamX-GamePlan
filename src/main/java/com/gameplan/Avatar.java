package com.gameplan;

// The companions you can pick in the Shop. Each one is drawn in code (see AvatarArt)
// and evolves as your level goes up, gaining one new part per stage.
public enum Avatar {
    //        name        unlock  part gained at each stage (stage 0 is the starting look)
    SLIME("Slime",          1, "Blob", "Spikes", "Little wings", "Crown", "Glowing core"),
    KNIGHT("Knight",        1, "Squire", "Plumed helmet", "Sword and shield", "Cape", "Golden armor"),
    MUSHROOM("Mushroom",    1, "Sprout", "Spots", "Leaf wings", "Flower crown", "Spore aura"),
    ROBOT("Robot",          8, "Bot", "Antenna", "Jet pack", "Arm cannon", "Glowing visor"),
    GHOST("Ghost",         15, "Spirit", "Glowing eyes", "Chains", "Lantern", "Spectral crown"),
    DRAGON("Dragon",       30, "Hatchling", "Horns", "Wings", "Spiked tail", "Fire aura");
    // To add an avatar: add it here and give it a draw method in AvatarArt

    // The level each stage starts at. To add a stage (e.g. one for prestige), add a level here,
    // a part name to every avatar above, and draw the new part in AvatarArt.
    private static final int[] STAGE_LEVELS = {1, 5, 10, 25, 50};

    public static final Avatar DEFAULT = SLIME;

    private final String label;
    private final int unlockLevel;
    private final String[] stageParts;

    Avatar(String label, int unlockLevel, String... stageParts) {
        this.label = label;
        this.unlockLevel = unlockLevel;
        this.stageParts = stageParts;
    }

    public int getUnlockLevel() {
        return unlockLevel;
    }

    public boolean isUnlocked(int level) {
        return level >= unlockLevel;
    }

    // What this avatar gains on reaching the stage, e.g. "Spikes"
    public String getStagePart(int stage) {
        return stageParts[stage];
    }

    public static int stageCount() {
        return STAGE_LEVELS.length;
    }

    public static int maxStage() {
        return STAGE_LEVELS.length - 1;
    }

    // 0 for the starting look, up to maxStage()
    public static int stageFor(int level) {
        int stage = 0;
        while (stage < maxStage() && level >= STAGE_LEVELS[stage + 1]) {
            stage++;
        }
        return stage;
    }

    public static int levelForStage(int stage) {
        return STAGE_LEVELS[stage];
    }

    @Override
    public String toString() {
        return label;
    }
}
