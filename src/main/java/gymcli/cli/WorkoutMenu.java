package gymcli.cli;

import gymcli.db.Database;
import gymcli.model.Exercise;
import gymcli.model.LoggedSet;
import gymcli.model.ScheduledWorkout;
import gymcli.model.WorkoutTemplate;
import gymcli.progression.ProgressionCalculator;
import gymcli.progression.Suggestion;
import gymcli.repository.ScheduleRepository;
import gymcli.repository.TemplateRepository;
import gymcli.repository.WorkoutLogRepository;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public class WorkoutMenu {
    // Loose upper limits: they're only there to catch typos like an extra zero.
    private static final double MAX_WEIGHT = 1000;
    private static final int MAX_REPS = 100;

    private final ConsoleInput input;
    private final TemplateRepository templates;
    private final TemplateChooser chooser;
    private final WorkoutLogRepository workoutLog;
    private final ScheduleRepository schedule;
    private final ProgressionCalculator progression = new ProgressionCalculator();

    public WorkoutMenu(ConsoleInput input, Database database) {
        this.input = input;
        this.templates = new TemplateRepository(database);
        this.chooser = new TemplateChooser(input, templates);
        this.workoutLog = new WorkoutLogRepository(database);
        this.schedule = new ScheduleRepository(database);
    }

    public void logWorkout() throws SQLException {
        Optional<WorkoutTemplate> chosen = todaysScheduledWorkout();
        if (chosen.isEmpty()) {
            chosen = chooser.choose("Which workout are you logging?");
        }
        if (chosen.isEmpty()) {
            return;
        }
        WorkoutTemplate template = chosen.get();
        if (template.exercises().isEmpty()) {
            System.out.println("'" + template.name() + "' has no exercises yet. Add some under 'Manage workout templates'.");
            return;
        }

        System.out.println("Logging " + template.name() + ". Press Enter to accept a weight shown in [brackets].");
        Map<Integer, List<LoggedSet>> setsByExerciseId = new LinkedHashMap<>();
        for (Exercise exercise : template.exercises()) {
            setsByExerciseId.put(exercise.id(), logExercise(exercise));
        }
        // Saved only at the end so a workout abandoned halfway (Ctrl+D) doesn't leave a partial
        // session behind that would skew the next suggestion.
        workoutLog.saveSession(template.id(), LocalDate.now(), setsByExerciseId);
        System.out.println("Workout saved.");
    }

    /** If today has a workout scheduled, offer it first so the usual case is a single "y". */
    private Optional<WorkoutTemplate> todaysScheduledWorkout() throws SQLException {
        Optional<ScheduledWorkout> today = schedule.findForDay(LocalDate.now().getDayOfWeek());
        if (today.isEmpty() || !input.confirm("Log today's scheduled workout, " + today.get().templateName() + "?")) {
            return Optional.empty();
        }
        return templates.findById(today.get().templateId());
    }

    private List<LoggedSet> logExercise(Exercise exercise) throws SQLException {
        System.out.println();
        System.out.println(TemplateMenu.describe(exercise));
        List<LoggedSet> lastSession = workoutLog.findLastSessionSets(exercise.id());
        Optional<Suggestion> suggestion = progression.suggestNext(exercise, lastSession);
        if (suggestion.isEmpty()) {
            System.out.println("  First time logging this one - enter your starting weight.");
            return readSets(exercise, null);
        }
        System.out.println("  Last time: " + summarize(lastSession));
        System.out.println("  Suggestion: " + explain(suggestion.get(), exercise));
        return readSets(exercise, suggestion.get().weight());
    }

    private List<LoggedSet> readSets(Exercise exercise, Double startingWeight) {
        List<LoggedSet> sets = new ArrayList<>();
        Double defaultWeight = startingWeight;
        for (int setNumber = 1; setNumber <= exercise.targetSets(); setNumber++) {
            double weight = input.readDouble("  Set " + setNumber + " weight", 0, MAX_WEIGHT, defaultWeight);
            int reps = input.readInt("  Set " + setNumber + " reps: ", 0, MAX_REPS);
            sets.add(new LoggedSet(setNumber, weight, reps));
            // The next set defaults to what you just lifted: if you changed weight mid-exercise,
            // you almost always stay at the new weight for the remaining sets.
            defaultWeight = weight;
        }
        return sets;
    }

    private static String summarize(List<LoggedSet> sets) {
        return sets.stream()
                .map(set -> Formatting.weight(set.weight()) + "x" + set.reps())
                .collect(Collectors.joining(", "));
    }

    private static String explain(Suggestion suggestion, Exercise exercise) {
        String weight = Formatting.weight(suggestion.weight());
        return switch (suggestion.action()) {
            case INCREASE -> "every set hit " + exercise.maxReps() + " reps, go up to " + weight;
            case REPEAT -> "stay at " + weight + " until every set reaches " + exercise.maxReps() + " reps";
            case DECREASE -> "no set reached " + exercise.minReps() + " reps, drop to " + weight;
        };
    }
}