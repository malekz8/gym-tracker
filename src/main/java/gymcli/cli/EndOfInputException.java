package gymcli.cli;

/** Thrown when stdin closes mid-prompt, so Main can exit cleanly instead of looping on a dead Scanner. */
public class EndOfInputException extends RuntimeException {
    public EndOfInputException() {
        super("Standard input was closed");
    }
}