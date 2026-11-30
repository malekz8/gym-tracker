package gymcli.cli;

import gymcli.db.Database;
import gymcli.model.ScheduledWorkout;
import gymcli.repository.ScheduleRepository;

import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDate;

public class MainMenu {
    private final ConsoleInput input;
    private final ScheduleRepository schedule;
    private final TemplateMenu templateMenu;
    private final WorkoutMenu workoutMenu;
    private final ScheduleMenu scheduleMenu;

    public MainMenu(ConsoleInput input, Database database) {
        this.input = input;
        this.schedule = new ScheduleRepository(database);
        this.templateMenu = new TemplateMenu(input, database);
        this.workoutMenu = new WorkoutMenu(input, database);
        this.scheduleMenu = new ScheduleMenu(input, database);
    }

    public void run() {
        while (true) {
            System.out.println();
            System.out.println("=== Gym CLI ===");
            printTodaysWorkout();
            System.out.println("1) Manage workout templates");
            System.out.println("2) Log a workout");
            System.out.println("3) Weekly schedule");
            System.out.println("0) Quit");
            int choice = input.readInt("> ", 0, 3);
            if (choice == 0) {
                return;
            }
            try {
                switch (choice) {
                    case 1 -> templateMenu.run();
                    case 2 -> workoutMenu.logWorkout();
                    case 3 -> scheduleMenu.run();
                }
            } catch (SQLException e) {
                // One failed query shouldn't end the whole session, so report it and go back to the menu.
                System.out.println("Database error: " + e.getMessage());
            }
        }
    }

    private void printTodaysWorkout() {
        DayOfWeek today = LocalDate.now().getDayOfWeek();
        try {
            String workout = schedule.findForDay(today).map(ScheduledWorkout::templateName).orElse("rest day");
            System.out.println("Today (" + Formatting.dayName(today) + "): " + workout);
        } catch (SQLException e) {
            System.out.println("(Couldn't load today's schedule: " + e.getMessage() + ")");
        }
    }
}