package dev.mineo.core;

public final class Option {
    public enum Type { BOOL, INT, CHOICE, COLOR }

    public final String key, label, category;
    public final Type type;
    public final int min, max, def;
    public final String[] choices;

    private Option(String category, String key, String label, Type type, int min, int max, int def, String[] choices) {
        this.category = category; this.key = key; this.label = label; this.type = type;
        this.min = min; this.max = max; this.def = def; this.choices = choices;
    }

    static Option bool(String cat, String key, String label, boolean def) {
        return new Option(cat, key, label, Type.BOOL, 0, 1, def ? 1 : 0, null);
    }

    static Option number(String cat, String key, String label, int min, int max, int def) {
        return new Option(cat, key, label, Type.INT, min, max, def, null);
    }

    static Option choice(String cat, String key, String label, int def, String... choices) {
        return new Option(cat, key, label, Type.CHOICE, 0, choices.length - 1, def, choices);
    }

    static Option color(String cat, String key, String label, int def) {
        return new Option(cat, key, label, Type.COLOR, 0, Theme.SWATCHES.length - 1, def, null);
    }

    int clamp(int v) { return Math.max(min, Math.min(max, v)); }
}
