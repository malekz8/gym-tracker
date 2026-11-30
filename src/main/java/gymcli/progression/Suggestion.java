package gymcli.progression;

public record Suggestion(double weight, Action action) {
    public enum Action { INCREASE, REPEAT, DECREASE }
}