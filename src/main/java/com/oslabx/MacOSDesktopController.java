package com.oslabx;

import com.oslabx.terminal.MacOSInterpreter;
import com.oslabx.vfs.MacOSFileSystem;
import com.oslabx.vfs.VirtualDirectory;
import com.oslabx.vfs.VirtualFile;
import com.oslabx.vfs.VirtualNode;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.ScaleTransition;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.SVGPath;
import javafx.util.Duration;

import java.io.IOException;
import java.net.URL;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * MacOSDesktopController — Controller for the authentic macOS Desktop Environment in OSLabX.
 * Features top menu bar, desktop icons, centered bottom Dock, draggable windows (Finder,
 * Terminal, System Monitor, Launchpad, Calculator, Notes, Settings), live activity graphs,
 * and synchronized VFS.
 */
public class MacOSDesktopController implements Initializable {

    // ─── Root & Background ────────────────────────────────────────────
    @FXML private StackPane rootPane;
    @FXML private ImageView bgImageView;
    @FXML private Pane desktopPane;

    // ─── Menu Bar ─────────────────────────────────────────────────────
    @FXML private Label lblClock;
    @FXML private MenuButton menuApple;

    // ─── Window: Finder ───────────────────────────────────────────────
    @FXML private VBox windowFinder;
    @FXML private HBox finderTitleBar;
    @FXML private Button btnFinderClose;
    @FXML private Button btnFinderMin;
    @FXML private Button btnFinderMax;
    @FXML private Label lblFinderPath;
    @FXML private FlowPane finderIconGrid;
    @FXML private TextField txtFinderSearch;
    @FXML private Button navFinderHome;
    @FXML private Button navFinderDesktop;
    @FXML private Button navFinderDocuments;
    @FXML private Button navFinderDownloads;
    @FXML private Button navFinderPictures;
    @FXML private Button navFinderMusic;
    @FXML private Button navFinderVideos;

    // ─── Window: Terminal ─────────────────────────────────────────────
    @FXML private VBox windowTerminal;
    @FXML private HBox termTitleBar;
    @FXML private Button btnTermClose;
    @FXML private Button btnTermMin;
    @FXML private Button btnTermMax;
    @FXML private ScrollPane termScrollPane;
    @FXML private VBox termLinesContainer;
    @FXML private Label lblPrompt;
    @FXML private TextField termInput;
    @FXML private HBox activePromptBox;

    // ─── Window: System Monitor ───────────────────────────────────────
    @FXML private VBox windowSysMon;
    @FXML private HBox sysMonTitleBar;
    @FXML private Button btnSysMonClose;
    @FXML private Button btnSysMonMin;
    @FXML private Button btnSysMonMax;
    @FXML private Label lblCpuVal;
    @FXML private Label lblMemVal;
    @FXML private Label lblDiskVal;
    @FXML private StackPane cpuRingPane;
    @FXML private StackPane memRingPane;
    @FXML private StackPane diskRingPane;
    @FXML private Canvas sysMonCanvas;
    @FXML private Label lblUptime;

    // ─── Window: Launchpad ────────────────────────────────────────────
    @FXML private VBox windowLaunchpad;
    @FXML private HBox launchpadTitleBar;
    @FXML private Button btnLaunchpadClose;
    @FXML private TextField txtLaunchpadSearch;
    @FXML private FlowPane launchpadGrid;

    // ─── Window: Notes ────────────────────────────────────────────────
    @FXML private VBox windowNotes;
    @FXML private HBox notesTitleBar;
    @FXML private TextArea txtNotesArea;

    // ─── Window: Calculator ───────────────────────────────────────────
    @FXML private VBox windowCalc;
    @FXML private HBox calcTitleBar;
    @FXML private Label lblCalcDisplay;

    // ─── Window: Settings ─────────────────────────────────────────────
    @FXML private VBox windowSettings;
    @FXML private HBox settingsTitleBar;
    @FXML private RadioButton rbThemeDark;
    @FXML private RadioButton rbThemeLight;
    @FXML private RadioButton rbThemeSystem;

