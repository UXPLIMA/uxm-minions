package com.uxplima.minions.domain;

import java.util.Locale;

public enum Facing {
    NORTH(0, -1, 180.0f),
    EAST(1, 0, 270.0f),
    SOUTH(0, 1, 0.0f),
    WEST(-1, 0, 90.0f);

    private final int stepX;
    private final int stepZ;
    private final float yaw;

    Facing(int stepX, int stepZ, float yaw) {
        this.stepX = stepX;
        this.stepZ = stepZ;
        this.yaw = yaw;
    }

    public int stepX() {
        return stepX;
    }

    public int stepZ() {
        return stepZ;
    }

    public Facing right() {
        return switch (this) {
            case NORTH -> EAST;
            case EAST -> SOUTH;
            case SOUTH -> WEST;
            case WEST -> NORTH;
        };
    }

    public Facing left() {
        return switch (this) {
            case NORTH -> WEST;
            case WEST -> SOUTH;
            case SOUTH -> EAST;
            case EAST -> NORTH;
        };
    }

    public Facing opposite() {
        return right().right();
    }

    public float yaw() {
        return yaw;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Facing parse(String text) {
        for (Facing facing : values()) {
            if (facing.name().equalsIgnoreCase(text.trim())) {
                return facing;
            }
        }
        throw new IllegalArgumentException("not a facing: " + text);
    }
}
