package com.nilsson.metadataviewer.ui.views;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.nilsson.metadataviewer.service.MetadataService;
import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.animation.SequentialTransition;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;
import org.kordamp.ikonli.fontawesome.FontAwesome;
import org.kordamp.ikonli.javafx.FontIcon;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.util.Duration;

import java.io.File;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.DoubleSupplier;

public class ExtractorView extends ScrollPane {
    private static final Logger log = LoggerFactory.getLogger(ExtractorView.class);
    private static final String DROP_ZONE = "drop-zone";
    private static final String DROP_ZONE_ACTIVE = "drop-zone-active";
    private static final String BUTTON = "button";
    // Metadata keys the parsers write; the optional cards use the same text as their title.
    private static final String KEY_CONTROLNET = "ControlNet";
    private static final String KEY_DENOISE = "Denoise";
    private static final String KEY_HIRES_FIX = "Hires. fix";
    private static final String KEY_MODEL_HASH = "Model Hash";


    private final MetadataService service = new MetadataService();

    private final TextArea promptText = new TextArea();
    private final TextArea negativePromptText = new TextArea();

    private final TextField modelVal = createSelectableField("-");
    private final TextField softwareVal = createSelectableField("-");
    private final TextField samplerVal = createSelectableField("-");
    private final TextField schedulerVal = createSelectableField("-");
    private final TextField stepsVal = createSelectableField("-");
    private final TextField cfgVal = createSelectableField("-");
    private final TextField seedVal = createSelectableField("-");
    private final TextField sizeVal = createSelectableField("-");
    private final TextField fileSizeVal = createSelectableField("-");
    private final TextField denoiseVal = createSelectableField("-");
    private final TextField hiresFixVal = createSelectableField("-");
    private final TextField modelHashVal = createSelectableField("-");
    private final TextField controlNetVal = createSelectableField("-");
    private final TextArea lorasVal = new TextArea("-");

    private final ImageView previewImageView = new ImageView();
    private final StackPane imageArea = new StackPane();
    private final VBox dropHint = new VBox(10);
    private final Label fullScreenHint = new Label("Click to Fullscreen");
    private final Label toast = new Label();
    private final Label fileNameLabel = new Label();
    private Button rawButton;
    private Button clearButton;
    private Task<Map<String, String>> currentTask;
    private VBox denoiseCard;
    private VBox hiresCard;
    private VBox modelHashCard;
    private VBox controlNetCard;
    private FlowPane optionalRow;
    private double promptMaxHeight = PROMPT_MAX_HEIGHT;

    private Map<String, String> lastData;
    private File lastFile;

    private static final double RESPONSIVE_BREAKPOINT = 720;
    private static final double CARD_MIN_WIDTH = 120;
    private static final double PROMPT_MAX_HEIGHT = 320;
    private static final double PROMPT_MIN_HEIGHT = 100;
    private static final double NEGATIVE_MIN_HEIGHT = 60;

