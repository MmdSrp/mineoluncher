package dev.mineo.core;

/** Counts your own consecutive hits. Display only: it never attacks. */
public final class Combo {
    private int count;
    private long last;

    public void hit(long now) {
        if (now - last > 3000) count = 0;
        count++;
        last = now;
    }

    public void reset() { count = 0; }

    public int get(long now) { return now - last > 3000 ? 0 : count; }
}
