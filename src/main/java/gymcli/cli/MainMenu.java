package gymcli.cli;

public class MainMenu {
    private final ConsoleInput input;

    public MainMenu(ConsoleInput input) {
        this.input = input;
    }

    public void run() {
        while (true) {
            System.out.println();
            System.out.println("=== Gym CLI ===");
            System.out.println("0) Quit");
            if (input.readInt("> ", 0, 0) == 0) {
                return;
            }
        }
    }
}