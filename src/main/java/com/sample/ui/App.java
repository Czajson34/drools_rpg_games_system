package com.sample.ui;

import com.sample.Engine;
import com.sample.Messages;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.text.Font;
import javafx.stage.Stage;

public final class App extends Application {

    private static final String[] FONTS = { "FiraSans-Regular.ttf", "FiraSans-Medium.ttf", "FiraSans-Bold.ttf",
            "FiraSansCondensed-SemiBold.ttf" };

    private Engine engine;

    @Override
    public void start(Stage stage) {
        for (String font : FONTS) {
            Font.loadFont(App.class.getResourceAsStream("/ui/fonts/" + font), 0);
        }
        engine = new Engine();
        DialogView view = new DialogView(engine, Messages.POLISH);
        Scene scene = new Scene(view.root(), 960, 640);
        scene.getStylesheets().add(App.class.getResource("/ui/app.css").toExternalForm());
        stage.setTitle(Messages.load(Messages.POLISH).ui("title"));
        stage.setMinWidth(720);
        stage.setMinHeight(560);
        stage.setScene(scene);
        stage.show();
    }

    @Override
    public void stop() {
        engine.close();
    }
}
