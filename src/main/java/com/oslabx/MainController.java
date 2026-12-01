package com.oslabx;

import javafx.animation.FadeTransition;
import javafx.animation.ScaleTransition;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Line;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.*;
import javafx.util.Duration;

import java.io.IOException;
import java.net.URL;
import java.util.ResourceBundle;

/**
 * MainController — OSLabX polished home screen controller.
 */
public class MainController implements Initializable {

    // ─── FXML Injections ──────────────────────────────────────────────
    @FXML private StackPane rootPane;
    @FXML private ImageView bgImageView;
    @FXML private ImageView imgLogoEmblem;

    @FXML private Button btnLight;
    @FXML private Button btnSystem;
    @FXML private Button btnDark;

    @FXML private HBox accentLineBox;
    @FXML private HBox headingBox;

    @FXML private StackPane cardWindows;
    @FXML private StackPane cardLinux;
    @FXML private StackPane cardMacOS;

    @FXML private StackPane cardWindowsBg;
    @FXML private StackPane cardLinuxBg;
    @FXML private StackPane cardMacOSBg;

    @FXML private ImageView imgCardWindows;
    @FXML private ImageView imgCardLinux;
    @FXML private ImageView imgCardMacOS;

    @FXML private ImageView imgWinIcon;
    @FXML private ImageView imgTuxIcon;
    @FXML private ImageView imgMacIcon;
    @FXML private ImageView imgAiRobot;

    @FXML private Button btnLaunchWindows;
    @FXML private Button btnLaunchLinux;
    @FXML private Button btnLaunchMacOS;
    @FXML private Button btnAiChat;

    @FXML private HBox askAiPanel;
    @FXML private VBox aiChatDrawer;
    @FXML private TextField chatInput;

    // ─── State ────────────────────────────────────────────────────────
    private final StringProperty currentTheme = new SimpleStringProperty("system");
    private boolean aiPanelOpen = false;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        loadImages();
        setupCardGeometry();
        buildAccentLine();
        buildGradientHeading();
        setupThemeButtons();
        setupOSCards();

