package com.qais.routeplanner;

// Coordinates are for drawing only. Road distances come from the graph.
public record Location(String name, int x, int y) {
    public Location {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Location name must be nonempty");
        }
    }
}