    public ExtractorView() {
        this.setFitToWidth(true);
        this.getStyleClass().add("content-view");
        this.setHbarPolicy(ScrollBarPolicy.AS_NEEDED);

        VBox container = new VBox(15);
        container.setPadding(new Insets(20, 30, 30, 30));
        container.setAlignment(Pos.TOP_CENTER);

        HBox mainSplit = new HBox(20);
        mainSplit.setAlignment(Pos.TOP_CENTER);

        // --- Left: image column (drop zone doubles as preview) ---
        VBox imageColumn = new VBox(10);
        imageColumn.setAlignment(Pos.TOP_CENTER);
        imageColumn.setPrefWidth(320);
        imageColumn.setMinWidth(240);

        setupImageArea();

        fileNameLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: -app-text-muted;");
        fileNameLabel.setMaxWidth(Double.MAX_VALUE);
        fileNameLabel.setTextOverrun(OverrunStyle.CENTER_ELLIPSIS);
        fileNameLabel.setAlignment(Pos.CENTER);
        fileNameLabel.setVisible(false);
        fileNameLabel.setManaged(false);

        fullScreenHint.setStyle("-fx-font-size: 10px; -fx-text-fill: -app-text-muted;");
        fullScreenHint.setVisible(false);
        fullScreenHint.setManaged(false);

        rawButton = createRawButton();
        rawButton.setDisable(true);
        clearButton = createClearButton();
        HBox actionRow = new HBox(8, createBrowseButton(), rawButton, clearButton);
        HBox.setHgrow(actionRow.getChildren().get(0), Priority.ALWAYS);
        HBox.setHgrow(rawButton, Priority.ALWAYS);

        imageColumn.getChildren().addAll(actionRow, imageArea, fileNameLabel, fullScreenHint);

        // --- Right: metadata panel ---
        VBox metadataPanel = new VBox(15);
        HBox.setHgrow(metadataPanel, Priority.ALWAYS);

        VBox promptsWrapper = new VBox(15);
        promptsWrapper.getChildren().addAll(
                createPromptSection("Positive Prompt", promptText, (int) PROMPT_MIN_HEIGHT),
                createPromptSection("Negative Prompt", negativePromptText, (int) NEGATIVE_MIN_HEIGHT)
        );

        VBox statsWrapper = new VBox(12);

        VBox modelCard = createStatCard("Model", modelVal, FontAwesome.CUBE);
        VBox softwareCard = createStatCard("Software", softwareVal, FontAwesome.TERMINAL);
        FlowPane row1 = new FlowPane(12, 12, modelCard, softwareCard);
        fitCardToText(modelCard, modelVal, row1, CARD_MIN_WIDTH);
        fitCardToText(softwareCard, softwareVal, row1, CARD_MIN_WIDTH);

        VBox stepsCard = createStatCard("Steps", stepsVal, FontAwesome.TASKS);
        VBox cfgCard = createStatCard("CFG", cfgVal, FontAwesome.ADJUST);
        VBox seedCard = createStatCard("Seed", seedVal, FontAwesome.KEY);
        VBox samplerCard = createStatCard("Sampler", samplerVal, FontAwesome.SLIDERS);
        VBox schedulerCard = createStatCard("Scheduler", schedulerVal, FontAwesome.CLOCK_O);
        FlowPane row2 = new FlowPane(12, 12, stepsCard, cfgCard, seedCard, samplerCard, schedulerCard);
        fitCardToText(stepsCard, stepsVal, row2, 80);
        fitCardToText(cfgCard, cfgVal, row2, 80);
        fitCardToText(seedCard, seedVal, row2, CARD_MIN_WIDTH);
        fitCardToText(samplerCard, samplerVal, row2, CARD_MIN_WIDTH);
        fitCardToText(schedulerCard, schedulerVal, row2, CARD_MIN_WIDTH);

        VBox sizeCard = createStatCard("Size", sizeVal, FontAwesome.IMAGE);
        VBox fileSizeCard = createStatCard("File size", fileSizeVal, FontAwesome.FILE_IMAGE_O);
        FlowPane row3 = new FlowPane(12, 12, sizeCard, fileSizeCard);
        fitCardToText(sizeCard, sizeVal, row3, CARD_MIN_WIDTH);
        fitCardToText(fileSizeCard, fileSizeVal, row3, CARD_MIN_WIDTH);

        modelHashCard = createStatCard("Model hash", modelHashVal, FontAwesome.HASHTAG);
        controlNetCard = createStatCard(KEY_CONTROLNET, controlNetVal, FontAwesome.SITEMAP);
        denoiseCard = createStatCard(KEY_DENOISE, denoiseVal, FontAwesome.TINT);
        hiresCard = createStatCard(KEY_HIRES_FIX, hiresFixVal, FontAwesome.EXPAND);
        optionalRow = new FlowPane(12, 12, denoiseCard, hiresCard, modelHashCard, controlNetCard);
        fitCardToText(denoiseCard, denoiseVal, optionalRow, CARD_MIN_WIDTH);
        fitCardToText(hiresCard, hiresFixVal, optionalRow, CARD_MIN_WIDTH);
        fitCardToText(modelHashCard, modelHashVal, optionalRow, CARD_MIN_WIDTH);
        fitCardToText(controlNetCard, controlNetVal, optionalRow, CARD_MIN_WIDTH);
        updateOptionalCards();

        lorasVal.setEditable(false);
        lorasVal.setWrapText(true);
        lorasVal.setPrefHeight(70);
        lorasVal.getStyleClass().add("text-area");
        lorasVal.setStyle("-fx-background-color: transparent; -fx-background-insets: 0; -fx-padding: 0;");
        keepFittedToContent(lorasVal, 40, () -> 200);

        statsWrapper.getChildren().addAll(
                row1, row2, row3, optionalRow,
                createStatCard("Loras Used", lorasVal, FontAwesome.PUZZLE_PIECE)
        );

        metadataPanel.getChildren().addAll(promptsWrapper, statsWrapper);

        mainSplit.getChildren().addAll(imageColumn, metadataPanel);

        Label title = new Label("AI Image Metadata Viewer");
        title.getStyleClass().add("content-title");

        container.getChildren().addAll(title, mainSplit);

        // Below the breakpoint, move metadataPanel out of the HBox and into the
        // outer VBox so it stacks under the image (full-width) instead of being
        // squeezed side-by-side until content is clipped past the window edge.
        Runnable applyResponsiveLayout = () -> {
            boolean narrow = this.getWidth() > 0 && this.getWidth() < RESPONSIVE_BREAKPOINT;
            if (narrow && mainSplit.getChildren().contains(metadataPanel)) {
                mainSplit.getChildren().remove(metadataPanel);
                container.getChildren().add(metadataPanel);
            } else if (!narrow && !mainSplit.getChildren().contains(metadataPanel)) {
                container.getChildren().remove(metadataPanel);
                mainSplit.getChildren().add(metadataPanel);
            }
        };
        this.widthProperty().addListener((obs, oldW, newW) -> applyResponsiveLayout.run());
        this.heightProperty().addListener((obs, oldH, newH) -> {
            promptMaxHeight = Math.max(PROMPT_MAX_HEIGHT, newH.doubleValue() * 0.45);
            autoSizeTextArea(promptText, PROMPT_MIN_HEIGHT, promptMaxHeight);
            autoSizeTextArea(negativePromptText, NEGATIVE_MIN_HEIGHT, promptMaxHeight);
        });
        installDropTarget();

        StackPane root = new StackPane(container);
        toast.getStyleClass().add("toast");
        toast.setVisible(false);
        toast.setMouseTransparent(true);
        StackPane.setAlignment(toast, Pos.BOTTOM_CENTER);
        StackPane.setMargin(toast, new Insets(0, 0, 24, 0));
        root.getChildren().add(toast);

        this.setContent(root);
    }

