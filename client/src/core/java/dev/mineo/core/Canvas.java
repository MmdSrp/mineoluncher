package dev.mineo.core;

/** The only drawing primitives the UI needs. Colors are ARGB. */
public interface Canvas {
    void rect(int x, int y, int w, int h, int argb);
    /** Draw part of assets/mineo/ui/NAME.png (source in texture pixels), tinted. */
    void image(String name, int u, int v, int uw, int vh, int x, int y, int w, int h, int tint);
    /** Draw the worn armor item in a slot (0 = helmet .. 3 = boots) as a 16x16 icon. */
    void armor(int slot, int x, int y);
    void push(int x, int y, float scale);
    void pop();
}
