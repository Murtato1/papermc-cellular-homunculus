package me.murtato.physicsanomalies.automata.core;
public final class Automaton {

    public static final int SIZE = 16;

    private Cell[][][] grid;
    private Cell[][][] next;
    private int lastActivity = 0;


    public Automaton() {
        grid = new Cell[SIZE][SIZE][SIZE];
        next = new Cell[SIZE][SIZE][SIZE];

        for (int x = 0; x < SIZE; x++) {
            for (int y = 0; y < SIZE; y++) {
                for (int z = 0; z < SIZE; z++) {
                    grid[x][y][z] = new Cell();
                    next[x][y][z] = new Cell();
                }
            }
        }
    }

    // Safe access with bounds checking
    public Cell cell(int x, int y, int z) {
        if (!inBounds(x, y, z)) {
            throw new IndexOutOfBoundsException(
                String.format("Cell index out of bounds: (%d,%d,%d)", x, y, z)
            );
        }
        return grid[x][y][z];
    }

    public boolean inBounds(int x, int y, int z) {
        return x >= 0 && x < SIZE
            && y >= 0 && y < SIZE
            && z >= 0 && z < SIZE;
    }

    boolean isBoundary(int x, int y, int z) {
        return x == 0 || x == 15
            || y == 0 || y == 15
            || z == 0 || z == 15;
    }

    public void injectBoundary(int x, int y, int z, int strength) {
        if (!inBounds(x, y, z)) return;
        if (!isBoundary(x, y, z)) return;
    
        grid[x][y][z].setE(strength);
    }

    public void inject(int x, int y, int z, int delta) {
        Cell c = cell(x, y, z);
        c.addE(delta);
    }
    
    
    

    // Deterministic reset (important for testing)
    public void clear() {
        for (int x = 0; x < SIZE; x++) {
            for (int y = 0; y < SIZE; y++) {
                for (int z = 0; z < SIZE; z++) {
                    grid[x][y][z].setE(0);
                    grid[x][y][z].setA(0);
                    grid[x][y][z].setP(0);
                    grid[x][y][z].setD(0);
                }
            }
        }
    }

    public int totalActivity() {
        int sum = 0;
        for (int x = 1; x < 15; x++) {
            for (int y = 1; y < 15; y++) {
                for (int z = 1; z < 15; z++) {
                    sum += Math.max(0, grid[x][y][z].E());
                }
            }
        }
        return sum;
    }

    public int activeCellCount() {
        int count = 0;
        for (int x = 1; x < 15; x++) {
            for (int y = 1; y < 15; y++) {
                for (int z = 1; z < 15; z++) {
                    if (grid[x][y][z].E() > 0) count++;
                }
            }
        }
        return count;
    }

    public int activityFlux() {
        int current = totalActivity();
        int flux = Math.abs(current - lastActivity);
        lastActivity = current;
        return flux;
    }

    public int symmetryScore() {
        int score = 0;
        for (int x = 1; x < 8; x++) {
            for (int y = 1; y < 15; y++) {
                for (int z = 1; z < 15; z++) {
                    if (grid[x][y][z].E() == grid[15-x][y][z].E()) {
                        score++;
                    }
                }
            }
        }
        return score;
    }
    
    
    
    

    public int size() {
        return SIZE;
    }

    private static final int[][] NEIGHBORS = {
        { 1, 0, 0}, {-1, 0, 0},
        { 0, 1, 0}, { 0,-1, 0},
        { 0, 0, 1}, { 0, 0,-1}
    };

    private int neighborExcitationSum(int x, int y, int z) {
        int sum = 0;
        for (int[] d : NEIGHBORS) {
            int nx = x + d[0];
            int ny = y + d[1];
            int nz = z + d[2];
            if (inBounds(nx, ny, nz)) {
                sum += grid[nx][ny][nz].E();
            }
        }
        return sum;
    }

    private int gradientGain(int x, int y, int z) {
        int e = grid[x][y][z].E();
        int gain = 0;
    
        int[][] dirs = {
            {1,0,0}, {-1,0,0},
            {0,1,0}, {0,-1,0},
            {0,0,1}, {0,0,-1}
        };
    
        for (int[] d : dirs) {
            int nx = x + d[0];
            int ny = y + d[1];
            int nz = z + d[2];
    
            if (nx < 0 || nx >= SIZE ||
                ny < 0 || ny >= SIZE ||
                nz < 0 || nz >= SIZE)
                continue;
    
            int dE = grid[nx][ny][nz].E() - e;
            if (dE > 0) {
                gain += dE / 2;   // nonlinear pull
            }
        }
        return gain;
    }
    

    public void step() {
        for (int x = 0; x < SIZE; x++) {
            for (int y = 0; y < SIZE; y++) {
                for (int z = 0; z < SIZE; z++) {

                    if (isBoundary(x, y, z)) {
                        next[x][y][z].setE(grid[x][y][z].E());
                        continue;
                    }
                    

                    Cell c = grid[x][y][z];
                    Cell n = next[x][y][z];
                    
                    int e = c.E();
                    int neighborSum = neighborExcitationSum(x, y, z);
                    
                    // --- excitation gain (bounded) ---
                    int gain = gradientGain(x, y, z);

                    
                    // --- nonlinear decay ---
                    int decay = Math.max(1, e / 6);
                    
                    // --- update ---
                    int Enew = Math.max(0, e + gain - decay);
                    
                    // Optional activity accumulator (safe)
                    int Anew = Math.max(0, c.A() + (Enew > 0 ? 1 : -1));
                    
                    n.setE(Enew);
                    n.setA(Anew);
                    n.setP(c.P() + 1);
                    n.setD(c.D());
                }
            }
        }

        // swap buffers
        for (int x = 0; x < SIZE; x++) {
            for (int y = 0; y < SIZE; y++) {
                for (int z = 0; z < SIZE; z++) {
                    Cell a = grid[x][y][z];
                    Cell b = next[x][y][z];

                    a.setE(b.E());
                    a.setA(b.A());
                    a.setP(b.P());
                    a.setD(b.D());
                }
            }
        }
        Cell[][][] tmp = grid;
        grid = next;
        next = tmp;
        
    }


}