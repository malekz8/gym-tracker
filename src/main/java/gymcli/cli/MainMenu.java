package gymcli.cli;

import gymcli.db.Database;

import java.sql.SQLException;

public class MainMenu {
    private final ConsoleInput input;
    private final TemplateMenu templateMenu;
    private final WorkoutMenu workoutMenu;

    public MainMenu(ConsoleInput input, Database database) {
        this.input = input;
        this.templateMenu = new TemplateMenu(input, database);
        this.workoutMenu = new WorkoutMenu(input, database);
    }

    public void run() {
        while (true) {
            System.out.println();
            System.out.println("=== Gym CLI ===");
            System.out.println("1) Manage workout templates");
            System.out.println("2) Log a workout");
            System.out.println("0) Quit");
            int choice = input.readInt("> ", 0, 2);
            if (choice == 0) {
                return;
            }
            try {
                switch (choice) {
                    case 1 -> templateMenu.run();
                    case 2 -> workoutMenu.logWorkout();
                }
            } catch (SQLException e) {
                // One failed query shouldn't end the whole session, so report it and go back to the menu.
                System.out.println("Database error: " + e.getMessage());
            }
        }
    }
}