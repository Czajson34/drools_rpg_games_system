package com.sample.ui;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import com.sample.Engine;
import com.sample.Messages;

import javafx.beans.property.BooleanProperty;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

public final class DialogView {

    private static final double PANEL_WIDTH = 210;

    private final Engine engine;
    private final BorderPane root = new BorderPane();
    private Locale locale;
    private Messages messages;
    private Selection selection;

    public DialogView(Engine engine, Locale locale) {
        this.engine = engine;
        this.locale = locale;
        this.messages = Messages.load(locale);
        root.getStyleClass().add("dialog");
        newSelection();
        render();
    }

    public Parent root() {
        return root;
    }

    public void setLocale(Locale locale) {
        this.locale = locale;
        this.messages = Messages.load(locale);
        render();
    }

    void render() {
        root.setLeft(trailPanel());
        switch (engine.state()) {
        case QUESTION:
            root.setCenter(questionScreen());
            break;
        case RESULT:
            root.setCenter(resultScreen());
            break;
        default:
            root.setCenter(noSolutionScreen());
        }
    }

    private void act(Runnable action) {
        action.run();
        newSelection();
        render();
    }

    private void goBack() {
        List<Engine.AnswerView> answered = engine.answered();
        Engine.AnswerView undone = answered.isEmpty() ? null : answered.get(answered.size() - 1);
        engine.back();
        selection = engine.state() == Engine.State.QUESTION ? Selection.restoring(engine.question(), undone) : null;
        render();
    }

    private void newSelection() {
        selection = engine.state() == Engine.State.QUESTION ? new Selection(engine.question()) : null;
    }

    private Node trailPanel() {
        Label title = label(messages.ui("title"), "trail-title");
        title.setMinHeight(Region.USE_PREF_SIZE);

        VBox entries = new VBox();
        entries.getStyleClass().add("trail");
        if (engine.answered().isEmpty()) {
            entries.getChildren().add(label(messages.ui("trail.empty"), "trail-question"));
        }
        for (Engine.AnswerView a : engine.answered()) {
            String values = a.values.stream().map(v -> messages.option(a.question, v))
                    .collect(Collectors.joining(", "));
            VBox entry = new VBox(label(messages.question(a.question), "trail-question"),
                    label(values, "trail-answer"));
            entry.getStyleClass().add("trail-entry");
            entries.getChildren().add(entry);
        }
        ScrollPane scroll = scroll(entries);
        scroll.setVvalue(scroll.getVmax());
        VBox.setVgrow(scroll, Priority.ALWAYS);

        ToggleGroup languages = new ToggleGroup();
        HBox switcher = new HBox(language(Messages.POLISH, "lang.pl", languages),
                language(Messages.ENGLISH, "lang.en", languages));
        switcher.getStyleClass().add("language-switch");

        VBox panel = new VBox(title, scroll, switcher);
        panel.getStyleClass().add("trail-panel");
        panel.setMinWidth(PANEL_WIDTH);
        panel.setPrefWidth(PANEL_WIDTH);
        panel.setMaxWidth(PANEL_WIDTH);
        return panel;
    }

    private ToggleButton language(Locale target, String key, ToggleGroup group) {
        ToggleButton button = new ToggleButton(messages.ui(key));
        button.setToggleGroup(group);
        button.setSelected(target.equals(locale));
        button.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(button, Priority.ALWAYS);
        button.setOnAction(e -> {
            button.setSelected(true);
            if (!target.equals(locale)) {
                setLocale(target);
            }
        });
        return button;
    }

