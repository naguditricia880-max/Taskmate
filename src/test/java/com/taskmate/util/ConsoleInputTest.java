package com.taskmate.util;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.Scanner;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ConsoleInputTest {
    @Test
    void retriesLettersAndOutOfRangeValuesInsteadOfCrashing() {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ConsoleInput input = new ConsoleInput(new Scanner("letters\n0\n4\n"), new PrintStream(output));

        assertEquals(4, input.readInteger("Choice: ", 1, 5));
        assertEquals(2, output.toString().lines()
                .filter(line -> line.contains("Please enter") || line.contains("Enter a number")).count());
    }

    @Test
    void validatesTextAndPositiveIntegers() {
        assertEquals("Task", InputValidator.requireText(" Task ", "Title"));
        assertEquals(5, InputValidator.parsePositiveInteger("5", "Group size"));
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> InputValidator.parsePositiveInteger("0", "Group size"));
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> InputValidator.parseDate("not-a-date"));
    }
}
