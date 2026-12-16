package com.sample;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;

import org.kie.api.KieBase;
import org.kie.api.KieServices;
import org.kie.api.definition.type.FactType;
import org.kie.api.runtime.ClassObjectFilter;
import org.kie.api.runtime.KieSession;
import org.kie.api.runtime.rule.FactHandle;

public final class Engine implements AutoCloseable {

    public enum State {
        QUESTION, RESULT, NO_SOLUTION
    }

    private static final String PACKAGE = "rules";
    private static final String SESSION = "ksession-rules";

    private final Deque<FactHandle> history = new ArrayDeque<>();

    private KieSession session;
    private FactType questionType;
    private FactType answerType;
    private FactType recommendationType;

    public Engine() {
        open();
    }

    public void restart() {
        session.dispose();
        open();
    }

    public State state() {
        if (!objectsOf(recommendationType).isEmpty()) {
            return State.RESULT;
        }
        if (!objectsOf(questionType).isEmpty()) {
            return State.QUESTION;
        }
        return State.NO_SOLUTION;
    }

    public QuestionView question() {
        Collection<?> questions = objectsOf(questionType);
        if (questions.isEmpty()) {
            return null;
        }
        if (questions.size() > 1) {
            throw new IllegalStateException("more than one active question: " + questions);
        }
        Object q = questions.iterator().next();
        return new QuestionView((String) questionType.get(q, "id"),
                (Boolean) questionType.get(q, "multiple"), strings(questionType.get(q, "options")),
                strings(questionType.get(q, "exclusive")));
    }

    public List<String> recommendations() {
        List<String> systems = new ArrayList<>();
        for (Object r : objectsOf(recommendationType)) {
            systems.add((String) recommendationType.get(r, "system"));
        }
        Collections.sort(systems);
        return systems;
    }

    public void answer(List<String> values) {
        if (state() != State.QUESTION) {
            throw new IllegalStateException("no active question, state " + state());
        }
        QuestionView question = question();
        validate(question, values);
        Object answer = newInstance(answerType);
        answerType.set(answer, "question", question.id);
        answerType.set(answer, "values", new ArrayList<>(values));
        history.push(session.insert(answer));
        session.fireAllRules();
    }

    public boolean canGoBack() {
        return history.stream().anyMatch(this::isLive);
    }

    public void back() {
        while (!history.isEmpty()) {
            FactHandle handle = history.pop();
            if (isLive(handle)) {
                session.delete(handle);
                session.fireAllRules();
                return;
            }
        }
        throw new IllegalStateException("nothing to go back to");
    }

    @Override
    public void close() {
        session.dispose();
    }

    static void validate(QuestionView question, List<String> values) {
        if (values == null || values.isEmpty()) {
            throw new IllegalArgumentException(question.id + ": choose at least one option");
        }
        if (!question.multiple && values.size() != 1) {
            throw new IllegalArgumentException(question.id + ": choose exactly one option, got " + values);
        }
        int previous = -1;
        for (String value : values) {
            int index = question.options.indexOf(value);
            if (index < 0) {
                throw new IllegalArgumentException(question.id + ": not an option: " + value);
            }
            if (index <= previous) {
                throw new IllegalArgumentException(
                        question.id + ": options must be distinct and in question order: " + values);
            }
            previous = index;
        }
        for (String value : values) {
            if (values.size() > 1 && question.exclusive.contains(value)) {
                throw new IllegalArgumentException(question.id + ": " + value + " must be chosen alone: " + values);
            }
        }
    }

    public List<AnswerView> answered() {
        List<AnswerView> answers = new ArrayList<>();
        Iterator<FactHandle> oldestFirst = history.descendingIterator();
        while (oldestFirst.hasNext()) {
            Object a = session.getObject(oldestFirst.next());
            if (a != null) {
                answers.add(new AnswerView((String) answerType.get(a, "question"), strings(answerType.get(a, "values"))));
            }
        }
        return answers;
    }

    private void open() {
        session = KieServices.Factory.get().getKieClasspathContainer().newKieSession(SESSION);
        KieBase kBase = session.getKieBase();
        questionType = kBase.getFactType(PACKAGE, "Question");
        answerType = kBase.getFactType(PACKAGE, "Answer");
        recommendationType = kBase.getFactType(PACKAGE, "Recommendation");
        history.clear();
        session.fireAllRules();
    }

    private boolean isLive(FactHandle handle) {
        return session.getObject(handle) != null;
    }

    private Collection<?> objectsOf(FactType type) {
        return session.getObjects(new ClassObjectFilter(type.getFactClass()));
    }

    /** A list field of a fact as strings; null (an unset field) is an empty list. */
    private static List<String> strings(Object list) {
        List<String> strings = new ArrayList<>();
        if (list != null) {
            for (Object value : (List<?>) list) {
                strings.add(String.valueOf(value));
            }
        }
        return strings;
    }

    private static Object newInstance(FactType type) {
        try {
            return type.newInstance();
        } catch (InstantiationException | IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    public static final class QuestionView {
        public final String id;
        public final boolean multiple;
        public final List<String> options;
        /** Options that can only be chosen alone. */
        public final List<String> exclusive;

        QuestionView(String id, boolean multiple, List<String> options, List<String> exclusive) {
            this.id = id;
            this.multiple = multiple;
            this.options = Collections.unmodifiableList(options);
            this.exclusive = Collections.unmodifiableList(exclusive);
        }

        @Override
        public String toString() {
            return id + (multiple ? "(multi)" : "") + options;
        }
    }

    public static final class AnswerView {
        public final String question;
        public final List<String> values;

        AnswerView(String question, List<String> values) {
            this.question = question;
            this.values = Collections.unmodifiableList(values);
        }

        @Override
        public String toString() {
            return question + values;
        }
    }
}
