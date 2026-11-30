package gymcli.progression;

import gymcli.model.Exercise;
import gymcli.model.LoggedSet;

import java.util.List;
import java.util.Optional;

/**
 * Works out the next weight using double progression: stay at a weight until every working set
 * reaches the top of the rep range, then add the exercise's increment.
 *
 * I chose this over plain linear progression (+increment every session) because linear stalls
 * quickly past beginner weights. Here the extra reps fill the gap between plate jumps, and the rep
 * range already stored on each exercise tells us when you're ready to move up.
 */
public class ProgressionCalculator {

    public Optional<Suggestion> suggestNext(Exercise exercise, List<LoggedSet> lastSession) {
        if (lastSession.isEmpty()) {
            return Optional.empty();
        }

        // Only sets at the heaviest weight count. Lighter warm-up or back-off sets are done for
        // different reps on purpose and shouldn't block or trigger a weight jump.
        double workingWeight = lastSession.stream().mapToDouble(LoggedSet::weight).max().orElseThrow();
        List<LoggedSet> workingSets = lastSession.stream()
                .filter(set -> set.weight() == workingWeight)
                .toList();

        boolean hitTopOfRangeOnEverySet = workingSets.size() >= exercise.targetSets()
                && workingSets.stream().allMatch(set -> set.reps() >= exercise.maxReps());
        if (hitTopOfRangeOnEverySet) {
            double heavier = roundToHundredths(workingWeight + exercise.weightIncrement());
            return Optional.of(new Suggestion(heavier, Suggestion.Action.INCREASE));
        }

        boolean missedBottomOfRangeOnEverySet = workingSets.stream().allMatch(set -> set.reps() < exercise.minReps());
        if (missedBottomOfRangeOnEverySet) {
            double lighter = roundToHundredths(Math.max(0, workingWeight - exercise.weightIncrement()));
            return Optional.of(new Suggestion(lighter, Suggestion.Action.DECREASE));
        }

        return Optional.of(new Suggestion(workingWeight, Suggestion.Action.REPEAT));
    }

    // Doubles drift with increments like 0.1 (60.2 + 0.1 = 60.300000000000004), and that would
    // then show up in the prompt, so suggestions are kept to two decimal places.
    private static double roundToHundredths(double weight) {
        return Math.round(weight * 100) / 100.0;
    }
}