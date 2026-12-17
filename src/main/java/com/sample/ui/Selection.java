package com.sample.ui;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import com.sample.Engine;

public final class Selection {

    private final List<String> options;
    private final boolean multiple;
    private final List<String> exclusive;
    private final Set<String> selected = new HashSet<>();

    public Selection(Engine.QuestionView question) {
        this(question.options, question.multiple, question.exclusive);
    }

    /** {@code exclusive}: options that can only be chosen alone; picking one clears the others and vice versa. */
    public Selection(List<String> options, boolean multiple, List<String> exclusive) {
        this.options = List.copyOf(options);
        this.multiple = multiple;
        this.exclusive = List.copyOf(exclusive);
    }

    public static Selection restoring(Engine.QuestionView question, Engine.AnswerView undone) {
        Selection selection = new Selection(question);
        if (undone != null && undone.question.equals(question.id)) {
            undone.values.forEach(value -> selection.set(value, true));
        }
        return selection;
    }

    public boolean isSelected(String optionId) {
        return selected.contains(optionId);
    }

    public void set(String optionId, boolean on) {
        if (!options.contains(optionId)) {
            throw new IllegalArgumentException("not an option: " + optionId);
        }
        if (!on) {
            selected.remove(optionId);
            return;
        }
        if (!multiple || exclusive.contains(optionId)) {
            selected.clear();
        } else {
            selected.removeAll(exclusive);
        }
        selected.add(optionId);
    }

    public boolean canProceed() {
        return multiple ? !selected.isEmpty() : selected.size() == 1;
    }

    public List<String> values() {
        return options.stream().filter(selected::contains).collect(Collectors.toList());
    }
}