    private static final Font STAT_VALUE_FONT = Font.font(null, FontWeight.BOLD, 19.6);
    /** Card padding (15 each side) + border (1 each side) + room for the caret. */
    private static final double CARD_CHROME = 2 * 15.0 + 2 + 12;

    /**
     * Sizes a stat card to the text it holds, so a long value (model name, sampler)
     * grows the card while there is room instead of being clipped behind a fixed
     * width. The card never grows past its row; the FlowPane wraps it onto the next
     * line first, and only a value wider than the whole row is clipped.
     */
    private static void fitCardToText(VBox card, TextField field, Region row, double minWidth) {
        Runnable fit = () -> {
            Text measure = new Text(field.getText());
            measure.setFont(STAT_VALUE_FONT);
            double wanted = Math.max(minWidth, measure.getLayoutBounds().getWidth() + CARD_CHROME);
            double cap = row.getWidth() > 0 ? row.getWidth() : Double.MAX_VALUE;
            card.setPrefWidth(Math.min(wanted, cap));
        };
        field.textProperty().addListener((obs, oldText, newText) -> fit.run());
        row.widthProperty().addListener((obs, oldW, newW) -> fit.run());
        fit.run();
    }

    /** Re-fits a read-only TextArea whenever its text or its width changes. */
    private static void keepFittedToContent(TextArea area, double minHeight, DoubleSupplier maxHeight) {
        area.textProperty().addListener((obs, oldText, newText) -> autoSizeTextArea(area, minHeight, maxHeight.getAsDouble()));
        area.widthProperty().addListener((obs, oldW, newW) -> autoSizeTextArea(area, minHeight, maxHeight.getAsDouble()));
    }

    /**
     * Grows a prompt TextArea to fit its wrapped content, up to maxHeight —
     * beyond that the TextArea's own built-in scrollbar takes over instead of
     * pushing the rest of the page further down indefinitely.
     */
    private static void autoSizeTextArea(TextArea area, double minHeight, double maxHeight) {
        double wrapWidth = area.getWidth() > 0 ? area.getWidth() - 24 : 500;
        Text measure = new Text(area.getText());
        measure.setFont(area.getFont());
        measure.setWrappingWidth(Math.max(wrapWidth, 50));
        double contentHeight = measure.getLayoutBounds().getHeight() + 24;
        area.setPrefHeight(Math.clamp(contentHeight, minHeight, maxHeight));
    }

