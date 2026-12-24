package dev.mineo.core;

/** The only drawing surface the UI needs. Colors are ARGB. */
public interface Canvas {
    void rect(int x, int y, int w, int h, int argb);
    void text(String text, int x, int y, int argb);
    int textWidth(String text);
    /** Draw the worn armor item in a slot (0 = helmet .. 3 = boots) as a 16x16 icon. */
    void armor(int slot, int x, int y);
    void push(int x, int y, float scale);
    void pop();
}
