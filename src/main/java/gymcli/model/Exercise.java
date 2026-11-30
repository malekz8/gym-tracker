package gymcli.model;

/** One exercise in a template. id is 0 for an exercise that hasn't been saved yet. */
public record Exercise(int id, String name, int targetSets, int minReps, int maxReps, double weightIncrement) {
    public Exercise {
        // The progression rules compare reps against this range, so an inverted range would break them.
        if (minReps > maxReps) {
            throw new IllegalArgumentException("minReps must not be greater than maxReps");
        }
    }
}