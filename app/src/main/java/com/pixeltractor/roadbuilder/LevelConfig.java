package com.pixeltractor.roadbuilder;

/** Definition of one construction site. */
public final class LevelConfig {
    public final String name;
    public final int width;
    public final long seed;
    /** Pairs of [firstTile, lastTile] for river channels. */
    public final int[][] rivers;
    public final float rockChance;
    public final int goal;
    public final int startMoney;
    public final int startPipes;
    public final int startSoil;

    public LevelConfig(String name, int width, long seed, int[][] rivers,
                       float rockChance, int goal, int startMoney, int startPipes,
                       int startSoil) {
        this.name = name;
        this.width = width;
        this.seed = seed;
        this.rivers = rivers;
        this.rockChance = rockChance;
        this.goal = goal;
        this.startMoney = startMoney;
        this.startPipes = startPipes;
        this.startSoil = startSoil;
    }

    public static final LevelConfig[] LEVELS = {
            new LevelConfig("GREEN VALLEY", 150, 10101L,
                    new int[][]{{50, 59}}, 0.04f, 3, 180, 6, 6),
            new LevelConfig("ROCKY PASS", 180, 20202L,
                    new int[][]{{78, 89}}, 0.11f, 4, 220, 8, 8),
            new LevelConfig("TWO RIVERS", 220, 30303L,
                    new int[][]{{55, 66}, {140, 151}}, 0.09f, 5, 300, 10, 10),
            new LevelConfig("MEGA BUILD", 260, 40404L,
                    new int[][]{{60, 72}, {160, 172}}, 0.13f, 6, 360, 12, 12)
    };
}
