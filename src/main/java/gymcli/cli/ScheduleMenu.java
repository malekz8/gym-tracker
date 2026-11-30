package gymcli.cli;

import gymcli.calendar.IcsExporter;
import gymcli.db.Database;
import gymcli.model.ScheduledWorkout;
import gymcli.model.WorkoutTemplate;
import gymcli.repository.ScheduleRepository;
import gymcli.repository.TemplateRepository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class ScheduleMenu {
    private static final String DEFAULT_EXPORT_FILE = "gym-schedule.ics";

    private final ConsoleInput input;
    private final TemplateRepository templates;
    private final TemplateChooser chooser;
    private final ScheduleRepository schedule;

    public ScheduleMenu(ConsoleInput input, Database database) {
        this.input = input;
        this.templates = new TemplateRepository(database);
        this.chooser = new TemplateChooser(input, templates);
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
            System.out.println("3) Export schedule to calendar (.ics)");
            System.out.println("0) Back");
            switch (input.readInt("> ", 0, 3)) {
                case 1 -> assignDay();
                case 2 -> clearDay();
                case 3 -> exportCalendar();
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

    private void exportCalendar() throws SQLException {
        Map<DayOfWeek, ScheduledWorkout> week = schedule.findWeek();
        if (week.isEmpty()) {
            System.out.println("Nothing is scheduled yet, so there's nothing to export.");
            return;
        }
        Map<DayOfWeek, WorkoutTemplate> templatesByDay = new EnumMap<>(DayOfWeek.class);
        for (ScheduledWorkout workout : week.values()) {
            templates.findById(workout.templateId()).ifPresent(template -> templatesByDay.put(workout.day(), template));
        }

        String fileName = input.readLine("File name [" + DEFAULT_EXPORT_FILE + "]: ");
        try {
            Path path = Path.of(fileName.isEmpty() ? DEFAULT_EXPORT_FILE : fileName);
            Files.writeString(path, new IcsExporter().export(templatesByDay, LocalDate.now(), Instant.now()));
            System.out.println("Wrote " + path.toAbsolutePath());
            System.out.println("Import it into Google Calendar, Apple Calendar or Outlook.");
        } catch (IOException | InvalidPathException e) {
            System.out.println("Couldn't write the file: " + e.getMessage());
        }
    }

    private Optional<DayOfWeek> chooseDay() {
        System.out.println("Which day?");
        return input.choose(List.of(DayOfWeek.values()), Formatting::dayName);
    }
}