        // Apply theme as soon as scene is attached to rootPane
        rootPane.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene != null) {
                applyTheme(currentTheme.get());
                // Bind panoramic background safely to Scene dimensions
                if (bgImageView != null) {
                    bgImageView.fitWidthProperty().bind(newScene.widthProperty());
                    bgImageView.fitHeightProperty().bind(newScene.heightProperty());
                }
            }
        });
        applyTheme("system");
    }

    // ──────────────────────────────────────────────────────────────────
    //  Image Loading
    // ──────────────────────────────────────────────────────────────────

    private void loadImages() {
        // Panoramic Background
        safeLoad(bgImageView, "/com/oslabx/images/bg_workspace.jpg");

        // Official Logo Emblem
        safeLoad(imgLogoEmblem, "/com/oslabx/images/logo_emblem.png");

        // Card Sceneries
        safeLoad(imgCardWindows, "/com/oslabx/images/card_windows.jpg");
        safeLoad(imgCardLinux,   "/com/oslabx/images/card_linux.jpg");
        safeLoad(imgCardMacOS,   "/com/oslabx/images/card_macos.jpg");

        // Card Icons
        safeLoad(imgWinIcon, "/com/oslabx/images/icon_windows.png");
        safeLoad(imgTuxIcon, "/com/oslabx/images/icon_tux.png");
        safeLoad(imgMacIcon, "/com/oslabx/images/icon_apple.png");

        // Mascot
        safeLoad(imgAiRobot, "/com/oslabx/images/ai_robot_clean.png");
    }

    private void safeLoad(ImageView iv, String path) {
        if (iv == null) return;
        try (var stream = getClass().getResourceAsStream(path)) {
            if (stream != null) {
                iv.setImage(new Image(stream));
            } else {
                System.out.println("[OSLabX] Resource not found: " + path);
            }
        } catch (Exception e) {
            System.out.println("[OSLabX] Image load error (" + path + "): " + e.getMessage());
        }
    }

    // ──────────────────────────────────────────────────────────────────
    //  Card Geometry & Corner Clipping
    //  (Only clip background layers so outer glow and shadows bloom!)
    // ──────────────────────────────────────────────────────────────────

    private void setupCardGeometry() {
        clipBackground(cardWindowsBg);
        clipBackground(cardLinuxBg);
        clipBackground(cardMacOSBg);
    }

    private void clipBackground(StackPane bgContainer) {
        if (bgContainer == null) return;
        Rectangle clip = new Rectangle(315, 370);
        clip.setArcWidth(44);
        clip.setArcHeight(44);
        bgContainer.setClip(clip);
    }

    // ──────────────────────────────────────────────────────────────────
    //  Accent Line & Gradient Heading
    // ──────────────────────────────────────────────────────────────────

    private void buildAccentLine() {
        if (accentLineBox == null) return;
        Line line = new Line(0, 0, 42, 0);
        line.getStyleClass().add("accent-line-node");
        accentLineBox.getChildren().setAll(line);
    }

    private void buildGradientHeading() {
        if (headingBox == null) return;

        Text plain = new Text("Choose Your ");
        plain.getStyleClass().add("heading-main-text");

        Text accent = new Text("Environment");
        accent.getStyleClass().add("heading-accent-text");

        LinearGradient gradient = new LinearGradient(
                0, 0, 1, 0, true, CycleMethod.NO_CYCLE,
                new Stop(0.0, Color.web("#22d3ee")),
                new Stop(0.5, Color.web("#60a5fa")),
                new Stop(1.0, Color.web("#818cf8"))
        );
        accent.setFill(gradient);

        TextFlow flow = new TextFlow(plain, accent);
        flow.setTextAlignment(TextAlignment.CENTER);

        Font headingFont = Font.font("Segoe UI", FontWeight.BOLD, 36);
        plain.setFont(headingFont);
        accent.setFont(headingFont);

        headingBox.getChildren().setAll(flow);
        HBox.setHgrow(flow, Priority.ALWAYS);
        flow.setMaxWidth(Double.MAX_VALUE);
    }

    // ──────────────────────────────────────────────────────────────────
    //  Theme Selector
    // ──────────────────────────────────────────────────────────────────

    private void setupThemeButtons() {
        if (btnLight != null) btnLight.setOnAction(e -> applyTheme("light"));
        if (btnSystem != null) btnSystem.setOnAction(e -> applyTheme("system"));
        if (btnDark != null) btnDark.setOnAction(e -> applyTheme("dark"));
    }

    public void applyTheme(String theme) {
        currentTheme.set(theme);

        if (btnLight != null) btnLight.getStyleClass().remove("theme-btn-active");
        if (btnSystem != null) btnSystem.getStyleClass().remove("theme-btn-active");
        if (btnDark != null) btnDark.getStyleClass().remove("theme-btn-active");

        Scene scene = rootPane.getScene();
        if (scene != null) {
            scene.getStylesheets().removeIf(s -> s.contains("theme-"));
        }

        switch (theme) {
            case "light" -> {
                if (btnLight != null) btnLight.getStyleClass().add("theme-btn-active");
                addSheet(scene, "/com/oslabx/css/theme-light.css");
            }
            case "system" -> {
                if (btnSystem != null) btnSystem.getStyleClass().add("theme-btn-active");
                if ("light".equals(detectSystemTheme())) {
                    addSheet(scene, "/com/oslabx/css/theme-light.css");
                }
            }
            default -> {
                if (btnDark != null) btnDark.getStyleClass().add("theme-btn-active");
            }
        }
    }

    private void addSheet(Scene scene, String path) {
        if (scene == null) return;
        URL u = getClass().getResource(path);
        if (u != null) scene.getStylesheets().add(u.toExternalForm());
    }

    private String detectSystemTheme() {
        try {
            Process proc = Runtime.getRuntime().exec(new String[]{
                "reg", "query",
                "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Themes\\Personalize",
                "/v", "AppsUseLightTheme"
            });
            String out = new String(proc.getInputStream().readAllBytes());
            if (out.contains("0x1")) return "light";
        } catch (Exception ignored) {}
        return "dark";
    }

    // ──────────────────────────────────────────────────────────────────
    //  OS Cards Setup
    // ──────────────────────────────────────────────────────────────────

    private void setupOSCards() {
        addCardHover(cardWindows);
        addCardHover(cardLinux);
        addCardHover(cardMacOS);

        if (cardWindows != null) {
            cardWindows.setOnMouseClicked(e -> {
                selectOS("Windows", cardWindows);
                if (e.getClickCount() == 2) {
                    openWindowsEnvironment();
                }
            });
        }
        if (cardLinux != null) {
            cardLinux.setOnMouseClicked(e -> {
                selectOS("Linux", cardLinux);
                if (e.getClickCount() == 2) {
                    openLinuxEnvironment();
                }
            });
        }
        if (cardMacOS != null) {
            cardMacOS.setOnMouseClicked(e -> {
                selectOS("macOS", cardMacOS);
                if (e.getClickCount() == 2) {
                    openMacOSEnvironment();
                }
            });
        }

        if (btnLaunchWindows != null) btnLaunchWindows.setOnAction(e -> openWindowsEnvironment());
        if (btnLaunchLinux != null) btnLaunchLinux.setOnAction(e -> openLinuxEnvironment());
        if (btnLaunchMacOS != null) btnLaunchMacOS.setOnAction(e -> openMacOSEnvironment());
    }

    private void addCardHover(StackPane card) {
        if (card == null) return;
        card.setOnMouseEntered(e -> {
            ScaleTransition st = new ScaleTransition(Duration.millis(160), card);
            st.setToX(1.025);
            st.setToY(1.025);
            st.play();
        });
        card.setOnMouseExited(e -> {
            ScaleTransition st = new ScaleTransition(Duration.millis(160), card);
            st.setToX(1.0);
            st.setToY(1.0);
            st.play();
        });
    }

    private void selectOS(String os, StackPane selected) {
        if (cardWindows != null) cardWindows.getStyleClass().remove("card-selected");
        if (cardLinux != null) cardLinux.getStyleClass().remove("card-selected");
        if (cardMacOS != null) cardMacOS.getStyleClass().remove("card-selected");
        if (selected != null) selected.getStyleClass().add("card-selected");
        System.out.println("[OSLabX] Selected OS card: " + os);
    }

    private void launchOS(String os) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION,
                os + " Learning Laboratory will be available in the upcoming " + os + " module.",
                ButtonType.OK);
        alert.setTitle("OSLabX Environment");
        alert.setHeaderText(os + " Module");
        alert.showAndWait();
    }

    public WindowsController openWindowsEnvironment() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/oslabx/fxml/WindowsView.fxml"));
            Parent root = loader.load();
            WindowsController ctrl = loader.getController();
            root.setUserData(ctrl);
            if (ctrl != null) {
                ctrl.applyTheme(currentTheme.get());
            }
            Scene scene = rootPane.getScene();
            if (scene != null) {
                scene.setRoot(root);
            }
            return ctrl;
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    public LinuxController openLinuxEnvironment() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/oslabx/fxml/LinuxView.fxml"));
            Parent root = loader.load();
            LinuxController ctrl = loader.getController();
            root.setUserData(ctrl);
            if (ctrl != null) {
                ctrl.applyTheme(currentTheme.get());
            }
            Scene scene = rootPane.getScene();
            if (scene != null) {
                scene.setRoot(root);
            }
            return ctrl;
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    public MacOSDesktopController openMacOSEnvironment() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/oslabx/fxml/MacOSDesktopView.fxml"));
            Parent root = loader.load();
            MacOSDesktopController ctrl = loader.getController();
            root.setUserData(ctrl);
            if (ctrl != null) {
                ctrl.applyTheme(currentTheme.get());
            }
            Scene scene = rootPane.getScene();
            if (scene != null) {
                scene.setRoot(root);
            }
            return ctrl;
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    // ──────────────────────────────────────────────────────────────────
    //  Ask AI Panel
    // ──────────────────────────────────────────────────────────────────

    @FXML
    private void toggleAiPanel() {
        aiPanelOpen = !aiPanelOpen;
        if (aiChatDrawer == null) return;

        if (aiPanelOpen) {
            aiChatDrawer.setVisible(true);
            aiChatDrawer.setManaged(true);
            FadeTransition ft = new FadeTransition(Duration.millis(200), aiChatDrawer);
            ft.setFromValue(0);
            ft.setToValue(1);
            ft.play();
        } else {
            FadeTransition ft = new FadeTransition(Duration.millis(160), aiChatDrawer);
            ft.setFromValue(1);
            ft.setToValue(0);
            ft.setOnFinished(ev -> {
                aiChatDrawer.setVisible(false);
                aiChatDrawer.setManaged(false);
            });
            ft.play();
        }
    }

    @FXML
    private void sendChatMessage() {
        if (chatInput == null || chatInput.getText().isBlank()) return;
        String query = chatInput.getText().trim();
        System.out.println("[OSLabX AI Query] " + query);
        chatInput.clear();
    }
}