    private Node questionScreen() {
        Engine.QuestionView question = engine.question();
        Button next = button(messages.ui("next"), "primary");
        next.setDefaultButton(true);
        next.setDisable(!selection.canProceed());
        next.setOnAction(e -> act(() -> engine.answer(selection.values())));

        VBox options = new VBox();
        options.getStyleClass().add("options");
        ToggleGroup group = new ToggleGroup();
        Map<String, BooleanProperty> controls = new LinkedHashMap<>();
        for (String option : question.options) {
            ButtonBase control;
            BooleanProperty selected;
            if (question.multiple) {
                CheckBox box = new CheckBox(messages.option(question.id, option));
                control = box;
                selected = box.selectedProperty();
            } else {
                RadioButton radio = new RadioButton(messages.option(question.id, option));
                radio.setToggleGroup(group);
                control = radio;
                selected = radio.selectedProperty();
            }
            selected.set(selection.isSelected(option));
            controls.put(option, selected);
            selected.addListener((o, was, now) -> {
                selection.set(option, now);
                if (question.multiple) {
                    // an exclusive option may have cleared other boxes in the selection
                    controls.forEach((id, property) -> property.set(selection.isSelected(id)));
                }
                next.setDisable(!selection.canProceed());
            });
            options.getChildren().add(styledOption(control));
        }

        Button back = button(messages.ui("back"), null);
        back.setDisable(!engine.canGoBack());
        back.setOnAction(e -> goBack());
        Button restart = button(messages.ui("restart"), null);
        restart.setOnAction(e -> act(engine::restart));

        ScrollPane scroll = scroll(options);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        return screen(label(messages.question(question.id), "question-text"),
                label(messages.ui(question.multiple ? "hint.multiple" : "hint.single"), "hint"),
                scroll, buttons(back, restart, next));
    }

    private Node resultScreen() {
        VBox systems = new VBox();
        systems.getStyleClass().add("results");
        for (String system : engine.recommendations()) {
            ImageView cover = new ImageView(new Image(Covers.urlFor(system).toExternalForm()));
            cover.setFitWidth(180);
            cover.setFitHeight(250);
            cover.setPreserveRatio(true);
            cover.getStyleClass().add("cover");
            VBox text = new VBox(label(messages.system(system), "system-name"),
                    label(messages.systemDescription(system), "system-description"));
            text.getStyleClass().add("system-text");
            HBox.setHgrow(text, Priority.ALWAYS);
            HBox row = new HBox(cover, text);
            row.getStyleClass().add("system");
            systems.getChildren().add(row);
        }
        ScrollPane scroll = scroll(systems);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        return screen(label(messages.ui("result.header"), "hint"), scroll, endButtons());
    }

    private Node noSolutionScreen() {
        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        return screen(label(messages.ui("no_solution"), "question-text"), spacer, endButtons());
    }

    private Node endButtons() {
        Button back = button(messages.ui("back"), null);
        back.setDisable(!engine.canGoBack());
        back.setOnAction(e -> goBack());
        Button restart = button(messages.ui("restart"), "primary");
        restart.setOnAction(e -> act(engine::restart));
        return buttons(back, restart);
    }

    private static Node styledOption(ButtonBase control) {
        control.setWrapText(true);
        control.setMaxWidth(Double.MAX_VALUE);
        control.getStyleClass().add("option");
        return control;
    }

    private static VBox screen(Node... children) {
        VBox screen = new VBox(children);
        screen.getStyleClass().add("screen");
        return screen;
    }

    private static HBox buttons(Button... buttons) {
        HBox bar = new HBox();
        bar.getStyleClass().add("buttons");
        bar.setAlignment(Pos.CENTER_LEFT);
        for (int i = 0; i < buttons.length; i++) {
            if (i == buttons.length - 1 && buttons.length > 2) {
                Region spacer = new Region();
                HBox.setHgrow(spacer, Priority.ALWAYS);
                bar.getChildren().add(spacer);
            }
            bar.getChildren().add(buttons[i]);
        }
        return bar;
    }

    private static Button button(String text, String styleClass) {
        Button button = new Button(text);
        if (styleClass != null) {
            button.getStyleClass().add(styleClass);
        }
        return button;
    }

    private static Label label(String text, String styleClass) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.getStyleClass().add(styleClass);
        return label;
    }

    private static ScrollPane scroll(Node content) {
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        return scroll;
    }
}
