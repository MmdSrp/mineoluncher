package dev.mineo.core;

import java.util.ArrayDeque;

/** Clicks in the last second. It only counts real clicks and never generates them. */
public final class ClickCounter {
    private final ArrayDeque<Long> times = new ArrayDeque<Long>();

    public void click(long now) { times.add(now); }

    public int cps(long now) {
        while (!times.isEmpty() && now - times.peekFirst() >= 1000) times.removeFirst();
        return times.size();
    }
}