    private static void flashToast(Label toastLabel, String message) {
        toastLabel.setText(message);
        toastLabel.setOpacity(0);
        toastLabel.setVisible(true);

        FadeTransition fadeIn = new FadeTransition(Duration.millis(150), toastLabel);
        fadeIn.setToValue(1);
        PauseTransition hold = new PauseTransition(Duration.millis(1400));
        FadeTransition fadeOut = new FadeTransition(Duration.millis(300), toastLabel);
        fadeOut.setToValue(0);
        fadeOut.setOnFinished(e -> toastLabel.setVisible(false));

        new SequentialTransition(fadeIn, hold, fadeOut).play();
    }

    private void setupImageArea() {
        imageArea.getStyleClass().add(DROP_ZONE);
        imageArea.setPrefSize(320, 320);
        imageArea.setCursor(javafx.scene.Cursor.HAND);
        imageArea.setFocusTraversable(false);

        FontIcon icon = new FontIcon(FontAwesome.CLOUD_UPLOAD);
        icon.setIconSize(32);
        Label dropLabel = new Label("Drop Image Here or Click to Browse");
        dropLabel.setStyle("-fx-text-fill: -app-text-muted; -fx-font-size: 14px;");
        dropHint.setAlignment(Pos.CENTER);
        dropHint.getChildren().addAll(icon, dropLabel);

        previewImageView.setFitWidth(300);
        previewImageView.setFitHeight(300);
        previewImageView.setPreserveRatio(true);
        previewImageView.setSmooth(true);
        previewImageView.setVisible(false);
        previewImageView.setManaged(false);

        imageArea.getChildren().addAll(dropHint, previewImageView);

        imageArea.setOnMouseClicked(e -> {
            if (lastFile != null && lastFile.exists()) {
                showFullScreenImage(lastFile);
            } else {
                openFilePicker();
            }
        });
    }

    /** The whole view accepts a dropped image; the drop-zone only lights up to show it is listening. */
    private void installDropTarget() {
        this.setOnDragOver(e -> {
            if (e.getDragboard().hasFiles()) {
                e.acceptTransferModes(javafx.scene.input.TransferMode.COPY);
                if (!imageArea.getStyleClass().contains(DROP_ZONE_ACTIVE)) {
                    imageArea.getStyleClass().add(DROP_ZONE_ACTIVE);
                }
            }
            e.consume();
        });
        this.setOnDragExited(e -> imageArea.getStyleClass().remove(DROP_ZONE_ACTIVE));
        this.setOnDragDropped(e -> {
            if (e.getDragboard().hasFiles()) {
                process(e.getDragboard().getFiles().get(0));
                e.setDropCompleted(true);
            }
            imageArea.getStyleClass().remove(DROP_ZONE_ACTIVE);
            e.consume();
        });
    }

    private void openFilePicker() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Select an Image");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                "Images", "*.png", "*.jpg", "*.jpeg", "*.webp"));

