package com.oslabx;

import com.oslabx.terminal.CommandInterpreter;
import com.oslabx.vfs.VirtualDirectory;
import com.oslabx.vfs.VirtualFile;
import com.oslabx.vfs.VirtualFileSystem;
import com.oslabx.vfs.VirtualNode;
import javafx.animation.FadeTransition;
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
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.IOException;
import java.net.URL;
import java.util.*;

/**
 * WindowsController — Controller for the simulated Windows Learning Environment.
 */
public class WindowsController implements Initializable {

    // ─── Top Nav FXML Injections ──────────────────────────────────────
    @FXML private StackPane rootPane;
    @FXML private ImageView bgImageView;
    @FXML private ImageView imgLogoEmblem;

    @FXML private Button tabWindows;
    @FXML private Button tabLinux;
    @FXML private Button tabMacOS;

    @FXML private ImageView iconNavWin;
    @FXML private ImageView iconNavLinux;
    @FXML private ImageView iconNavMac;

    @FXML private Button btnLight;
    @FXML private Button btnSystem;
    @FXML private Button btnDark;
    @FXML private Button btnBackHome;

    // ─── Sidebar FXML Injections ──────────────────────────────────────
    @FXML private ImageView imgSidebarWinLogo;
    @FXML private Button navTerminal;
    @FXML private Button navExplorer;
    @FXML private Button navGuide;
    @FXML private Button navPractice;
    @FXML private Button navMonitor;
    @FXML private Button navSettings;

    // ─── Terminal FXML Injections ─────────────────────────────────────
    @FXML private ScrollPane termScrollPane;
    @FXML private VBox termLinesContainer;
    @FXML private Label lblPrompt;
    @FXML private TextField termInput;
    @FXML private HBox activePromptBox;
    @FXML private Button btnRunExample;
    @FXML private MenuButton btnExampleMenu;

    // ─── File Explorer FXML Injections ────────────────────────────────
    @FXML private Button btnNavBack;
    @FXML private Button btnNavForward;
    @FXML private Button btnNavUp;
    @FXML private HBox breadcrumbBox;
    @FXML private Button btnNewItem;
    @FXML private VBox fileRowsContainer;

    // ─── Workspace Window Frames ──────────────────────────────────────
    @FXML private VBox terminalWindowFrame;
    @FXML private VBox explorerWindowFrame;
    @FXML private VBox emptyWorkspacePane;

    private boolean isTerminalOpen = true;
    private boolean isExplorerOpen = true;

    // ─── Ask AI FXML Injections ───────────────────────────────────────
    @FXML private HBox askAiPanel;
    @FXML private VBox aiChatDrawer;
    @FXML private TextField chatInput;
    @FXML private ImageView imgAiRobot;
    @FXML private Button btnAiChat;

    // ─── Core State ───────────────────────────────────────────────────
    private final VirtualFileSystem vfs = new VirtualFileSystem();
    private CommandInterpreter interpreter;

    private final List<String> commandHistory = new ArrayList<>();
    private int historyIndex = -1;

    private final Deque<VirtualDirectory> backStack = new ArrayDeque<>();
    private final Deque<VirtualDirectory> forwardStack = new ArrayDeque<>();
    private VirtualNode selectedNode = null;

    private final StringProperty currentTheme = new SimpleStringProperty("system");
    private boolean aiPanelOpen = false;

    private int exampleCommandIndex = 0;
    private final String[] exampleCommands = {
        "dir",
        "type notes.txt",
        "mkdir simulation_lab",
        "echo Hello from OSLabX! > welcome.txt",
        "tree",
        "ver",
        "help"
    };

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        this.interpreter = new CommandInterpreter(vfs);

        loadAssets();
        setupThemeButtons();
        setupTerminal();
        setupFileExplorer();

        // Listen for VFS changes to auto-update Explorer & Terminal
        vfs.addChangeListener(() -> Platform.runLater(() -> {
            refreshExplorer();
            updateTerminalPrompt();
        }));

        // Render initial filesystem state
        refreshExplorer();
        updateTerminalPrompt();
        updateWorkspaceLayout();

