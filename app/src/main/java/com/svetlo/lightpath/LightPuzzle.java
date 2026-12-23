package com.svetlo.lightpath;

import java.util.Arrays;
import java.util.Random;

final class LightPuzzle {
    static final int SIZE = 5;
    static final int CELL_COUNT = SIZE * SIZE;
    private static final int[] ROW_STEP = {-1, 0, 1, 0};
    private static final int[] COLUMN_STEP = {0, 1, 0, -1};

    static final Level[] LEVELS = {
        new Level("薄雾小径", 8, new int[]{10, 11, 12, 7, 8, 13, 14},
                new int[]{0, 3, 1, 2, 1}),
        new Level("穿过松林", 13, new int[]{20, 15, 16, 11, 12, 13, 18, 23, 24},
                new int[]{1, 2, 1, 0, 2, 1, 3}),
        new Level("河湾回声", 19, new int[]{0, 5, 10, 11, 16, 21, 22, 17, 18, 13, 14},
                new int[]{1, 3, 1, 1, 2, 3, 1, 2, 1}),
        new Level("灯塔之夜", 25,
                new int[]{0, 1, 6, 11, 10, 15, 20, 21, 22, 17, 12, 7, 2, 3, 8, 13, 18, 19, 24},
                new int[]{2, 1, 1, 3, 0, 2, 1, 3, 1, 0, 1, 2, 1, 1, 1, 2, 3})
    };

    static final class Level {
        final String title;
        final int source;
        final int destination;
        final int[] initial;

        Level(String title, long seed, int[] route, int[] turns) {
            this.title = title;
            this.source = route[0];
            this.destination = route[route.length - 1];
            this.initial = new int[CELL_COUNT];

            Random random = new Random(seed);
            for (int i = 0; i < initial.length; i++) {
                int tile = random.nextInt(5);
                if (tile < 3) {
                    initial[i] = rotate(tile == 0 ? 5 : 3, random.nextInt(4));
                }
            }
            initial[source] = connection(source, route[1]);
            initial[destination] = connection(destination, route[route.length - 2]);
            for (int i = 1; i < route.length - 1; i++) {
                int cell = route[i];
                int links = connection(cell, route[i - 1]) | connection(cell, route[i + 1]);
                initial[cell] = rotate(links, turns[i - 1]);
            }
        }
    }

    final Level level;
    final int[] cells;
    final boolean[] lit = new boolean[CELL_COUNT];
    int moves;
    boolean solved;

    LightPuzzle(Level level, int[] savedCells, int savedMoves) {
        this.level = level;
        cells = level.initial.clone();
        if (savedCells != null && savedCells.length == CELL_COUNT) {
            System.arraycopy(savedCells, 0, cells, 0, CELL_COUNT);
            moves = savedMoves;
        }
        trace();
    }

    boolean canTurn(int index) {
        return !solved && cells[index] != 0 && index != level.source && index != level.destination;
    }

    void turn(int index) {
        if (canTurn(index)) {
            cells[index] = rotate(cells[index], 1);
            moves++;
            trace();
        }
    }

    private void trace() {
        Arrays.fill(lit, false);
        int cell = level.source;
        int outgoing = cells[cell];

        while (true) {
            lit[cell] = true;
            if (cell == level.destination) {
                solved = true;
                return;
            }

            int direction = Integer.numberOfTrailingZeros(outgoing);
            int next = neighbor(cell, direction);
            int incoming = 1 << ((direction + 2) % 4);
            if (next == -1 || lit[next] || (cells[next] & incoming) == 0) {
                return;
            }
            cell = next;
            outgoing = cells[cell] & ~incoming;
        }
    }

    private static int rotate(int links, int turns) {
        for (int i = 0; i < turns; i++) {
            links = (links << 1 & 15) | (links >>> 3);
        }
        return links;
    }

    private static int connection(int from, int to) {
        for (int direction = 0; direction < 4; direction++) {
            if (neighbor(from, direction) == to) {
                return 1 << direction;
            }
        }
        throw new IllegalArgumentException("Route cells must be adjacent");
    }

    private static int neighbor(int index, int direction) {
        int row = index / SIZE + ROW_STEP[direction];
        int column = index % SIZE + COLUMN_STEP[direction];
        if (row < 0 || row >= SIZE || column < 0 || column >= SIZE) {
            return -1;
        }
        return row * SIZE + column;
    }
}
