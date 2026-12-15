package com.ss.editor.ui.navigation;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletionStage;
import java.util.function.Function;
import java.util.function.Predicate;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.*;
import javafx.stage.*;
import javafx.util.Duration;

/** A keyboard-first picker shared by commands, project assets and the scene hierarchy. */
public final class SearchPalette {
    public record Result(String name, String detail, Runnable run) {
        public static Predicate<Result> matching(String query) {
            if (query.isBlank()) return result -> true;
            String[] terms = query.strip().toLowerCase(Locale.ROOT).split("\\s+");
            return result -> {
                String text = (result.name + " " + result.detail).toLowerCase(Locale.ROOT);
                for (String term : terms) if (!text.contains(term)) return false;
                return true;
            };
        }
    }

    private final Stage stage = new Stage(StageStyle.UNDECORATED);
    private final TextField input = new TextField();
    private final ListView<Result> list = new ListView<>();
    private final Label message = new Label();
    private final PauseTransition delay = new PauseTransition(Duration.millis(55));
    private final Function<String, CompletionStage<List<Result>>> search;
    private int generation;

    public SearchPalette(Window owner, String title, String prompt, Function<String, CompletionStage<List<Result>>> search) {
        this.search = search;
        stage.initOwner(owner);
        stage.initModality(Modality.WINDOW_MODAL);
        stage.setTitle(title);
        input.setId("palette-query");
        input.setPromptText(prompt);
        input.setAccessibleText(title);
        list.setId("palette-results");
        list.setPlaceholder(message);
        list.setFixedCellSize(34);
        list.setCellFactory(ignored -> new ResultCell());
        list.setOnMouseClicked(event -> {
            if (event.getButton() == MouseButton.PRIMARY && event.getClickCount() == 2) runSelection();
        });
        delay.setOnFinished(event -> request());
        input.textProperty().addListener((property, before, after) -> {
            generation++;
            list.getItems().clear();
            message.setText("Searching…");
            delay.playFromStart();
        });

        var heading = new Label(title);
        heading.getStyleClass().add("heading");
        var help = new Label("↑ ↓  Navigate       Enter  Choose       Esc  Close");
        help.getStyleClass().add("hint");
        var root = new VBox(8, heading, input, list, help);
        root.getStyleClass().add("palette");
        VBox.setVgrow(list, Priority.ALWAYS);
        var scene = new Scene(root, Math.min(620, owner.getWidth() - 48), Math.min(446, owner.getHeight() - 64));
        scene.getStylesheets().add(SearchPalette.class.getResource("/ui/css/palette.css").toExternalForm());
        scene.addEventFilter(javafx.scene.input.KeyEvent.KEY_PRESSED, event -> {
            switch (event.getCode()) {
                case ESCAPE -> stage.close();
                case DOWN -> move(1);
                case UP -> move(-1);
                case ENTER -> runSelection();
                default -> { return; }
            }
            event.consume();
        });
        stage.setScene(scene);
        stage.setOnHidden(event -> {
            generation++;
            delay.stop();
        });
    }

    public void show() {
        var owner = stage.getOwner();
        stage.setX(owner.getX() + (owner.getWidth() - stage.getScene().getWidth()) / 2);
        stage.setY(owner.getY() + Math.max(16, (owner.getHeight() - stage.getScene().getHeight()) / 3));
        stage.show();
        input.requestFocus();
        request();
    }

    private void request() {
        int version = ++generation;
        message.setText("Searching…");
        search.apply(input.getText()).whenCompleteAsync((results, error) -> {
            if (version != generation || !stage.isShowing()) return;
            if (error != null) {
                message.setText("Search unavailable. Reopen the picker to try again.");
                System.getLogger(getClass().getName()).log(System.Logger.Level.WARNING, "Search failed", error);
                return;
            }
            message.setText("No matches");
            list.getItems().setAll(results);
            list.getSelectionModel().selectFirst();
            list.scrollTo(0);
        }, Platform::runLater);
    }

    private void move(int delta) {
        if (list.getItems().isEmpty()) return;
        var selection = list.getSelectionModel();
        selection.select(Math.clamp(selection.getSelectedIndex() + delta, 0, list.getItems().size() - 1));
        list.scrollTo(selection.getSelectedIndex());
    }

    private void runSelection() {
        var result = list.getSelectionModel().getSelectedItem();
        if (result == null) return;
        stage.close();
        Platform.runLater(result.run());
    }

    private static final class ResultCell extends ListCell<Result> {
        private final Label name = new Label();
        private final Label detail = new Label();
        private final HBox row = new HBox(16, name, detail);

        ResultCell() {
            name.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(name, Priority.ALWAYS);
            detail.getStyleClass().add("hint");
            row.setAlignment(Pos.CENTER_LEFT);
        }

        @Override protected void updateItem(Result result, boolean empty) {
            super.updateItem(result, empty);
            setGraphic(empty ? null : row);
            if (empty) return;
            name.setText(result.name());
            detail.setText(result.detail());
            setAccessibleText(result.name() + " " + result.detail());
        }
    }
}