        // Scene-level bindings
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
        // Official Windows Bloom background
        safeLoad(bgImageView, "/com/oslabx/images/bg_windows_bloom.jpg");

        // Official OSLabX Emblem
        safeLoad(imgLogoEmblem, "/com/oslabx/images/logo_emblem.png");

        // Top Nav Icons
        safeLoad(iconNavWin, "/com/oslabx/images/icon_windows.png");
        safeLoad(iconNavLinux, "/com/oslabx/images/icon_tux.png");
        safeLoad(iconNavMac, "/com/oslabx/images/icon_apple.png");

        // Sidebar Windows Logo
        safeLoad(imgSidebarWinLogo, "/com/oslabx/images/icon_windows.png");

        // AI Mascot
        safeLoad(imgAiRobot, "/com/oslabx/images/ai_robot_clean.png");
    }

    private void safeLoad(ImageView iv, String path) {
        if (iv == null) return;
        try (var stream = getClass().getResourceAsStream(path)) {
            if (stream != null) {
                iv.setImage(new Image(stream));
            }
        } catch (Exception e) {
            System.out.println("[OSLabX Windows] Asset load error (" + path + "): " + e.getMessage());
        }
    }

    // ──────────────────────────────────────────────────────────────────
    //  Terminal Simulator Implementation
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
        CommandInterpreter.CommandResult result = interpreter.execute(input);

        if (result.isClearScreen()) {
            // Keep only active prompt
            termLinesContainer.getChildren().clear();
            termLinesContainer.getChildren().add(activePromptBox);
        } else {
            appendCommandLine(input, result.getOutput());
        }

        updateTerminalPrompt();
        scrollToBottom();
    }

    private void appendCommandLine(String command, String output) {
        // Remove prompt line temporarily
        termLinesContainer.getChildren().remove(activePromptBox);

        // Add user command line
        Label cmdLine = new Label(lblPrompt.getText() + " " + command);
        cmdLine.getStyleClass().add("win-term-command-echo");
        termLinesContainer.getChildren().add(cmdLine);

        // Add command output
        if (output != null && !output.isEmpty()) {
            Label outLabel = new Label(output.stripTrailing());
            outLabel.getStyleClass().add("win-term-text");
            outLabel.setWrapText(true);
            termLinesContainer.getChildren().add(outLabel);
        }

        // Add empty separator
        Region gap = new Region();
        gap.setPrefHeight(6);
        termLinesContainer.getChildren().add(gap);

        // Re-add active prompt line at the bottom
        termLinesContainer.getChildren().add(activePromptBox);
    }

    private void updateTerminalPrompt() {
        lblPrompt.setText(vfs.getCurrentPath() + ">");
    }

    private void scrollToBottom() {
        Platform.runLater(() -> {
            termScrollPane.setVvalue(1.0);
            termInput.requestFocus();
        });
    }

    @FXML
    private void runExampleCommand() {
        String cmd = exampleCommands[exampleCommandIndex % exampleCommands.length];
        exampleCommandIndex++;
        executePresetCommand(cmd);
    }

    @FXML
    private void runCommandFromMenu(ActionEvent event) {
        if (event.getSource() instanceof MenuItem mi) {
            String text = mi.getText();
            String cmd = text.split("\\s+")[0];
            if (text.contains("notes.txt")) cmd = "type notes.txt";
            if (text.contains("demo_project")) cmd = "mkdir demo_project";
            executePresetCommand(cmd);
        }
    }

    private void executePresetCommand(String cmd) {
        termInput.setText(cmd);
        handleCommandSubmit();
    }

    // ──────────────────────────────────────────────────────────────────
    //  File Explorer Simulator Implementation
    // ──────────────────────────────────────────────────────────────────

    private void setupFileExplorer() {
        // Click container to deselect
        fileRowsContainer.setOnMouseClicked(e -> {
            if (e.getTarget() == fileRowsContainer) {
                selectNode(null, null);
            }
        });
    }

    public void refreshExplorer() {
        fileRowsContainer.getChildren().clear();
        updateBreadcrumbs();

        VirtualDirectory current = vfs.getCurrentDirectory();
        List<VirtualNode> children = current.getSortedChildren();

        if (children.isEmpty()) {
            Label emptyLbl = new Label("This folder is empty.");
            emptyLbl.getStyleClass().add("win-empty-folder-label");
            fileRowsContainer.getChildren().add(emptyLbl);
            return;
        }

        for (VirtualNode node : children) {
            HBox row = new HBox(12);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("win-file-row");
            row.setPrefHeight(28);
            row.setPadding(new Insets(2, 8, 2, 8));

            // Vector Icon + Name
            Node iconNode = createFileIcon(node);

            Label nameLbl = new Label(node.getName());
            nameLbl.getStyleClass().add("win-file-name");
            nameLbl.setMinWidth(70);
            HBox.setHgrow(nameLbl, Priority.ALWAYS);

            // Type
            Label typeLbl = new Label(node.getTypeName());
            typeLbl.getStyleClass().add("win-file-type");
            typeLbl.setPrefWidth(90);
            typeLbl.setMinWidth(90);

            // Date
            Label dateLbl = new Label(node.getFormattedDate());
            dateLbl.getStyleClass().add("win-file-date");
            dateLbl.setPrefWidth(110);
            dateLbl.setMinWidth(110);

            row.getChildren().addAll(iconNode, nameLbl, typeLbl, dateLbl);

            // Single click = select
            row.setOnMouseClicked(e -> {
                if (e.getClickCount() == 1) {
                    selectNode(node, row);
                } else if (e.getClickCount() == 2) {
                    if (node instanceof VirtualDirectory subDir) {
                        navigateTo(subDir);
                    } else if (node instanceof VirtualFile file) {
                        openFilePreview(file);
                    }
                }
            });

            fileRowsContainer.getChildren().add(row);
        }
    }

    private void selectNode(VirtualNode node, HBox row) {
        this.selectedNode = node;
        for (Node child : fileRowsContainer.getChildren()) {
            child.getStyleClass().remove("win-file-row-selected");
        }
        if (row != null) {
            row.getStyleClass().add("win-file-row-selected");
        }
    }

    public VirtualNode getSelectedNode() {
        return selectedNode;
    }

    private void navigateTo(VirtualDirectory dir) {
        if (dir == null || dir == vfs.getCurrentDirectory()) return;
        backStack.push(vfs.getCurrentDirectory());
        forwardStack.clear();
        vfs.setCurrentDirectory(dir);
    }

    private void updateBreadcrumbs() {
        breadcrumbBox.getChildren().clear();
        String path = vfs.getCurrentPath();
        String[] parts = path.split("\\\\+");

        for (int i = 0; i < parts.length; i++) {
            String part = parts[i];
            if (part.isEmpty()) continue;

            Label partLbl = new Label(part.equals("C:") ? "C:\\" : part);
            partLbl.getStyleClass().add("win-breadcrumb-item");

            // Build target path for clicking on breadcrumb segment
            StringBuilder targetPath = new StringBuilder("C:\\");
            for (int j = 1; j <= i; j++) {
                targetPath.append(parts[j]).append("\\");
            }
            String pStr = targetPath.toString();

            partLbl.setOnMouseClicked(e -> {
                VirtualNode target = vfs.resolve(pStr);
                if (target instanceof VirtualDirectory vd) {
                    navigateTo(vd);
                }
            });

            if (i == parts.length - 1) {
                partLbl.getStyleClass().add("win-breadcrumb-active");
            }

            breadcrumbBox.getChildren().add(partLbl);

            Label sepLbl = new Label(">");
            sepLbl.getStyleClass().add("win-breadcrumb-sep");
            breadcrumbBox.getChildren().add(sepLbl);
        }
    }

    private Node createFileIcon(VirtualNode node) {
        StackPane box = new StackPane();
        box.setPrefSize(18, 18);
        box.setMinSize(18, 18);
        box.setMaxSize(18, 18);
        box.setAlignment(Pos.CENTER);

        SVGPath svg = new SVGPath();
        if (node.isDirectory()) {
            // Folder icon
            svg.setContent("M10 4H4c-1.1 0-1.99.9-1.99 2L2 18c0 1.1.9 2 2 2h16c1.1 0 2-.9 2-2V8c0-1.1-.9-2-2-2h-8l-2-2z");
            svg.setFill(Color.web("#f59e0b"));
            svg.setScaleX(0.68);
            svg.setScaleY(0.68);
        } else {
            String lower = node.getName().toLowerCase();
            if (lower.endsWith(".py")) {
                // Python / Code script icon
                svg.setContent("M9.4 16.6L4.8 12l4.6-4.6L8 6l-6 6 6 6 1.4-1.4zm5.2 0l4.6-4.6-4.6-4.6L16 6l6 6-6 6-1.4-1.4z");
                svg.setFill(Color.web("#38bdf8"));
                svg.setScaleX(0.65);
                svg.setScaleY(0.65);
            } else {
                // Text document icon
                svg.setContent("M14 2H6c-1.1 0-1.99.9-1.99 2L4 20c0 1.1.89 2 1.99 2H18c1.1 0 2-.9 2-2V8l-6-6zm2 16H8v-2h8v2zm0-4H8v-2h8v2zm-3-5V3.5L18.5 9H13z");
                svg.setFill(Color.web("#93c5fd"));
                svg.setScaleX(0.65);
                svg.setScaleY(0.65);
            }
        }
        box.getChildren().add(svg);
        return box;
    }

    private void openFilePreview(VirtualFile file) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("File Preview — " + file.getName());
        alert.setHeaderText("File: " + file.getAbsolutePath());
        TextArea ta = new TextArea(file.getContent());
        ta.setEditable(false);
        ta.setWrapText(true);
        ta.setPrefSize(420, 240);
        alert.getDialogPane().setContent(ta);
        alert.showAndWait();
    }

    // ─── Explorer Navigation Buttons ──────────────────────────────────

    @FXML
    private void explorerBack() {
        if (!backStack.isEmpty()) {
            forwardStack.push(vfs.getCurrentDirectory());
            VirtualDirectory prev = backStack.pop();
            vfs.setCurrentDirectory(prev);
        }
    }

    @FXML
    private void explorerForward() {
        if (!forwardStack.isEmpty()) {
            backStack.push(vfs.getCurrentDirectory());
            VirtualDirectory next = forwardStack.pop();
            vfs.setCurrentDirectory(next);
        }
    }

    @FXML
    private void explorerUp() {
        VirtualDirectory parent = vfs.getCurrentDirectory().getParent();
        if (parent != null) {
            navigateTo(parent);
        }
    }

    @FXML
    private void breadcrumbClick(MouseEvent event) {
        // Handled dynamically in updateBreadcrumbs()
    }

    @FXML
    private void createNewItem() {
        TextInputDialog dialog = new TextInputDialog("NewFolder");
        dialog.setTitle("New Virtual Folder");
        dialog.setHeaderText("Create a new simulated folder in " + vfs.getCurrentPath());
        dialog.setContentText("Folder Name:");
        dialog.showAndWait().ifPresent(name -> {
            if (!name.isBlank()) {
                boolean ok = vfs.createDirectory(name.trim());
                if (!ok) {
                    Alert err = new Alert(Alert.AlertType.ERROR, "Folder already exists or invalid name.", ButtonType.OK);
                    err.showAndWait();
                }
            }
        });
    }

    // ─── Quick Access Links ───────────────────────────────────────────

    @FXML
    private void quickNavHome() {
        VirtualNode home = vfs.resolve("C:\\OSLabX\\Windows");
        if (home instanceof VirtualDirectory vd) navigateTo(vd);
    }

    @FXML
    private void quickNavDesktop() {
        VirtualNode node = vfs.resolve("C:\\OSLabX\\Windows\\projects");
        if (node instanceof VirtualDirectory vd) navigateTo(vd);
    }

    @FXML
    private void quickNavDocs() {
        VirtualNode node = vfs.resolve("C:\\OSLabX\\Windows\\documents");
        if (node instanceof VirtualDirectory vd) navigateTo(vd);
    }

    @FXML
    private void quickNavDownloads() {
        VirtualNode node = vfs.resolve("C:\\OSLabX\\Windows\\samples");
        if (node instanceof VirtualDirectory vd) navigateTo(vd);
    }

    @FXML
    private void quickNavOSLabX() {
        VirtualNode node = vfs.resolve("C:\\OSLabX");
        if (node instanceof VirtualDirectory vd) navigateTo(vd);
    }

    @FXML
    private void quickNavPC() {
        navigateTo(vfs.getRoot());
    }

    // ──────────────────────────────────────────────────────────────────
    //  Sidebar Navigation Modals & Dialogs
    // ──────────────────────────────────────────────────────────────────

    @FXML
    private void showCommandGuide() {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Windows Command Guide — OSLabX");
        alert.setHeaderText("Essential Windows Command Prompt (CMD) Syntax");
        String guide = """
            COMMAND GUIDE & PRACTICAL SYNTAX:

            1. DIR
               dir                 : List contents of current folder
               dir /w              : Wide list format
               dir documents       : List contents of subfolder

            2. CD (Change Directory)
               cd documents        : Navigate into subfolder
               cd ..               : Move up to parent folder
               cd \\               : Return to root C:\\ drive

            3. MKDIR / MD (Make Directory)
               mkdir project_alpha : Create new directory

            4. TYPE (View File)
               type notes.txt      : Read text file contents

            5. ECHO & REDIRECTION
               echo Hello World    : Print text
               echo Data > file.txt: Write text into file

            6. COPY & MOVE
               copy a.txt b.txt    : Duplicate file
               move file.txt docs  : Move file to another directory

            7. DEL (Delete)
               del temp.txt        : Remove virtual file

            8. CLS
               cls                 : Clear screen buffer
            """;
        TextArea ta = new TextArea(guide);
        ta.setEditable(false);
        ta.setPrefSize(480, 320);
        alert.getDialogPane().setContent(ta);
        alert.showAndWait();
    }

    @FXML
    private void showPracticeModal() {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Windows Lab Practice Exercises");
        alert.setHeaderText("Hands-on Educational Lab Tasks");
        String practice = """
            LAB TASKS TO PRACTICE:

            Task 1: Inspect the environment
              - Type 'dir' to see current files and folders.
              - Identify 'notes.txt' and read it using 'type notes.txt'.

            Task 2: Navigate and create directories
              - Create a new directory: 'mkdir my_experiment'
              - Notice it appears instantly in File Explorer!
              - Navigate inside: 'cd my_experiment'

            Task 3: Create and copy files
              - Write a message: 'echo Lab session complete > result.txt'
              - Inspect File Explorer to see your new file.
              - Move back: 'cd ..'
            """;
        TextArea ta = new TextArea(practice);
        ta.setEditable(false);
        ta.setPrefSize(480, 280);
        alert.getDialogPane().setContent(ta);
        alert.showAndWait();
    }

    @FXML
    private void showSystemMonitor() {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("System Monitor (Simulated)");
        alert.setHeaderText("Simulated Windows Hardware & Process Telemetry");
        String monitor = """
            SIMULATED SYSTEM TELEMETRY:
            ------------------------------------
            OS Kernel   : Windows NT 10.0.22631
            CPU Usage   : 14% (Simulated 8 Cores @ 3.6 GHz)
            Memory      : 4.2 GB / 16.0 GB (26% Active)
            Virtual Disk: 42.1 GB Free of 64.0 GB
            Active Tasks: cmd.exe, explorer.exe, oslabx.core
            """;
        TextArea ta = new TextArea(monitor);
        ta.setEditable(false);
        ta.setPrefSize(420, 200);
        alert.getDialogPane().setContent(ta);
        alert.showAndWait();
    }

    @FXML
    private void showSettings() {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Windows Environment Settings");
        alert.setHeaderText("Simulator Configuration");
        alert.setContentText("Virtual Sandbox: Active\nHost Filesystem Access: Disabled (Safe Educational Mode)\nEncoding: UTF-8\nCommand History: Enabled");
        alert.showAndWait();
    }

    // ──────────────────────────────────────────────────────────────────
    //  Independent Panel Controls (Terminal & File Explorer)
    // ──────────────────────────────────────────────────────────────────

    @FXML
    public void toggleTerminal() {
        isTerminalOpen = !isTerminalOpen;
        updateWorkspaceLayout();
        if (isTerminalOpen && termInput != null) {
            Platform.runLater(termInput::requestFocus);
        }
    }

    @FXML
    public void openTerminal() {
        isTerminalOpen = true;
        updateWorkspaceLayout();
        if (termInput != null) {
            Platform.runLater(termInput::requestFocus);
        }
    }

    @FXML
    public void closeTerminal() {
        isTerminalOpen = false;
        updateWorkspaceLayout();
    }

    @FXML
    public void maximizeTerminal() {
        if (isExplorerOpen) {
            isExplorerOpen = false;
        } else {
            isExplorerOpen = true;
        }
        updateWorkspaceLayout();
    }

    @FXML
    public void toggleExplorer() {
        isExplorerOpen = !isExplorerOpen;
        updateWorkspaceLayout();
        if (isExplorerOpen) {
            refreshExplorer();
        }
    }

    @FXML
    public void openExplorer() {
        isExplorerOpen = true;
        updateWorkspaceLayout();
        refreshExplorer();
    }

    @FXML
    public void closeExplorer() {
        isExplorerOpen = false;
        updateWorkspaceLayout();
    }

    @FXML
    public void maximizeExplorer() {
        if (isTerminalOpen) {
            isTerminalOpen = false;
        } else {
            isTerminalOpen = true;
        }
        updateWorkspaceLayout();
    }

    private void updateWorkspaceLayout() {
        if (terminalWindowFrame != null) {
            terminalWindowFrame.setVisible(isTerminalOpen);
            terminalWindowFrame.setManaged(isTerminalOpen);
        }
        if (explorerWindowFrame != null) {
            explorerWindowFrame.setVisible(isExplorerOpen);
            explorerWindowFrame.setManaged(isExplorerOpen);
        }

        boolean bothClosed = !isTerminalOpen && !isExplorerOpen;
        if (emptyWorkspacePane != null) {
            emptyWorkspacePane.setVisible(bothClosed);
            emptyWorkspacePane.setManaged(bothClosed);
        }

        if (navTerminal != null) {
            navTerminal.getStyleClass().remove("win-nav-item-active");
            if (isTerminalOpen) {
                navTerminal.getStyleClass().add("win-nav-item-active");
            }
        }
        if (navExplorer != null) {
            navExplorer.getStyleClass().remove("win-nav-item-active");
            if (isExplorerOpen) {
                navExplorer.getStyleClass().add("win-nav-item-active");
            }
        }
    }

    // ──────────────────────────────────────────────────────────────────
    //  Top Navigation Actions
    // ──────────────────────────────────────────────────────────────────

    @FXML
    private void returnToHome() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/oslabx/fxml/MainView.fxml"));
            Parent root = loader.load();
            MainController ctrl = loader.getController();
            if (ctrl != null) {
                ctrl.applyTheme(currentTheme.get());
            }
            Scene scene = rootPane.getScene();
            if (scene != null) {
                scene.setRoot(root);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void switchToLinux() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/oslabx/fxml/LinuxView.fxml"));
            Parent root = loader.load();
            LinuxController ctrl = loader.getController();
            if (ctrl != null) {
                ctrl.applyTheme(currentTheme.get());
            }
            Scene scene = rootPane.getScene();
            if (scene != null) {
                scene.setRoot(root);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void switchToMacOS() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/oslabx/fxml/MacOSDesktopView.fxml"));
            Parent root = loader.load();
            MacOSDesktopController ctrl = loader.getController();
            if (ctrl != null) {
                ctrl.applyTheme(currentTheme.get());
            }
            Scene scene = rootPane.getScene();
            if (scene != null) {
                scene.setRoot(root);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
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
        System.out.println("[OSLabX Windows AI Query] " + query);
        chatInput.clear();
    }
}
