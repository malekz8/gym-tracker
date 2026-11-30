package gymcli.cli;

import gymcli.db.Database;
import gymcli.model.ScheduledWorkout;
import gymcli.model.WorkoutTemplate;
import gymcli.repository.ScheduleRepository;
import gymcli.repository.TemplateRepository;

import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class ScheduleMenu {
    private final ConsoleInput input;
    private final TemplateChooser chooser;
    private final ScheduleRepository schedule;

    public ScheduleMenu(ConsoleInput input, Database database) {
        this.input = input;
        this.chooser = new TemplateChooser(input, new TemplateRepository(database));
        this.schedule = new ScheduleRepository(database);
    }

    public void run() throws SQLException {
        while (true) {
            System.out.println();
            System.out.println("--- Weekly schedule ---");
            printWeek();
            System.out.println();
            System.out.println("1) Assign a workout to a day");
            System.out.println("2) Make a day a rest day");
            System.out.println("0) Back");
            switch (input.readInt("> ", 0, 2)) {
                case 1 -> assignDay();
                case 2 -> clearDay();
                default -> {
                    return;
                }
            }
        }
    }

    private void printWeek() throws SQLException {
        Map<DayOfWeek, ScheduledWorkout> week = schedule.findWeek();
        DayOfWeek today = LocalDate.now().getDayOfWeek();
        for (DayOfWeek day : DayOfWeek.values()) {
            String workout = week.containsKey(day) ? week.get(day).templateName() : "rest day";
            String marker = day == today ? "   <- today" : "";
            System.out.printf("  %-9s  %s%s%n", Formatting.dayName(day), workout, marker);
        }
    }

    private void assignDay() throws SQLException {
        Optional<DayOfWeek> day = chooseDay();
        if (day.isEmpty()) {
            return;
        }
        Optional<WorkoutTemplate> template = chooser.choose("Which workout on " + Formatting.dayName(day.get()) + "?");
        if (template.isPresent()) {
            schedule.assign(day.get(), template.get().id());
        }
    }

    private void clearDay() throws SQLException {
        Optional<DayOfWeek> day = chooseDay();
        if (day.isPresent()) {
            schedule.clear(day.get());
        }
    }

    private Optional<DayOfWeek> chooseDay() {
        System.out.println("Which day?");
        return input.choose(List.of(DayOfWeek.values()), Formatting::dayName);
    }
}