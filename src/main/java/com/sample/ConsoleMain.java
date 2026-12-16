package com.sample;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.util.TreeSet;

public final class ConsoleMain {

    /** Argument {@code en} switches to English; Polish by default, like the GUI. */
    public static void main(String[] args) {
        Messages messages = Messages.load(args.length > 0 && args[0].equalsIgnoreCase("en")
                ? Messages.ENGLISH : Messages.POLISH);
        try (Scanner in = new Scanner(System.in, StandardCharsets.UTF_8); Engine engine = new Engine()) {
            System.out.println(messages.ui("title"));
            while (true) {
                Engine.State state = engine.state();
                if (state == Engine.State.RESULT) {
                    System.out.println("\n" + messages.ui("result.header"));
                    for (String system : engine.recommendations()) {
                        System.out.println("  * " + messages.system(system));
                        System.out.println("    " + messages.systemDescription(system));
                    }
                    return;
                }
                if (state == Engine.State.NO_SOLUTION) {
                    System.out.println("\n" + messages.ui("console.no_solution"));
                    return;
                }

                Engine.QuestionView question = engine.question();
                System.out.println("\n" + messages.question(question.id));
                System.out.println("(" + messages.ui(question.multiple ? "console.hint.multiple" : "hint.single")
                        + (engine.canGoBack() ? ", " + messages.ui("console.hint.back") : "") + ")");
                for (int i = 0; i < question.options.size(); i++) {
                    String option = question.options.get(i);
                    System.out.println("  " + (i + 1) + ") " + messages.option(question.id, option)
                            + (question.exclusive.contains(option) ? " " + messages.ui("console.alone") : ""));
                }
                System.out.print("> ");
                if (!in.hasNextLine()) {
                    return;
                }
                String line = in.nextLine();
                if (engine.canGoBack() && line.trim().equalsIgnoreCase("b")) {
                    engine.back();
                    continue;
                }
                try {
                    engine.answer(parseSelection(line, question.options, question.multiple));
                } catch (IllegalArgumentException e) {
                    System.out.println(messages.ui("console.invalid"));
                }
            }
        }
    }

    static List<String> parseSelection(String line, List<String> options, boolean multiple) {
        String[] parts = line.split(",", -1);
        if (!multiple && parts.length > 1) {
            throw new IllegalArgumentException("choose exactly one number");
        }
        TreeSet<Integer> indexes = new TreeSet<>();
        for (String part : parts) {
            String number = part.trim();
            if (number.isEmpty()) {
                throw new IllegalArgumentException("empty choice");
            }
            int index;
            try {
                index = Integer.parseInt(number);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("not a number: " + number);
            }
            if (index < 1 || index > options.size()) {
                throw new IllegalArgumentException("choose 1-" + options.size() + ", not " + index);
            }
            indexes.add(index - 1);
        }
        List<String> selected = new ArrayList<>();
        for (int index : indexes) {
            selected.add(options.get(index));
        }
        return selected;
    }
}
