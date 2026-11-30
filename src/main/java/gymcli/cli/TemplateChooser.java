package gymcli.cli;

import gymcli.model.WorkoutTemplate;
import gymcli.repository.TemplateRepository;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/** Asks the user to pick one of their templates. Several menus need this, so it lives in one place. */
public class TemplateChooser {
    private final ConsoleInput input;
    private final TemplateRepository templates;

    public TemplateChooser(ConsoleInput input, TemplateRepository templates) {
        this.input = input;
        this.templates = templates;
    }

    public Optional<WorkoutTemplate> choose(String question) throws SQLException {
        List<WorkoutTemplate> all = templates.findAll();
        if (all.isEmpty()) {
            System.out.println("You don't have any templates yet. Create one under 'Manage workout templates'.");
            return Optional.empty();
        }
        System.out.println(question);
        return input.choose(all, WorkoutTemplate::name);
    }
}