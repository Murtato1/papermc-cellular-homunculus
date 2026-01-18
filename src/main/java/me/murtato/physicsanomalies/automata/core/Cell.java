package me.murtato.physicsanomalies.automata.core;

public final class Cell {

    // All values are clamped to [0, 15]
    private int E; // excitation
    private int A; // activation memory
    private int P; // phase (Φ)
    private int D; // decay bias

    public Cell() {
        this(0, 0, 0, 0);
    }

    public Cell(int E, int A, int P, int D) {
        this.E = clamp(E);
        this.A = clamp(A);
        this.P = clamp(P);
        this.D = clamp(D);
    }

    private int clamp(int v) {
        if (v < 0) return 0;
        if (v > 15) return 15;
        return v;
    }

    // --- getters ---
    public int E() { return E; }
    public int A() { return A; }
    public int P() { return P; }
    public int D() { return D; }

    // --- controlled mutation ---
    public void setE(int v) { E = clamp(v); }
    public void setA(int v) { A = clamp(v); }
    public void setP(int v) { P = clamp(v); }
    public void setD(int v) { D = clamp(v); }

    public void addE(int dv) { setE(E + dv); }
    public void addA(int dv) { setA(A + dv); }
    public void addP(int dv) { setP((P + dv) & 0xF); } // modulo 16
    public void addD(int dv) { setD(D + dv); }

    @Override
    public String toString() {
        return String.format("Cell[E=%d,A=%d,P=%d,D=%d]", E, A, P, D);
    }
}