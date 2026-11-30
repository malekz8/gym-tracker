package gymcli;

import gymcli.cli.ConsoleInput;
import gymcli.cli.EndOfInputException;
import gymcli.cli.MainMenu;

import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        ConsoleInput input = new ConsoleInput(new Scanner(System.in));
        try {
            new MainMenu(input).run();
            System.out.println("Bye!");
        } catch (EndOfInputException e) {
            System.out.println();
            System.out.println("Input closed, exiting.");
        }
    }
}