        File selected = chooser.showOpenDialog(this.getScene() != null ? this.getScene().getWindow() : null);
        if (selected != null) {
            process(selected);
        }
    }

    private void showFullScreenImage(File file) {
        Stage stage = new Stage();
        stage.initOwner(this.getScene().getWindow());
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.initStyle(StageStyle.TRANSPARENT);

        ImageView fullView = new ImageView();
        fullView.setPreserveRatio(true);
        fullView.setSmooth(true);

        loadImageIntoView(file, fullView);

        fullView.fitWidthProperty().bind(stage.widthProperty());
        fullView.fitHeightProperty().bind(stage.heightProperty());

        StackPane root = new StackPane(fullView);
        root.setStyle("-fx-background-color: rgba(0, 0, 0, 0.9);");
        root.setOnMouseClicked(e -> stage.close());

        Scene scene = new Scene(root);
        scene.setFill(Color.TRANSPARENT);

        scene.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ESCAPE) stage.close();
        });

        stage.setScene(scene);
        stage.setFullScreen(true);
        stage.setFullScreenExitHint("");
        stage.show();
    }

    private void loadImageSafe(File f) {
        if (f != null) {
            loadImageIntoView(f, previewImageView);
        }

        boolean hasImage = previewImageView.getImage() != null;
        dropHint.setVisible(!hasImage);
        dropHint.setManaged(!hasImage);
        previewImageView.setVisible(hasImage);
        previewImageView.setManaged(hasImage);
        fullScreenHint.setVisible(hasImage);
        fullScreenHint.setManaged(hasImage);

        imageArea.getStyleClass().removeAll(DROP_ZONE, "image-frame");
        imageArea.getStyleClass().add(hasImage ? "image-frame" : DROP_ZONE);
    }

    private void loadImageIntoView(File f, ImageView view) {
        try {
            Image img = MetadataService.loadFxImage(f);
            view.setImage(img);
        } catch (Exception e) {
            log.error("Failed to load image {}", f, e);
            view.setImage(null);
        }
    }

    private Button createBrowseButton() {
        Button btnBrowse = new Button("Browse...");
        btnBrowse.setGraphic(new FontIcon(FontAwesome.FOLDER_OPEN));
        btnBrowse.getStyleClass().add(BUTTON);
        btnBrowse.setMaxWidth(Double.MAX_VALUE);
        btnBrowse.setOnAction(e -> openFilePicker());
        return btnBrowse;
    }

    private Button createClearButton() {
        Button btnClear = new Button();
        btnClear.setGraphic(new FontIcon(FontAwesome.TIMES));
        btnClear.getStyleClass().add(BUTTON);
        btnClear.setTooltip(new Tooltip("Clear the loaded image"));
        btnClear.setDisable(true);
        btnClear.setOnAction(e -> clear());
        return btnClear;
    }

    /** Back to the empty drop-zone state: no image, no values, nothing still loading. */
    private void clear() {
        if (currentTask != null) {
            currentTask.cancel();
            currentTask = null;
        }
        lastFile = null;
        lastData = null;

        previewImageView.setImage(null);
        loadImageSafe(null);
        fileNameLabel.setText("");
        fileNameLabel.setTooltip(null);
        fileNameLabel.setVisible(false);
        fileNameLabel.setManaged(false);

        promptText.clear();
        negativePromptText.clear();
        for (TextField field : List.of(modelVal, softwareVal, samplerVal, schedulerVal, stepsVal, cfgVal,
                seedVal, sizeVal, fileSizeVal, denoiseVal, hiresFixVal, modelHashVal, controlNetVal)) {
            field.setText("-");
        }
        lorasVal.setText("-");
        updateOptionalCards();

        rawButton.setDisable(true);
        clearButton.setDisable(true);
        if (this.getScene() != null) {
            this.getScene().setCursor(javafx.scene.Cursor.DEFAULT);
        }
    }

    private Button createRawButton() {
        Button btnRaw = new Button("Raw");
        btnRaw.setTooltip(new Tooltip("Show the raw metadata"));
        btnRaw.setGraphic(new FontIcon(FontAwesome.CODE));
        btnRaw.getStyleClass().add(BUTTON);
        btnRaw.setMaxWidth(Double.MAX_VALUE);

        btnRaw.setOnAction(e -> {
            if (lastData == null || !lastData.containsKey("Raw")) return;
            Dialog<ButtonType> dialog = new Dialog<>();
            dialog.initStyle(StageStyle.TRANSPARENT);
            DialogPane pane = dialog.getDialogPane();
            pane.getStyleClass().add("custom-dialog");
            if (this.getScene() != null) pane.getStylesheets().addAll(this.getScene().getStylesheets());

            TextArea rawArea = new TextArea(lastData.get("Raw"));
            rawArea.setEditable(false);
            rawArea.setWrapText(true);
            rawArea.getStyleClass().add("text-area");

            Label dialogToast = new Label();
            dialogToast.getStyleClass().add("toast");
            dialogToast.setVisible(false);
            dialogToast.setMouseTransparent(true);

            Button copyRawBtn = new Button("Copy Raw");
            copyRawBtn.setGraphic(new FontIcon(FontAwesome.COPY));
            copyRawBtn.getStyleClass().add(BUTTON);
            copyRawBtn.setOnAction(ev -> {
                Clipboard clipboard = Clipboard.getSystemClipboard();
                ClipboardContent clipContent = new ClipboardContent();
                clipContent.putString(rawArea.getText());
                clipboard.setContent(clipContent);
                flashToast(dialogToast, "Raw metadata copied to clipboard");
            });

            Button closeBtn = new Button("Close Viewer");
            closeBtn.getStyleClass().add(BUTTON);
            closeBtn.setOnAction(ev -> dialog.setResult(ButtonType.CLOSE));

            HBox actions = new HBox(10, copyRawBtn, closeBtn);
            actions.setAlignment(Pos.CENTER_RIGHT);

            VBox content = new VBox(10, new Label("Raw Image Metadata"), rawArea, actions);
            content.setPadding(new Insets(20));

            StackPane dialogRoot = new StackPane(content, dialogToast);
            StackPane.setAlignment(dialogToast, Pos.BOTTOM_CENTER);
            StackPane.setMargin(dialogToast, new Insets(0, 0, 16, 0));
            pane.setContent(dialogRoot);

            setupDialogDragging(pane);
            dialog.setOnShowing(ev -> pane.getScene().setFill(Color.TRANSPARENT));
            dialog.showAndWait();
        });
        return btnRaw;
    }

    private void setupDialogDragging(DialogPane pane) {
        AtomicReference<Double> xOffset = new AtomicReference<>(0.0);
        AtomicReference<Double> yOffset = new AtomicReference<>(0.0);
        pane.setOnMousePressed(event -> {
            xOffset.set(event.getSceneX());
            yOffset.set(event.getSceneY());
        });
        pane.setOnMouseDragged(event -> {
            Window window = pane.getScene().getWindow();
            if (window != null) {
                window.setX(event.getScreenX() - xOffset.get());
                window.setY(event.getScreenY() - yOffset.get());
            }
        });
    }

    private VBox createPromptSection(String title, TextArea area, int height) {
        VBox section = new VBox(5);
        HBox header = new HBox(10);
        header.setAlignment(Pos.CENTER_LEFT);

        Label label = new Label(title);
        label.getStyleClass().add("app-title");

        Button copyBtn = new Button();
        copyBtn.setGraphic(new FontIcon(FontAwesome.COPY));
        copyBtn.getStyleClass().add(BUTTON);
        copyBtn.setTooltip(new Tooltip("Copy to Clipboard"));

        copyBtn.setOnAction(e -> copyToClipboard(area.getText(), title));

        header.getChildren().addAll(label, copyBtn);
        area.setWrapText(true);
        area.setEditable(false);
        area.setPrefHeight(height);
        keepFittedToContent(area, height, () -> promptMaxHeight);

        section.getChildren().addAll(header, area);
        return section;
    }

    private void copyToClipboard(String text, String what) {
        ClipboardContent content = new ClipboardContent();
        content.putString(text);
        Clipboard.getSystemClipboard().setContent(content);
        flashToast(toast, what + " copied to clipboard");
    }

    private TextField createSelectableField(String text) {
        TextField field = new TextField(text);
        field.setEditable(false);
        field.getStyleClass().add("selectable-stat-field");
        field.setStyle("-fx-background-color: transparent; -fx-background-insets: 0; -fx-padding: 0;");
        return field;
    }

    private VBox createStatCard(String title, TextInputControl valField, org.kordamp.ikonli.Ikon icon) {
        VBox card = new VBox(5);
        card.getStyleClass().add("income-stats-box");

        HBox header = new HBox(8);
        header.setAlignment(Pos.CENTER_LEFT);

        FontIcon fi = new FontIcon(icon);

        Label titleLbl = new Label(title);
        titleLbl.getStyleClass().add("stat-label");
        titleLbl.setMinWidth(Region.USE_PREF_SIZE);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button copyBtn = new Button();
        copyBtn.setGraphic(new FontIcon(FontAwesome.COPY));
        copyBtn.getStyleClass().add("copy-mini");
        copyBtn.setTooltip(new Tooltip("Copy " + title));
        copyBtn.setFocusTraversable(false);
        copyBtn.setOnAction(e -> copyToClipboard(valField.getText(), title));
        // Revealed on hover so the grid stays quiet, but never hidden from keyboard or screen readers.
        copyBtn.opacityProperty().bind(javafx.beans.binding.Bindings.when(card.hoverProperty()).then(1.0).otherwise(0.0));

        header.getChildren().addAll(fi, titleLbl, spacer, copyBtn);
        card.getChildren().addAll(header, valField);

        return card;
    }

    private static void showIfPresent(VBox card, String value) {
        boolean present = value != null && !value.isBlank();
        card.setVisible(present);
        card.setManaged(present);
    }

    /** Denoise, Hires. fix, Model hash and ControlNet only exist for some tools; their cards appear only when there is a value. */
    private void updateOptionalCards() {
        showIfPresent(denoiseCard, lastData == null ? null : lastData.get(KEY_DENOISE));
        showIfPresent(hiresCard, lastData == null ? null : lastData.get(KEY_HIRES_FIX));
        showIfPresent(modelHashCard, lastData == null ? null : lastData.get(KEY_MODEL_HASH));
        showIfPresent(controlNetCard, lastData == null ? null : lastData.get(KEY_CONTROLNET));
        boolean any = denoiseCard.isVisible() || hiresCard.isVisible()
                || modelHashCard.isVisible() || controlNetCard.isVisible();
        optionalRow.setVisible(any);
        optionalRow.setManaged(any);
    }

    public void process(File f) {
        this.lastFile = f;
        fileNameLabel.setText(f.getName());
        fileNameLabel.setTooltip(new Tooltip(f.getAbsolutePath()));
        fileNameLabel.setVisible(true);
        fileNameLabel.setManaged(true);
        promptText.setText("Parsing metadata...");
        if (this.getScene() != null) {
            this.getScene().setCursor(javafx.scene.Cursor.WAIT);
        }

        Task<Map<String, String>> extractionTask = new Task<Map<String, String>>() {
            @Override
            protected Map<String, String> call() throws Exception {
                return service.getExtractedData(f);
            }
        };

        currentTask = extractionTask;
        clearButton.setDisable(false);

        extractionTask.setOnSucceeded(e -> {
            lastData = extractionTask.getValue();

            promptText.setText(lastData.getOrDefault("Prompt", ""));
            negativePromptText.setText(lastData.getOrDefault("Negative", "None"));

            modelVal.setText(lastData.getOrDefault("Model", "N/A"));
            softwareVal.setText(lastData.getOrDefault("Software", "Unknown"));
            samplerVal.setText(lastData.getOrDefault("Sampler", "N/A"));
            schedulerVal.setText(lastData.getOrDefault("Scheduler", "N/A"));
            stepsVal.setText(lastData.getOrDefault("Steps", "N/A"));
            cfgVal.setText(lastData.getOrDefault("CFG", "N/A"));
            seedVal.setText(lastData.getOrDefault("Seed", "N/A"));
            sizeVal.setText(lastData.getOrDefault("Resolution", "N/A"));
            denoiseVal.setText(lastData.getOrDefault(KEY_DENOISE, ""));
            hiresFixVal.setText(lastData.getOrDefault(KEY_HIRES_FIX, ""));
            modelHashVal.setText(lastData.getOrDefault(KEY_MODEL_HASH, ""));
            controlNetVal.setText(lastData.getOrDefault(KEY_CONTROLNET, ""));
            updateOptionalCards();
            rawButton.setDisable(!lastData.containsKey("Raw"));
            fileSizeVal.setText(lastData.getOrDefault("FileSize", "N/A"));
            lorasVal.setText(lastData.getOrDefault("Loras", "None"));

            loadImageSafe(f);

            if (this.getScene() != null) {
                this.getScene().setCursor(javafx.scene.Cursor.DEFAULT);
            }
        });

        extractionTask.setOnFailed(e -> {
            Throwable ex = extractionTask.getException();
            promptText.setText("Error reading file: " + (ex != null ? ex.getMessage() : "Unknown error"));
            modelVal.setText("Error");
            rawButton.setDisable(true);
            if (this.getScene() != null) {
                this.getScene().setCursor(javafx.scene.Cursor.DEFAULT);
            }
            if (ex != null) {
                log.error("Extraction failed for {}", f, ex);
            }

            loadImageSafe(f);
        });

        // A daemon, so a read still running when the window closes cannot keep the process alive.
        Thread worker = new Thread(extractionTask);
        worker.setDaemon(true);
        worker.start();
    }
}