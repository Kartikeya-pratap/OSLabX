package com.oslabx;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import java.io.File;
import java.io.IOException;
import java.net.URL;

/**
 * OSLabX - Cross-Platform OS Learning Laboratory
 * Main Application Entry Point
 */
public class MainApp extends Application {

    @Override
    public void start(Stage stage) throws IOException {
        String viewProp = System.getProperty("oslabx.initialView", "home");
        if (new File("view_linux.flag").exists()) {
            new File("view_linux.flag").delete();
            viewProp = "linux";
        } else if (new File("view_windows.flag").exists()) {
            new File("view_windows.flag").delete();
            viewProp = "windows";
        } else if (new File("view_macos.flag").exists()) {
            new File("view_macos.flag").delete();
            viewProp = "macos";
        }

        String fxml = "windows".equalsIgnoreCase(viewProp)
                ? "/com/oslabx/fxml/WindowsView.fxml"
                : ("linux".equalsIgnoreCase(viewProp)
                        ? "/com/oslabx/fxml/LinuxView.fxml"
                        : ("macos".equalsIgnoreCase(viewProp)
                                ? "/com/oslabx/fxml/MacOSDesktopView.fxml"
                                : "/com/oslabx/fxml/MainView.fxml"));

        FXMLLoader loader = new FXMLLoader(getClass().getResource(fxml));
        Scene scene = new Scene(loader.load(), 1200, 700);
        scene.setFill(Color.TRANSPARENT);

        // Load stylesheet
        URL cssResource = getClass().getResource("/com/oslabx/css/styles.css");
        if (cssResource != null) {
            scene.getStylesheets().add(cssResource.toExternalForm());
        }

        // Stage configuration
        stage.initStyle(StageStyle.DECORATED);
        stage.setTitle("OSLabX");
        stage.setMinWidth(960);
        stage.setMinHeight(580);

        // Set application icon from official logo
        try (var iconStream = getClass().getResourceAsStream("/com/oslabx/images/logo_emblem.png")) {
            if (iconStream != null) {
                stage.getIcons().add(new Image(iconStream));
            } else {
                try (var fallbackStream = getClass().getResourceAsStream("/com/oslabx/images/logo.png")) {
                    if (fallbackStream != null) {
                        stage.getIcons().add(new Image(fallbackStream));
                    }
                }
            }
        } catch (Exception e) {
            System.out.println("Icon not loaded: " + e.getMessage());
        }

        stage.setScene(scene);
        stage.show();

        // Verification snapshot triggered automatically or via property
        javafx.animation.PauseTransition pause = new javafx.animation.PauseTransition(javafx.util.Duration.millis(1200));
        pause.setOnFinished(e -> {
            try {
                javafx.scene.image.WritableImage fxImage = scene.snapshot(null);
                int width = (int) fxImage.getWidth();
                int height = (int) fxImage.getHeight();
                java.awt.image.BufferedImage bImage = new java.awt.image.BufferedImage(width, height, java.awt.image.BufferedImage.TYPE_INT_ARGB);
                javafx.scene.image.PixelReader reader = fxImage.getPixelReader();
                for (int y = 0; y < height; y++) {
                    for (int x = 0; x < width; x++) {
                        bImage.setRGB(x, y, reader.getArgb(x, y));
                    }
                }
                String path = System.getProperty("oslabx.snapshot.path", "C:/Users/pmimi/.gemini/antigravity/brain/dcd069bb-3ec1-419e-bb01-b673ffa6268c/current_app_render.png");
                File outputFile = new File(path);
                javax.imageio.ImageIO.write(bImage, "png", outputFile);
                System.out.println("OSLABX_SNAPSHOT_SAVED: " + outputFile.getAbsolutePath());
                File flag = new File("exit_after_snapshot.flag");
                if (Boolean.getBoolean("oslabx.exitAfterSnapshot") || "true".equalsIgnoreCase(System.getenv("OSLABX_EXIT")) || flag.exists()) {
                    flag.delete();
                    Platform.exit();
                }
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        });
        pause.play();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