    // ─── Bottom Dock ──────────────────────────────────────────────────
    @FXML private HBox dockContainer;
    @FXML private StackPane dockFinder;
    @FXML private StackPane dockLaunchpad;
    @FXML private StackPane dockTerminal;
    @FXML private StackPane dockFiles;
    @FXML private StackPane dockSettings;
    @FXML private StackPane dockBrowser;
    @FXML private StackPane dockAbout;
    @FXML private StackPane dockTrash;

    @FXML private Circle dotFinder;
    @FXML private Circle dotTerminal;
    @FXML private Circle dotSysMon;

    // ─── State & Models ───────────────────────────────────────────────
    private final MacOSFileSystem vfs = new MacOSFileSystem();
    private MacOSInterpreter interpreter;

    private final List<String> commandHistory = new ArrayList<>();
    private int historyIndex = -1;

    private final Deque<VirtualDirectory> backStack = new ArrayDeque<>();
    private final Deque<VirtualDirectory> forwardStack = new ArrayDeque<>();

    private final StringProperty currentTheme = new SimpleStringProperty("system");

    // Window Drag Offsets
    private double dragOffsetX = 0;
    private double dragOffsetY = 0;

    // Calculator state
    private String calcAccumulator = "0";
    private String calcOperation = "";
    private boolean calcStartNewNumber = true;

    // Live Uptime & Monitor animation
    private int uptimeSeconds = 2537; // 00:42:17 base uptime
    private final double[] waveData = new double[28];
    private Timeline clockTimeline;
    private Timeline monitorTimeline;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        this.interpreter = new MacOSInterpreter(vfs);

        loadAssets();
        setupClock();
        setupWindowDragging();
        setupDock();
        setupTerminal();
        setupFinder();
        setupSystemMonitor();
        setupLaunchpad();
        setupCalculator();

        // Listen for VFS changes (synced live across Finder & Terminal)
        vfs.addChangeListener(() -> Platform.runLater(() -> {
            refreshFinder();
            updateTerminalPrompt();
        }));

        refreshFinder();
        updateTerminalPrompt();

