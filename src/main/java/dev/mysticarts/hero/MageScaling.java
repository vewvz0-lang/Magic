package dev.mysticarts.hero;

public final class MageScaling {
    public static final float DAMAGE_MULTIPLIER = 3;

    private MageScaling() {}

    public static int manaCapacity(int rank) {
        return 300 + 60 * rank;
    }

    public static int bonusHealth(int rank) {
        return 40 + 12 * rank;
    }
}
