package gymcli.cli;

import gymcli.db.Database;
import gymcli.model.Exercise;
import gymcli.model.WorkoutTemplate;
import gymcli.repository.TemplateRepository;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class TemplateMenu {
    // 2.5 is the smallest jump you can make with a pair of 1.25 kg plates, so it's a sensible default.
    private static final double DEFAULT_INCREMENT = 2.5;

    private final ConsoleInput input;
    private final TemplateRepository templates;
    private final TemplateChooser chooser;

    public TemplateMenu(ConsoleInput input, Database database) {
        this.input = input;
        this.templates = new TemplateRepository(database);
        this.chooser = new TemplateChooser(input, templates);
    }

    public void run() throws SQLException {
        while (true) {
            System.out.println();
            System.out.println("--- Workout templates ---");
            System.out.println("1) List templates");
            System.out.println("2) Create template");
            System.out.println("3) Edit template");
            System.out.println("0) Back");
            switch (input.readInt("> ", 0, 3)) {
                case 1 -> listTemplates();
                case 2 -> createTemplate();
                case 3 -> editTemplate();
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

    private void editTemplate() throws SQLException {
        Optional<WorkoutTemplate> chosen = chooser.choose("Which template do you want to edit?");
        if (chosen.isEmpty()) {
            return;
        }
        int templateId = chosen.get().id();

        while (true) {
            // Reloaded every pass so the printout shows the edit just made. It comes back empty
            // once the template has been deleted, which is what ends this loop after a delete.
            Optional<WorkoutTemplate> current = templates.findById(templateId);
            if (current.isEmpty()) {
                return;
            }
            WorkoutTemplate template = current.get();
            printTemplate(template);
            System.out.println();
            System.out.println("1) Rename");
            System.out.println("2) Add exercise");
            System.out.println("3) Change an exercise");
            System.out.println("4) Remove an exercise");
            System.out.println("5) Delete this template");
            System.out.println("0) Back");
            switch (input.readInt("> ", 0, 5)) {
                case 1 -> templates.rename(template.id(), readNewTemplateName("New name: "));
                case 2 -> templates.addExercise(template.id(), readExercise());
                case 3 -> changeExercise(template);
                case 4 -> removeExercise(template);
                case 5 -> deleteTemplate(template);
                default -> {
                    return;
                }
            }
        }
    }

    private void changeExercise(WorkoutTemplate template) throws SQLException {
        Optional<Exercise> exercise = chooseExercise(template);
        if (exercise.isEmpty()) {
            return;
        }
        System.out.println("Re-enter the details for " + exercise.get().name() + ":");
        // Updating in place instead of remove + add keeps the exercise id, so its logged
        // history stays attached and progression carries on from where it was.
        templates.updateExercise(exercise.get().id(), readExercise());
    }

    private void removeExercise(WorkoutTemplate template) throws SQLException {
        Optional<Exercise> exercise = chooseExercise(template);
        if (exercise.isPresent()
                && input.confirm("Remove " + exercise.get().name() + " (this also deletes sets logged for it)?")) {
            templates.removeExercise(exercise.get().id());
        }
    }

    private void deleteTemplate(WorkoutTemplate template) throws SQLException {
        if (input.confirm("Delete '" + template.name() + "' and everything logged with it?")) {
            templates.delete(template.id());
            System.out.println("Deleted.");
        }
    }

    private Optional<Exercise> chooseExercise(WorkoutTemplate template) {
        if (template.exercises().isEmpty()) {
            System.out.println("This template has no exercises yet.");
            return Optional.empty();
        }
        System.out.println("Which exercise?");
        return input.choose(template.exercises(), Exercise::name);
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