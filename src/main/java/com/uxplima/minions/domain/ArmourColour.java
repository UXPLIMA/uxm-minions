package com.uxplima.minions.domain;

public record ArmourColour(int red, int green, int blue) {

    public ArmourColour {
        check(red, "red");
        check(green, "green");
        check(blue, "blue");
    }

    private static void check(int channel, String name) {
        if (channel < 0 || channel > 255) {
            throw new IllegalArgumentException(name + " must be between 0 and 255, got: " + channel);
        }
    }

    public int packed() {
        return (red << 16) | (green << 8) | blue;
    }
}
