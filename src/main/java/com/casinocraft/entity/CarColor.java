package com.casinocraft.entity;

/** The paint jobs a car can have. Each has its own item and texture. */
public enum CarColor {
    RED("Red"), BLUE("Blue"), BLACK("Black"), WHITE("White"), YELLOW("Taxi Yellow"), PINK("Pink"),
    /** The squad cars the police arrive in; not sold. */
    POLICE("Police");

    public final String label;

    CarColor(String label) {
        this.label = label;
    }

    public String id() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }

    public static CarColor byIndex(int i) {
        CarColor[] v = values();
        return v[Math.floorMod(i, v.length)];
    }
}
