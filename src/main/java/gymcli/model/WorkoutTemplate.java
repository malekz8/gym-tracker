package gymcli.model;

import java.util.List;

public record WorkoutTemplate(int id, String name, List<Exercise> exercises) {
}