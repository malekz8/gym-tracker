package gymcli;

import gymcli.cli.ConsoleInput;
import gymcli.cli.EndOfInputException;
import gymcli.cli.MainMenu;
import gymcli.db.Database;

import java.sql.SQLException;
import java.util.Scanner;

public class Main {
    private static final String DEFAULT_DATABASE_FILE = "gym.db";

    public static void main(String[] args) {
        // Accepting a path lets you test against a throwaway database without touching your real history.
        String databaseFile = args.length > 0 ? args[0] : DEFAULT_DATABASE_FILE;
        ConsoleInput input = new ConsoleInput(new Scanner(System.in));

        try (Database database = Database.open(databaseFile)) {
            new MainMenu(input, database).run();
            System.out.println("Bye!");
        } catch (EndOfInputException e) {
            System.out.println();
            System.out.println("Input closed, exiting.");
        } catch (SQLException e) {
            System.err.println("Database error with '" + databaseFile + "': " + e.getMessage());
            System.exit(1);
        }
    }
}