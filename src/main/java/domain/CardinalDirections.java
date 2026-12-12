package domain;

/**
 * Helper vectors to generate graph.
 * <b>DO NOT REORDER OR EDIT:</b> the code uses {@code values()[i]} calls,
 */
enum CardinalDirections {
    NORTH_WEST(-1, 1),
    NORTH_EAST(0, 1),
    EAST(1, 0),
    SOUTH_EAST(1, -1),
    SOUTH_WEST(0, -1),
    WEST(-1, 0);

    final int dx;
    final int dy;

    CardinalDirections(int dx, int dy) {
        this.dx = dx;
        this.dy = dy;
    }

}
