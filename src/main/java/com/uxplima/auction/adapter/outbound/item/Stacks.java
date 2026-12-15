package com.uxplima.auction.adapter.outbound.item;

final class Stacks {

    private Stacks() {}

    static int[] split(int max, int units) {
        if (max < 1) {
            throw new IllegalArgumentException("a stack holds at least one, got: " + max);
        }
        if (units < 1) {
            throw new IllegalArgumentException("units must be at least one, got: " + units);
        }
        int whole = units / max;
        int rest = units % max;
        int[] sizes = new int[whole + (rest > 0 ? 1 : 0)];
        for (int index = 0; index < whole; index++) {
            sizes[index] = max;
        }
        if (rest > 0) {
            sizes[sizes.length - 1] = rest;
        }
        return sizes;
    }
}
