package game;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class SudokuGeneratorTest {

    private static final long[] SEEDS = {1L, 2L, 3L, 42L, 12345L};

    //Helpers

    private static int givensCount(Puzzle p) {
        int n = 0;
        for (int r = 0; r < 9; r++) {
            for (int c = 0; c < 9; c++) {
                if (p.isGiven(r, c)) {
                    n++;
                }
            }
        }
        return n;
    }

    private static int[] givensOf(Puzzle p) {
        int[] g = new int[81];
        for (int i = 0; i < 81; i++) {
            g[i] = p.getGivenValue(i / 9, i % 9);
        }
        return g;
    }

    private static int[] solutionOf(Puzzle p) {
        int[] s = new int[81];
        for (int i = 0; i < 81; i++) {
            s[i] = p.getSolution(i / 9, i % 9);
        }
        return s;
    }

    /** Independent check (does not use the solver): every row, column and block holds 1-9 exactly once. */
    private static boolean isValidSolution(int[] g) {
        Set<Integer> all = Set.of(1, 2, 3, 4, 5, 6, 7, 8, 9);
        for (int unit = 0; unit < 9; unit++) {
            Set<Integer> row = new HashSet<>();
            Set<Integer> col = new HashSet<>();
            Set<Integer> block = new HashSet<>();
            for (int i = 0; i < 9; i++) {
                row.add(g[unit * 9 + i]);
                col.add(g[i * 9 + unit]);
                block.add(g[(unit / 3 * 3 + i / 3) * 9 + unit % 3 * 3 + i % 3]);
            }
            if (!row.equals(all) || !col.equals(all) || !block.equals(all)) {
                return false;
            }
        }
        return true;
    }

    //Determinism

    @Test
    void sameSeedAndDifficultyGiveTheSamePuzzle() {
        for (Difficulty d : Difficulty.values()) {
            for (long seed : SEEDS) {
                Puzzle a = SudokuGenerator.generate(d, seed);
                Puzzle b = SudokuGenerator.generate(d, seed);
                assertEquals(a.encodePuzzle(), b.encodePuzzle());
                assertArrayEquals(solutionOf(a), solutionOf(b));
            }
        }
    }

    @Test
    void differentSeedsGiveDifferentPuzzles() {
        Set<String> boards = new HashSet<>();
        Set<String> solutions = new HashSet<>();
        for (long seed : SEEDS) {
            Puzzle p = SudokuGenerator.generate(Difficulty.MEDIUM, seed);
            boards.add(p.encodePuzzle());
            solutions.add(java.util.Arrays.toString(solutionOf(p)));
        }
        assertEquals(SEEDS.length, boards.size());
        assertEquals(SEEDS.length, solutions.size());
    }

    @Test
    void puzzleFactoryDelegatesToTheGenerator() {
        for (Difficulty d : Difficulty.values()) {
            assertEquals(SudokuGenerator.generate(d, 7L).encodePuzzle(), Puzzle.generatePuzzle(d, 7L).encodePuzzle());
        }
    }

    //Checking correctness of generated puzzle

    @Test
    void solutionIsACompleteValidSudoku() {
        for (Difficulty d : Difficulty.values()) {
            for (long seed : SEEDS) {
                int[] solution = solutionOf(SudokuGenerator.generate(d, seed));
                for (int v : solution) {
                    assertTrue(v >= 1 && v <= 9);
                }
                assertTrue(isValidSolution(solution));
            }
        }
    }

    @Test
    void givensAreTakenFromTheSolution() {
        for (Difficulty d : Difficulty.values()) {
            for (long seed : SEEDS) {
                Puzzle p = SudokuGenerator.generate(d, seed);
                for (int i = 0; i < 81; i++) {
                    int given = p.getGivenValue(i / 9, i % 9);
                    assertTrue(given == 0 || given == p.getSolution(i / 9, i % 9));
                }
            }
        }
    }

    @Test
    void puzzleHasExactlyOneSolution() {
        for (Difficulty d : Difficulty.values()) {
            for (long seed : SEEDS) {
                Puzzle p = SudokuGenerator.generate(d, seed);
                assertEquals(1, SudokuSolver.countSolutions(givensOf(p), 2));
                assertArrayEquals(solutionOf(p), SudokuSolver.solve(givensOf(p)));
            }
        }
    }

    @Test
    void generatedPuzzleSurvivesEncodeAndDecode() {
        for (Difficulty d : Difficulty.values()) {
            Puzzle original = SudokuGenerator.generate(d, 42L);
            Puzzle decoded = Puzzle.decodePuzzle(original.encodePuzzle()); // also runs the validation
            assertEquals(original.encodePuzzle(), decoded.encodePuzzle());
            assertArrayEquals(solutionOf(original), solutionOf(decoded));
        }
    }

    //Difficulty

    @Test
    void easyAndMediumReachTheirTargetGivensExactly() {
        for (long seed : SEEDS) {
            assertEquals(Difficulty.EASY.getTargetGivens(), givensCount(SudokuGenerator.generate(Difficulty.EASY, seed)));
            assertEquals(Difficulty.MEDIUM.getTargetGivens(), givensCount(SudokuGenerator.generate(Difficulty.MEDIUM, seed)));
        }
    }

    @Test
    void hardComesCloseToItsTargetGivens() {
        //The generator makes a single pass, so for some seeds it ends with a few givens more than the target
        int target = Difficulty.HARD.getTargetGivens();
        for (long seed : SEEDS) {
            int givens = givensCount(SudokuGenerator.generate(Difficulty.HARD, seed));
            assertTrue(givens >= target);
            assertTrue(givens <= target + 3);
        }
    }

    @Test
    void neverFewerGivensThanTheTarget() {
        for (Difficulty d : Difficulty.values()) {
            for (long seed : SEEDS) {
                assertTrue(givensCount(SudokuGenerator.generate(d, seed)) >= d.getTargetGivens());
            }
        }
    }

    @Test
    void easierDifficultyHasMoreGivens() {
        for (long seed : SEEDS) {
            int easy = givensCount(SudokuGenerator.generate(Difficulty.EASY, seed));
            int medium = givensCount(SudokuGenerator.generate(Difficulty.MEDIUM, seed));
            int hard = givensCount(SudokuGenerator.generate(Difficulty.HARD, seed));
            assertTrue(easy > medium);
            assertTrue(medium > hard);
        }
    }

    //Seeds

    @Test
    void extremeSeedsStillGiveValidPuzzles() {
        for (long seed : new long[]{0L, -1L, Long.MIN_VALUE, Long.MAX_VALUE}) {
            Puzzle p = SudokuGenerator.generate(Difficulty.EASY, seed);
            assertTrue(isValidSolution(solutionOf(p)));
            assertEquals(1, SudokuSolver.countSolutions(givensOf(p), 2));
            assertEquals(Difficulty.EASY.getTargetGivens(), givensCount(p));
        }
    }
}