package gymcli.progression;

import gymcli.model.Exercise;
import gymcli.model.LoggedSet;
import org.junit.jupiter.api.Test;

import java.util.List;

import static gymcli.progression.Suggestion.Action.DECREASE;
import static gymcli.progression.Suggestion.Action.INCREASE;
import static gymcli.progression.Suggestion.Action.REPEAT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProgressionCalculatorTest {
    private final ProgressionCalculator calculator = new ProgressionCalculator();
    private final Exercise bench = new Exercise(1, "Bench Press", 3, 8, 12, 2.5);

    @Test
    void noHistoryGivesNoSuggestion() {
        assertTrue(calculator.suggestNext(bench, List.of()).isEmpty());
    }

    @Test
    void increasesWhenEverySetHitsTopOfRange() {
        Suggestion suggestion = suggest(bench, set(1, 60, 12), set(2, 60, 12), set(3, 60, 12));
        assertEquals(62.5, suggestion.weight());
        assertEquals(INCREASE, suggestion.action());
    }

    @Test
    void repeatsWhenOneSetFallsShort() {
        Suggestion suggestion = suggest(bench, set(1, 60, 12), set(2, 60, 12), set(3, 60, 10));
        assertEquals(60, suggestion.weight());
        assertEquals(REPEAT, suggestion.action());
    }

    @Test
    void repeatsWhenFewerSetsThanPlannedWereDone() {
        Suggestion suggestion = suggest(bench, set(1, 60, 12), set(2, 60, 12));
        assertEquals(REPEAT, suggestion.action());
    }

    @Test
    void decreasesWhenEverySetMissesBottomOfRange() {
        Suggestion suggestion = suggest(bench, set(1, 60, 6), set(2, 60, 5), set(3, 60, 5));
        assertEquals(57.5, suggestion.weight());
        assertEquals(DECREASE, suggestion.action());
    }

    @Test
    void ignoresLighterWarmUpSets() {
        Suggestion suggestion = suggest(bench, set(1, 40, 5), set(2, 60, 12), set(3, 60, 12), set(4, 60, 12));
        assertEquals(62.5, suggestion.weight());
        assertEquals(INCREASE, suggestion.action());
    }

    @Test
    void neverSuggestsNegativeWeight() {
        Exercise raise = new Exercise(2, "Lateral Raise", 3, 8, 12, 5);
        Suggestion suggestion = suggest(raise, set(1, 2.5, 4), set(2, 2.5, 4), set(3, 2.5, 3));
        assertEquals(0, suggestion.weight());
    }

    @Test
    void roundsAwayFloatingPointDrift() {
        Exercise curl = new Exercise(3, "Curl", 1, 8, 12, 0.1);
        assertEquals(60.3, suggest(curl, set(1, 60.2, 12)).weight());
    }

    private Suggestion suggest(Exercise exercise, LoggedSet... sets) {
        return calculator.suggestNext(exercise, List.of(sets)).orElseThrow();
    }

    private static LoggedSet set(int number, double weight, int reps) {
        return new LoggedSet(number, weight, reps);
    }
}