        // Bind background safely to scene dimensions
        rootPane.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene != null) {
                applyTheme(currentTheme.get());
                if (bgImageView != null) {
                    bgImageView.fitWidthProperty().bind(newScene.widthProperty());
                    bgImageView.fitHeightProperty().bind(newScene.heightProperty());
                }
            }
        });
        applyTheme("system");
    }

    // ──────────────────────────────────────────────────────────────────
    //  Asset Loading
    // ──────────────────────────────────────────────────────────────────

    private void loadAssets() {
        safeLoad(bgImageView, "/com/oslabx/images/bg_macos_desktop.jpg");
    }

    private void safeLoad(ImageView iv, String path) {
        if (iv == null) return;
        try (var stream = getClass().getResourceAsStream(path)) {
            if (stream != null) {
                iv.setImage(new Image(stream));
            } else {
                System.out.println("[OSLabX macOS] Resource not found: " + path);
            }
        } catch (Exception e) {
            System.out.println("[OSLabX macOS] Asset load error (" + path + "): " + e.getMessage());
        }
    }

    // ──────────────────────────────────────────────────────────────────
    //  Top Menu Bar & Clock
    // ──────────────────────────────────────────────────────────────────

    private void setupClock() {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("EEE, MMM d  hh:mm a");
        if (lblClock != null) {
            lblClock.setText(LocalDateTime.now().format(formatter));
        }

        clockTimeline = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            if (lblClock != null) {
                lblClock.setText(LocalDateTime.now().format(formatter));
            }
        }));
        clockTimeline.setCycleCount(Animation.INDEFINITE);
        clockTimeline.play();
    }

    // ──────────────────────────────────────────────────────────────────
    //  Draggable Window Management
    // ──────────────────────────────────────────────────────────────────

    private void setupWindowDragging() {
        makeDraggable(windowFinder, finderTitleBar);
        makeDraggable(windowTerminal, termTitleBar);
        makeDraggable(windowSysMon, sysMonTitleBar);
        makeDraggable(windowLaunchpad, launchpadTitleBar);
        makeDraggable(windowNotes, notesTitleBar);
        makeDraggable(windowCalc, calcTitleBar);
        makeDraggable(windowSettings, settingsTitleBar);

        // Bring to front on click
        registerFocusOnPress(windowFinder);
        registerFocusOnPress(windowTerminal);
        registerFocusOnPress(windowSysMon);
        registerFocusOnPress(windowLaunchpad);
        registerFocusOnPress(windowNotes);
        registerFocusOnPress(windowCalc);
        registerFocusOnPress(windowSettings);
    }

    private void registerFocusOnPress(Node window) {
        if (window != null) {
            window.setOnMousePressed(e -> window.toFront());
        }
    }

    private void makeDraggable(Node window, Node titleBar) {
        if (window == null || titleBar == null) return;

        titleBar.setOnMousePressed(e -> {
            dragOffsetX = e.getSceneX() - window.getLayoutX();
            dragOffsetY = e.getSceneY() - window.getLayoutY();
            window.toFront();
        });

        titleBar.setOnMouseDragged(e -> {
            double newX = e.getSceneX() - dragOffsetX;
            double newY = e.getSceneY() - dragOffsetY;

            // Bounds protection within desktopPane
            double maxX = desktopPane != null ? desktopPane.getWidth() - 60 : 1100;
            double maxY = desktopPane != null ? desktopPane.getHeight() - 60 : 640;

            window.setLayoutX(Math.max(0, Math.min(maxX, newX)));
            window.setLayoutY(Math.max(26, Math.min(maxY, newY)));
        });
    }

    // ─── Window Visibility Controls ───

    @FXML public void openFinder() { showWindow(windowFinder); if (dotFinder != null) dotFinder.setVisible(true); }
    @FXML public void closeFinder() { hideWindow(windowFinder); if (dotFinder != null) dotFinder.setVisible(false); }
    @FXML public void toggleFinder() { toggleWindow(windowFinder, dotFinder); }

    @FXML public void openTerminal() { showWindow(windowTerminal); if (dotTerminal != null) dotTerminal.setVisible(true); }
    @FXML public void closeTerminal() { hideWindow(windowTerminal); if (dotTerminal != null) dotTerminal.setVisible(false); }
    @FXML public void toggleTerminal() { toggleWindow(windowTerminal, dotTerminal); }

    @FXML public void openSystemMonitor() { showWindow(windowSysMon); if (dotSysMon != null) dotSysMon.setVisible(true); }
    @FXML public void closeSystemMonitor() { hideWindow(windowSysMon); if (dotSysMon != null) dotSysMon.setVisible(false); }
    @FXML public void toggleSystemMonitor() { toggleWindow(windowSysMon, dotSysMon); }

    @FXML public void openLaunchpad() { showWindow(windowLaunchpad); }
    @FXML public void closeLaunchpad() { hideWindow(windowLaunchpad); }
    @FXML public void toggleLaunchpad() { toggleWindow(windowLaunchpad, null); }

    @FXML public void openNotes() { showWindow(windowNotes); }
    @FXML public void closeNotes() { hideWindow(windowNotes); }

    @FXML public void openCalculator() { showWindow(windowCalc); }
    @FXML public void closeCalculator() { hideWindow(windowCalc); }

    @FXML public void openSettings() { showWindow(windowSettings); }
    @FXML public void closeSettings() { hideWindow(windowSettings); }

    private void showWindow(Node window) {
        if (window == null) return;
        window.setVisible(true);
        window.setManaged(true);
        window.toFront();
    }

    private void hideWindow(Node window) {
        if (window == null) return;
        window.setVisible(false);
    }

    private void toggleWindow(Node window, Circle dot) {
        if (window == null) return;
        boolean nowVisible = !window.isVisible();
        window.setVisible(nowVisible);
        window.setManaged(nowVisible);
        if (nowVisible) window.toFront();
        if (dot != null) dot.setVisible(nowVisible);
    }

    // ──────────────────────────────────────────────────────────────────
    //  Bottom Dock Setup & Animations
    // ──────────────────────────────────────────────────────────────────

    private void setupDock() {
        setupDockHover(dockFinder);
        setupDockHover(dockLaunchpad);
        setupDockHover(dockTerminal);
        setupDockHover(dockFiles);
        setupDockHover(dockSettings);
        setupDockHover(dockBrowser);
        setupDockHover(dockAbout);
        setupDockHover(dockTrash);
    }

    private void setupDockHover(StackPane item) {
        if (item == null) return;
        item.setOnMouseEntered(e -> {
            ScaleTransition st = new ScaleTransition(Duration.millis(120), item);
            st.setToX(1.20);
            st.setToY(1.20);
            st.play();
        });
        item.setOnMouseExited(e -> {
            ScaleTransition st = new ScaleTransition(Duration.millis(120), item);
            st.setToX(1.0);
            st.setToY(1.0);
            st.play();
        });
    }

    // ──────────────────────────────────────────────────────────────────
    //  Finder (File Explorer) Implementation
    // ──────────────────────────────────────────────────────────────────

    private void setupFinder() {
        if (txtFinderSearch != null) {
            txtFinderSearch.textProperty().addListener((obs, old, query) -> filterFinder(query));
        }

        if (navFinderHome != null) navFinderHome.setOnAction(e -> navigateFinderTo(vfs.getUserHomeDirectory()));
        if (navFinderDesktop != null) navFinderDesktop.setOnAction(e -> navFinderSub("Desktop"));
        if (navFinderDocuments != null) navFinderDocuments.setOnAction(e -> navFinderSub("Documents"));
        if (navFinderDownloads != null) navFinderDownloads.setOnAction(e -> navFinderSub("Downloads"));
        if (navFinderPictures != null) navFinderPictures.setOnAction(e -> navFinderSub("Pictures"));
        if (navFinderMusic != null) navFinderMusic.setOnAction(e -> navFinderSub("Music"));
        if (navFinderVideos != null) navFinderVideos.setOnAction(e -> navFinderSub("Videos"));
    }

    private void navFinderSub(String name) {
        VirtualNode node = vfs.resolve("/Users/macos/" + name);
        if (node instanceof VirtualDirectory vd) {
            navigateFinderTo(vd);
        }
    }

    private void navigateFinderTo(VirtualDirectory dir) {
        if (dir == null || dir == vfs.getCurrentDirectory()) return;
        backStack.push(vfs.getCurrentDirectory());
        forwardStack.clear();
        vfs.setCurrentDirectory(dir);
        refreshFinder();
    }

    @FXML
    private void finderBack() {
        if (!backStack.isEmpty()) {
            forwardStack.push(vfs.getCurrentDirectory());
            VirtualDirectory prev = backStack.pop();
            vfs.setCurrentDirectory(prev);
            refreshFinder();
        }
    }

    @FXML
    private void finderForward() {
        if (!forwardStack.isEmpty()) {
            backStack.push(vfs.getCurrentDirectory());
            VirtualDirectory next = forwardStack.pop();
            vfs.setCurrentDirectory(next);
            refreshFinder();
        }
    }

    public void refreshFinder() {
        if (finderIconGrid == null) return;
        finderIconGrid.getChildren().clear();

        if (lblFinderPath != null) {
            lblFinderPath.setText(vfs.getCurrentPath());
        }

        VirtualDirectory current = vfs.getCurrentDirectory();
        List<VirtualNode> list = new ArrayList<>(current.getChildren());

        // Hide dotfiles like .Trash from Finder icon grid (macOS standard behavior)
        list.removeIf(node -> node.getName().startsWith("."));

        // Match reference image ordering in Home: Projects, Documents, Downloads, Pictures, README.md, OSLabX
        if ("/Users/macos".equals(vfs.getCurrentPath())) {
            List<String> order = List.of("Projects", "Documents", "Downloads", "Pictures", "README.md", "OSLabX");
            list.removeIf(node -> !order.contains(node.getName()));
            list.sort(Comparator.comparingInt(node -> order.indexOf(node.getName())));
        } else {
            list.sort((a, b) -> {
                if (a.isDirectory() != b.isDirectory()) {
                    return a.isDirectory() ? -1 : 1;
                }
                return a.getName().compareToIgnoreCase(b.getName());
            });
        }

        for (VirtualNode node : list) {
            VBox iconCard = buildFinderCard(node);
            finderIconGrid.getChildren().add(iconCard);
        }
    }

    private void filterFinder(String query) {
        if (query == null || query.isBlank()) {
            refreshFinder();
            return;
        }
        finderIconGrid.getChildren().clear();
        String q = query.trim().toLowerCase();
        for (VirtualNode node : vfs.getCurrentDirectory().getSortedChildren()) {
            if (node.getName().toLowerCase().contains(q)) {
                finderIconGrid.getChildren().add(buildFinderCard(node));
            }
        }
    }

    private VBox buildFinderCard(VirtualNode node) {
        VBox card = new VBox(4);
        card.setAlignment(Pos.CENTER);
        card.setPrefSize(84, 88);
        card.getStyleClass().add("mac-finder-icon-card");

        Node iconNode = createMacIcon(node);

        Label label = new Label(node.getName());
        label.getStyleClass().add("mac-finder-icon-label");
        label.setWrapText(true);
        label.setMaxWidth(78);
        label.setAlignment(Pos.CENTER);

        card.getChildren().addAll(iconNode, label);

        card.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) {
                if (node instanceof VirtualDirectory vd) {
                    navigateFinderTo(vd);
                } else if (node instanceof VirtualFile vf) {
                    openFilePreview(vf);
                }
            }
        });
        return card;
    }

    private Node createMacIcon(VirtualNode node) {
        StackPane pane = new StackPane();
        pane.setPrefSize(48, 48);
        pane.setMinSize(48, 48);
        pane.setMaxSize(48, 48);

        if (node.isDirectory()) {
            // macOS Monterey Big Blue Folder
            SVGPath folder = new SVGPath();
            folder.setContent("M10 4H4c-1.1 0-1.99.9-1.99 2L2 18c0 1.1.9 2 2 2h16c1.1 0 2-.9 2-2V8c0-1.1-.9-2-2-2h-8l-2-2z");
            folder.setFill(Color.web("#38bdf8"));
            folder.setScaleX(1.7);
            folder.setScaleY(1.7);
            pane.getChildren().add(folder);
        } else {
            String lower = node.getName().toLowerCase();
            if (lower.equals("oslabx")) {
                // Purple app badge matching reference screenshot
                StackPane badge = new StackPane();
                badge.setPrefSize(42, 42);
                badge.setStyle("-fx-background-color: #8b5cf6; -fx-background-radius: 10px; -fx-effect: dropshadow(gaussian, rgba(139, 92, 246, 0.45), 6, 0, 0, 2);");
                Label l = new Label("i");
                l.setStyle("-fx-text-fill: white; -fx-font-weight: 900; -fx-font-size: 24px; -fx-font-family: 'Times New Roman', serif; -fx-font-style: italic;");
                badge.getChildren().add(l);
                pane.getChildren().add(badge);
            } else if (lower.endsWith(".md")) {
                // White markdown document card with M ↓ matching reference screenshot
                StackPane docPane = new StackPane();
                docPane.setPrefSize(38, 44);
                docPane.setStyle("-fx-background-color: #f8fafc; -fx-background-radius: 6px; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.35), 6, 0, 0, 1);");
                VBox mBox = new VBox(0);
                mBox.setAlignment(Pos.CENTER);
                Label mLabel = new Label("M ↓");
                mLabel.setStyle("-fx-font-family: -apple-system, 'SF Pro Display', sans-serif; -fx-font-weight: 900; -fx-font-size: 13px; -fx-text-fill: #334155;");
                mBox.getChildren().add(mLabel);
                docPane.getChildren().add(mBox);
                pane.getChildren().add(docPane);
            } else if (lower.endsWith(".py") || lower.endsWith(".sh")) {
                SVGPath script = new SVGPath();
                script.setContent("M9.4 16.6L4.8 12l4.6-4.6L8 6l-6 6 6 6 1.4-1.4zm5.2 0l4.6-4.6-4.6-4.6L16 6l6 6-6 6-1.4-1.4z");
                script.setFill(Color.web("#4ade80"));
                script.setScaleX(1.4);
                script.setScaleY(1.4);
                pane.getChildren().add(script);
            } else {
                SVGPath file = new SVGPath();
                file.setContent("M14 2H6c-1.1 0-1.99.9-1.99 2L4 20c0 1.1.89 2 1.99 2H18c1.1 0 2-.9 2-2V8l-6-6zm-1 7V3.5L18.5 9H13z");
                file.setFill(Color.web("#cbd5e1"));
                file.setScaleX(1.5);
                file.setScaleY(1.5);
                pane.getChildren().add(file);
            }
        }
        return pane;
    }

    private void openFilePreview(VirtualFile file) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Quick Look — " + file.getName());
        alert.setHeaderText("Preview: " + file.getName() + " (" + file.getFormattedSize() + ")");
        TextArea ta = new TextArea(file.getContent());
        ta.setEditable(false);
        ta.setWrapText(true);
        ta.setPrefSize(420, 240);
        alert.getDialogPane().setContent(ta);
        alert.showAndWait();
    }

    // ─── Desktop Icon Click Actions ───

    @FXML
    public void openThisPc() {
        openFinder();
        navigateFinderTo(vfs.getRoot());
    }

    @FXML
    public void openProjects() {
        openFinder();
        VirtualNode p = vfs.resolve("/Users/macos/Projects");
        if (p instanceof VirtualDirectory vd) navigateFinderTo(vd);
    }

    @FXML
    public void openTrash() {
        openFinder();
        VirtualNode t = vfs.resolve("/Users/macos/.Trash");
        if (t instanceof VirtualDirectory vd) navigateFinderTo(vd);
    }

    // ──────────────────────────────────────────────────────────────────
    //  Terminal Simulator (Zsh)
    // ──────────────────────────────────────────────────────────────────

    private void setupTerminal() {
        termInput.setOnAction(e -> handleCommandSubmit());

        termInput.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.UP) {
                if (!commandHistory.isEmpty()) {
                    if (historyIndex == -1) historyIndex = commandHistory.size() - 1;
                    else if (historyIndex > 0) historyIndex--;
                    termInput.setText(commandHistory.get(historyIndex));
                    termInput.positionCaret(termInput.getText().length());
                }
                e.consume();
            } else if (e.getCode() == KeyCode.DOWN) {
                if (!commandHistory.isEmpty() && historyIndex != -1) {
                    if (historyIndex < commandHistory.size() - 1) {
                        historyIndex++;
                        termInput.setText(commandHistory.get(historyIndex));
                    } else {
                        historyIndex = -1;
                        termInput.clear();
                    }
                    termInput.positionCaret(termInput.getText().length());
                }
                e.consume();
            }
        });
    }

    private void handleCommandSubmit() {
        String input = termInput.getText().trim();
        termInput.clear();
        historyIndex = -1;

        if (input.isEmpty()) {
            appendCommandLine("", "");
            return;
        }

        commandHistory.add(input);
        MacOSInterpreter.CommandResult result = interpreter.execute(input);

        if (result.isClearScreen()) {
            termLinesContainer.getChildren().clear();
            termLinesContainer.getChildren().add(activePromptBox);
        } else {
            appendCommandLine(input, result.getOutput());
        }

        // Handle 'open' command in terminal
        if (result.getOpenTarget() != null) {
            handleTerminalOpenAction(result.getOpenTarget());
        }

        updateTerminalPrompt();
        scrollToBottom();
    }

    private void handleTerminalOpenAction(String target) {
        String lower = target.toLowerCase();
        if (lower.contains("finder")) openFinder();
        else if (lower.contains("monitor") || lower.contains("sysmon")) openSystemMonitor();
        else if (lower.contains("launchpad")) openLaunchpad();
        else if (lower.contains("notes")) openNotes();
        else if (lower.contains("calc")) openCalculator();
        else if (lower.contains("settings")) openSettings();
        else {
            VirtualNode node = vfs.resolve(target);
            if (node instanceof VirtualFile vf) openFilePreview(vf);
            else if (node instanceof VirtualDirectory vd) { openFinder(); navigateFinderTo(vd); }
        }
    }

    private void appendCommandLine(String command, String output) {
        termLinesContainer.getChildren().remove(activePromptBox);

        // Echo prompt + command matching reference
        Label cmdLine = new Label(lblPrompt.getText() + " " + command);
        cmdLine.getStyleClass().add("mac-term-command-echo");
        termLinesContainer.getChildren().add(cmdLine);

        // Command output
        if (output != null && !output.isEmpty()) {
            Label outLabel = new Label(output.stripTrailing());
            outLabel.getStyleClass().add("mac-term-output");
            outLabel.setWrapText(true);
            termLinesContainer.getChildren().add(outLabel);
        }

        Region gap = new Region();
        gap.setPrefHeight(6);
        termLinesContainer.getChildren().add(gap);

        termLinesContainer.getChildren().add(activePromptBox);
    }

    private void updateTerminalPrompt() {
        String path = vfs.getCurrentPath();
        String display;
        if (path.equals("/Users/macos")) {
            display = "~";
        } else if (path.startsWith("/Users/macos/")) {
            display = "~/" + path.substring("/Users/macos/".length());
        } else {
            display = path;
        }
        lblPrompt.setText("macos@OSLabX:" + display + "$");
    }

    private void scrollToBottom() {
        Platform.runLater(() -> {
            termScrollPane.setVvalue(1.0);
            termInput.requestFocus();
        });
    }

    // ──────────────────────────────────────────────────────────────────
    //  System Monitor Live Gauge Animation
    // ──────────────────────────────────────────────────────────────────

    private void setupSystemMonitor() {
        double[] initialSeed = {
            12, 16, 14, 22, 15, 18, 12, 26, 14, 20, 16, 28, 18, 15, 24, 13, 19, 27, 16, 22, 14, 25, 18, 13, 21, 15, 18, 14
        };
        System.arraycopy(initialSeed, 0, waveData, 0, Math.min(initialSeed.length, waveData.length));
        updateSparkline(14);

        monitorTimeline = new Timeline(new KeyFrame(Duration.millis(800), e -> {
            uptimeSeconds++;
            int h = uptimeSeconds / 3600;
            int m = (uptimeSeconds % 3600) / 60;
            int s = uptimeSeconds % 60;
            if (lblUptime != null) {
                lblUptime.setText(String.format("Uptime: %02d:%02d:%02d", h, m, s));
            }

            // Simulated organic fluctuations around reference values
            int cpu = 10 + (int)(Math.random() * 8);
            int mem = 46 + (int)(Math.random() * 5);
            int disk = 32;

            if (lblCpuVal != null) lblCpuVal.setText(cpu + "%");
            if (lblMemVal != null) lblMemVal.setText(mem + "%");
            if (lblDiskVal != null) lblDiskVal.setText(disk + "%");

            updateSparkline(cpu);
        }));
        monitorTimeline.setCycleCount(Animation.INDEFINITE);
        monitorTimeline.play();
    }

    private void updateSparkline(int newVal) {
        if (sysMonCanvas == null) return;
        GraphicsContext gc = sysMonCanvas.getGraphicsContext2D();
        double w = sysMonCanvas.getWidth();
        double h = sysMonCanvas.getHeight();

        // Shift wave data left
        System.arraycopy(waveData, 1, waveData, 0, waveData.length - 1);
        waveData[waveData.length - 1] = newVal;

        gc.clearRect(0, 0, w, h);

        // Draw smooth cyan wave line
        gc.setStroke(Color.web("#38bdf8"));
        gc.setLineWidth(2.0);

        double step = w / (waveData.length - 1);
        for (int i = 0; i < waveData.length - 1; i++) {
            double y1 = h - (waveData[i] / 50.0) * h;
            double y2 = h - (waveData[i + 1] / 50.0) * h;
            gc.strokeLine(i * step, y1, (i + 1) * step, y2);
        }
    }

    // ──────────────────────────────────────────────────────────────────
    //  Launchpad Setup
    // ──────────────────────────────────────────────────────────────────

    private void setupLaunchpad() {
        if (txtLaunchpadSearch != null) {
            txtLaunchpadSearch.textProperty().addListener((obs, old, q) -> {
                if (launchpadGrid == null) return;
                String query = q.trim().toLowerCase();
                for (Node node : launchpadGrid.getChildren()) {
                    if (node instanceof VBox card) {
                        boolean match = query.isEmpty() || card.getId().toLowerCase().contains(query);
                        card.setVisible(match);
                        card.setManaged(match);
                    }
                }
            });
        }
    }

    // ──────────────────────────────────────────────────────────────────
    //  Calculator Widget Implementation
    // ──────────────────────────────────────────────────────────────────

    private void setupCalculator() {
        if (lblCalcDisplay != null) {
            lblCalcDisplay.setText("0");
        }
    }

    @FXML
    private void handleCalcBtn(ActionEvent event) {
        if (!(event.getSource() instanceof Button btn)) return;
        String text = btn.getText();

        if (text.matches("[0-9]")) {
            if (calcStartNewNumber || lblCalcDisplay.getText().equals("0")) {
                lblCalcDisplay.setText(text);
                calcStartNewNumber = false;
            } else {
                lblCalcDisplay.setText(lblCalcDisplay.getText() + text);
            }
        } else if (text.equals(".")) {
            if (calcStartNewNumber) {
                lblCalcDisplay.setText("0.");
                calcStartNewNumber = false;
            } else if (!lblCalcDisplay.getText().contains(".")) {
                lblCalcDisplay.setText(lblCalcDisplay.getText() + ".");
            }
        } else if (text.equals("AC")) {
            lblCalcDisplay.setText("0");
            calcAccumulator = "0";
            calcOperation = "";
            calcStartNewNumber = true;
        } else if (text.equals("+/-")) {
            double v = Double.parseDouble(lblCalcDisplay.getText()) * -1;
            lblCalcDisplay.setText(formatCalc(v));
        } else if (text.equals("%")) {
            double v = Double.parseDouble(lblCalcDisplay.getText()) / 100.0;
            lblCalcDisplay.setText(formatCalc(v));
        } else if (text.equals("=")) {
            executeCalcOperation();
            calcOperation = "";
            calcStartNewNumber = true;
        } else {
            // Operator: +, -, ×, ÷
            executeCalcOperation();
            calcAccumulator = lblCalcDisplay.getText();
            calcOperation = text;
            calcStartNewNumber = true;
        }
    }

    private void executeCalcOperation() {
        if (calcOperation.isEmpty()) return;
        double a = Double.parseDouble(calcAccumulator);
        double b = Double.parseDouble(lblCalcDisplay.getText());
        double res = switch (calcOperation) {
            case "+" -> a + b;
            case "−", "-" -> a - b;
            case "×", "*" -> a * b;
            case "÷", "/" -> (b != 0 ? a / b : 0);
            default -> b;
        };
        lblCalcDisplay.setText(formatCalc(res));
    }

    private String formatCalc(double val) {
        if (val == (long) val) return String.format("%d", (long) val);
        return String.format("%.4f", val).replaceAll("0*$", "").replaceAll("\\.$", "");
    }

    // ──────────────────────────────────────────────────────────────────
    //  Cross-Environment Navigation
    // ──────────────────────────────────────────────────────────────────

    @FXML
    public void returnToHome() {
        switchScene("/com/oslabx/fxml/MainView.fxml");
    }

    @FXML
    public void switchToWindows() {
        switchScene("/com/oslabx/fxml/WindowsView.fxml");
    }

    @FXML
    public void switchToLinux() {
        switchScene("/com/oslabx/fxml/LinuxView.fxml");
    }

    private void switchScene(String fxml) {
        try {
            cleanupTimelines();
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxml));
            Parent root = loader.load();
            Object ctrl = loader.getController();
            if (ctrl instanceof MainController mc) mc.applyTheme(currentTheme.get());
            else if (ctrl instanceof WindowsController wc) wc.applyTheme(currentTheme.get());
            else if (ctrl instanceof LinuxController lc) lc.applyTheme(currentTheme.get());

            Scene scene = rootPane.getScene();
            if (scene != null) {
                scene.setRoot(root);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void cleanupTimelines() {
        if (clockTimeline != null) clockTimeline.stop();
        if (monitorTimeline != null) monitorTimeline.stop();
    }

    // ──────────────────────────────────────────────────────────────────
    //  Theme System
    // ──────────────────────────────────────────────────────────────────

    public void applyTheme(String theme) {
        currentTheme.set(theme);
        Scene scene = rootPane.getScene();
        if (scene != null) {
            scene.getStylesheets().removeIf(s -> s.contains("theme-"));
            if ("light".equals(theme)) {
                addSheet(scene, "/com/oslabx/css/theme-light.css");
            }
        }
    }

    private void addSheet(Scene scene, String path) {
        if (scene == null) return;
        URL u = getClass().getResource(path);
        if (u != null) scene.getStylesheets().add(u.toExternalForm());
    }

    @FXML
    public void showAboutDialog() {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("About OSLabX macOS");
        alert.setHeaderText("OSLabX — macOS Learning Environment");
        alert.setContentText("""
            OSLabX Desktop Edition 1.0.0
            Educational Operating System Simulator

            • macOS Desktop Environment
            • Zsh Terminal Interpreter
            • Finder File Manager
            • Simulated Hardware Telemetry
            """);
        alert.showAndWait();
    }
}
