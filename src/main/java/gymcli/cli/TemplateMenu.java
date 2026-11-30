package gymcli.cli;

import gymcli.db.Database;
import gymcli.model.Exercise;
import gymcli.model.WorkoutTemplate;
import gymcli.repository.TemplateRepository;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class TemplateMenu {
    // 2.5 is the smallest jump you can make with a pair of 1.25 kg plates, so it's a sensible default.
    private static final double DEFAULT_INCREMENT = 2.5;

    private final ConsoleInput input;
    private final TemplateRepository templates;

    public TemplateMenu(ConsoleInput input, Database database) {
        this.input = input;
        this.templates = new TemplateRepository(database);
    }

    public void run() throws SQLException {
        while (true) {
            System.out.println();
            System.out.println("--- Workout templates ---");
            System.out.println("1) List templates");
            System.out.println("2) Create template");
            System.out.println("0) Back");
            switch (input.readInt("> ", 0, 2)) {
                case 1 -> listTemplates();
                case 2 -> createTemplate();
                default -> {
                    return;
                }
            }
        }
    }

    static void printTemplate(WorkoutTemplate template) {
        System.out.println();
        System.out.println(template.name());
        List<Exercise> exercises = template.exercises();
        if (exercises.isEmpty()) {
            System.out.println("  (no exercises)");
        }
        for (int i = 0; i < exercises.size(); i++) {
            System.out.println("  " + (i + 1) + ". " + describe(exercises.get(i)));
        }
    }

    static String describe(Exercise exercise) {
        return String.format("%s - %d x %d-%d reps, +%s per jump",
                exercise.name(), exercise.targetSets(), exercise.minReps(), exercise.maxReps(),
                Formatting.weight(exercise.weightIncrement()));
    }

    private void listTemplates() throws SQLException {
        List<WorkoutTemplate> all = templates.findAll();
        if (all.isEmpty()) {
            System.out.println("No templates yet. Pick 'Create template' to make one.");
            return;
        }
        all.forEach(TemplateMenu::printTemplate);
    }

    private void createTemplate() throws SQLException {
        String name = readNewTemplateName("Template name (e.g. Push Day): ");
        List<Exercise> exercises = new ArrayList<>();
        do {
            exercises.add(readExercise());
        } while (input.confirm("Add another exercise?"));
        templates.create(name, exercises);
        System.out.println("Saved '" + name + "' with " + exercises.size() + " exercise(s).");
    }

    private String readNewTemplateName(String prompt) throws SQLException {
        while (true) {
            String name = input.readNonEmpty(prompt);
            if (!templates.nameExists(name)) {
                return name;
            }
            System.out.println("A template called '" + name + "' already exists.");
        }
    }

    private Exercise readExercise() {
        String name = input.readNonEmpty("  Exercise name: ");
        int sets = input.readInt("  Number of sets: ", 1, 20);
        int minReps = input.readInt("  Bottom of rep range: ", 1, 100);
        int maxReps = input.readInt("  Top of rep range: ", minReps, 100);
        double increment = input.readDouble("  Weight to add when you progress", 0.1, 100, DEFAULT_INCREMENT);
        return new Exercise(0, name, sets, minReps, maxReps, increment);
    }
}