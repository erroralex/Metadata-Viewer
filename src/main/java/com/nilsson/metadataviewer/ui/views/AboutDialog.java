package com.nilsson.metadataviewer.ui.views;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.StageStyle;
import javafx.stage.Window;

import java.awt.Desktop;
import java.net.URI;

public class AboutDialog {
    private static final Logger log = LoggerFactory.getLogger(AboutDialog.class);


    private static final String VERSION = versionOrDefault();
    private static final String REPO_URL = "https://github.com/erroralex/Metadata-Viewer";
    private static final String ISSUES_URL = REPO_URL + "/issues";
    private static final String LIBRARY_URL = "https://github.com/erroralex/Latent-Library";
    private static final String SPONSOR_GITHUB_URL = "https://github.com/sponsors/erroralex";
    private static final String SPONSOR_KOFI_URL = "https://ko-fi.com/error_alex";

    private AboutDialog() {
    }

    public static void show(Window owner) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.initOwner(owner);
        dialog.initStyle(StageStyle.TRANSPARENT);

        DialogPane pane = dialog.getDialogPane();
        pane.getStyleClass().add("custom-dialog");
        if (owner != null && owner.getScene() != null) {
            pane.getStylesheets().addAll(owner.getScene().getStylesheets());
        }
        pane.getButtonTypes().add(ButtonType.CLOSE);

        VBox content = new VBox(15);
        content.setPadding(new Insets(25));
        content.setAlignment(Pos.CENTER);
        content.setPrefWidth(380);

        Label appName = new Label("Metadata Viewer");
        appName.getStyleClass().add("app-title");

        Label version = new Label(VERSION);
        version.setStyle("-fx-text-fill: -app-text-muted; -fx-font-size: 0.85em;");

        Label movedNote = new Label(
                "Favorites, the Metadata Scrubber, and Speed Sorter have moved to Latent Library.");
        movedNote.setWrapText(true);
        movedNote.setStyle("-fx-text-fill: -app-text-muted; -fx-font-size: 0.85em; -fx-text-alignment: center;");
        movedNote.setAlignment(Pos.CENTER);

        HBox projectLinks = new HBox(10,
                linkButton("GitHub", REPO_URL),
                linkButton("Report an issue", ISSUES_URL),
                linkButton("Latent Library", LIBRARY_URL));
        projectLinks.setAlignment(Pos.CENTER);

        Label supportLabel = new Label("Support the project");
        supportLabel.setStyle("-fx-text-fill: -app-text-muted; -fx-font-size: 0.85em;");

        HBox sponsorLinks = new HBox(10,
                linkButton("GitHub Sponsors", SPONSOR_GITHUB_URL),
                linkButton("Ko-fi", SPONSOR_KOFI_URL));
        sponsorLinks.setAlignment(Pos.CENTER);

        content.getChildren().addAll(appName, version, movedNote, projectLinks, supportLabel, sponsorLinks);
        pane.setContent(content);

        dialog.setOnShowing(e -> pane.getScene().setFill(Color.TRANSPARENT));
        dialog.showAndWait();
    }

    private static String versionOrDefault() {
        String version = AboutDialog.class.getPackage().getImplementationVersion();
        // No manifest when run from the IDE, so there is no release number to show.
        return version != null ? "v" + version : "dev build";
    }

    private static Button linkButton(String text, String url) {
        Button button = new Button(text);
        button.getStyleClass().add("button");
        button.setTooltip(new Tooltip(url));
        button.setOnAction(e -> openLink(url));
        return button;
    }

    private static void openLink(String url) {
        try {
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().browse(new URI(url));
            }
        } catch (Exception e) {
            log.error("Failed to open {}", url, e);
        }
    }
}
