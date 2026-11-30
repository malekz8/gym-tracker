package gymcli.cli;

import java.util.Scanner;

/**
 * All keyboard input goes through here so every menu behaves the same on bad input:
 * print a short hint and ask again, instead of crashing on a NumberFormatException.
 */
public class ConsoleInput {
    private final Scanner scanner;

    public ConsoleInput(Scanner scanner) {
        this.scanner = scanner;
    }

    public String readLine(String prompt) {
        System.out.print(prompt);
        if (!scanner.hasNextLine()) {
            // stdin is closed (Ctrl+D, or piped input ran out). Re-prompting would loop forever,
            // so unwind to Main, which exits cleanly.
            throw new EndOfInputException();
        }
        return scanner.nextLine().trim();
    }

    public String readNonEmpty(String prompt) {
        while (true) {
            String line = readLine(prompt);
            if (!line.isEmpty()) {
                return line;
            }
            System.out.println("This can't be empty.");
        }
    }

    public int readInt(String prompt, int min, int max) {
        while (true) {
            String line = readLine(prompt);
            try {
                int value = Integer.parseInt(line);
                if (value >= min && value <= max) {
                    return value;
                }
            } catch (NumberFormatException e) {
                // not a number: gets the same hint as an out-of-range number
            }
            System.out.printf("Enter a whole number from %d to %d.%n", min, max);
        }
    }

    /**
     * Reads a decimal number. If defaultValue isn't null it's shown in [brackets] and pressing
     * Enter accepts it, so the common answer is a single keystroke.
     */
    public double readDouble(String label, double min, double max, Double defaultValue) {
        String prompt = defaultValue == null
                ? label + ": "
                : label + " [" + Formatting.weight(defaultValue) + "]: ";
        while (true) {
            String line = readLine(prompt);
            if (line.isEmpty() && defaultValue != null) {
                return defaultValue;
            }
            try {
                double value = Double.parseDouble(line);
                if (value >= min && value <= max) {
                    return value;
                }
            } catch (NumberFormatException e) {
                // not a number: gets the same hint as an out-of-range number
            }
            System.out.printf("Enter a number from %s to %s.%n", Formatting.weight(min), Formatting.weight(max));
        }
    }

    public boolean confirm(String question) {
        String answer = readLine(question + " (y/n): ");
        return answer.equalsIgnoreCase("y") || answer.equalsIgnoreCase("yes");
    }
}