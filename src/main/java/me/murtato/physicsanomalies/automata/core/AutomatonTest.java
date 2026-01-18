package me.murtato.physicsanomalies.automata.core;

public class AutomatonTest {

    public static void main(String[] args) {

        Automaton a = new Automaton();

        // Seed a single excited cell
        a.cell(8, 8, 8).setE(5);

        // Step once
        a.step();

        // Center should decay
        assert a.cell(8, 8, 8).E() == 4;

        // Neighbors should gain excitation
        assert a.cell(9, 8, 8).E() > 0;
        assert a.cell(7, 8, 8).E() > 0;
        assert a.cell(8, 9, 8).E() > 0;
        assert a.cell(8, 7, 8).E() > 0;
        assert a.cell(8, 8, 9).E() > 0;
        assert a.cell(8, 8, 7).E() > 0;

        // Symmetry test
        assert a.cell(9, 8, 8).E() == a.cell(7, 8, 8).E();
        assert a.cell(8, 9, 8).E() == a.cell(8, 7, 8).E();

        // Run multiple steps: excitation should not explode
        for (int i = 0; i < 20; i++) {
            a.step();
        }

        int total = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    total += a.cell(8 + dx, 8 + dy, 8 + dz).E();
                }
            }
        }

        assert total > 0;
        assert total < 16 * 27; // sanity upper bound


        System.out.println("STEP 2 tests PASSED.");

        // Boundary injection test
        Automaton b = new Automaton();

        // Inject excitation on one face
        for (int y = 0; y < 16; y++) {
            for (int z = 0; z < 16; z++) {
                b.injectBoundary(0, y, z, 5);
            }
        }

        // Step several times
        for (int i = 0; i < 5; i++) {
            b.step();
        }

        // Interior near boundary should be excited
        assert b.cell(1, 8, 8).E() > 0;
        assert b.cell(2, 8, 8).E() > 0;

        // Excitation should penetrate several layers inward
        assert b.cell(1, 8, 8).E() > 0;
        assert b.cell(2, 8, 8).E() > 0;
        assert b.cell(3, 8, 8).E() > 0;
        System.out.println("Boundary tests pass.");

        Automaton c = new Automaton();

        // Dead system
        for (int i = 0; i < 10; i++) c.step();
        assert c.totalActivity() == 0;

        // Energized boundary
        for (int y = 0; y < 16; y++) {
            for (int z = 0; z < 16; z++) {
                c.injectBoundary(0, y, z, 5);
            }
        }
        for (int i = 0; i < 5; i++) c.step();

        assert c.totalActivity() > 0;
        assert c.activeCellCount() > 0;

        System.out.println("Metric tests pass.");




    }
}
