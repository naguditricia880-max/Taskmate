package com.taskmate.util;

import java.io.PrintStream;
import java.util.Scanner;

public final class ConsoleInput {
    private final Scanner scanner;
    private final PrintStream output;

    public ConsoleInput(Scanner scanner, PrintStream output) {
        this.scanner = scanner;
        this.output = output;
    }

    public String readLine(String prompt) {
        output.print(prompt);
        output.flush();
        return scanner.hasNextLine() ? scanner.nextLine() : null;
    }

    public String readRequired(String prompt, String label) {
        while (true) {
            String value = readLine(prompt);
            if (value == null) {
                throw new IllegalStateException("Input ended.");
            }
            try {
                return InputValidator.requireText(value, label);
            } catch (IllegalArgumentException exception) {
                output.println(exception.getMessage());
            }
        }
    }

    public int readInteger(String prompt, int minimum, int maximum) {
        while (true) {
            String value = readLine(prompt);
            if (value == null) {
                throw new IllegalStateException("Input ended.");
            }
            try {
                int number = Integer.parseInt(value.trim());
                if (number < minimum || number > maximum) {
                    output.println("Enter a number from " + minimum + " to " + maximum + ".");
                    continue;
                }
                return number;
            } catch (NumberFormatException exception) {
                output.println("Please enter a valid whole number.");
            }
        }
    }
}
