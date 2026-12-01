package com.oslabx;

import com.oslabx.terminal.BashInterpreter;
import com.oslabx.vfs.LinuxFileSystem;
import com.oslabx.vfs.VirtualDirectory;
import com.oslabx.vfs.VirtualFile;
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
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.util.Duration;

import java.io.IOException;
import java.net.URL;
import java.util.*;

/**
 * LinuxController — Controller for the simulated Linux Learning Environment.
 * Features dark Kali/dragon aesthetics, Bash command interpreter, synchronized VFS,
 * independent window controls, and theme continuity.
 */
public class LinuxController implements Initializable {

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
    @FXML private ImageView imgSidebarTuxLogo;
    @FXML private Button navHome;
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
    private final LinuxFileSystem vfs = new LinuxFileSystem();
    private BashInterpreter interpreter;

    private final List<String> commandHistory = new ArrayList<>();
    private int historyIndex = -1;

    private final Deque<VirtualDirectory> backStack = new ArrayDeque<>();
    private final Deque<VirtualDirectory> forwardStack = new ArrayDeque<>();
    private VirtualNode selectedNode = null;

    private final StringProperty currentTheme = new SimpleStringProperty("system");
    private boolean aiPanelOpen = false;

    private int exampleCommandIndex = 0;
    private final String[] exampleCommands = {
        "ls -l",
        "cat notes.txt",
        "mkdir demo_lab",
        "echo 'Hello from OSLabX Linux!' > welcome.txt",
        "tree",
        "uname -a",
        "pwd",
        "help"
    };

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        this.interpreter = new BashInterpreter(vfs);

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
        // Linux Dragon Wallpaper
        safeLoad(bgImageView, "/com/oslabx/images/bg_linux_dragon.jpg");

        // Official OSLabX Emblem
        safeLoad(imgLogoEmblem, "/com/oslabx/images/logo_emblem.png");

        // Top Nav Icons
        safeLoad(iconNavWin, "/com/oslabx/images/icon_windows.png");
        safeLoad(iconNavLinux, "/com/oslabx/images/icon_tux.png");
        safeLoad(iconNavMac, "/com/oslabx/images/icon_apple.png");

        // Sidebar Tux Icon
        safeLoad(imgSidebarTuxLogo, "/com/oslabx/images/icon_tux.png");

        // AI Mascot
        safeLoad(imgAiRobot, "/com/oslabx/images/ai_robot_clean.png");
    }

    private void safeLoad(ImageView iv, String path) {
        if (iv == null) return;
        try (var stream = getClass().getResourceAsStream(path)) {
            if (stream != null) {
                iv.setImage(new Image(stream));
            } else {
                System.out.println("[OSLabX Linux] Resource not found: " + path);
            }
        } catch (Exception e) {
            System.out.println("[OSLabX Linux] Asset load error (" + path + "): " + e.getMessage());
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
        BashInterpreter.CommandResult result = interpreter.execute(input);

        if (result.isClearScreen()) {
            termLinesContainer.getChildren().clear();
            termLinesContainer.getChildren().add(activePromptBox);
        } else {
            appendCommandLine(input, result.getOutput());
        }

        updateTerminalPrompt();
        scrollToBottom();
    }

    private void appendCommandLine(String command, String output) {
        termLinesContainer.getChildren().remove(activePromptBox);

        // Echo prompt + command
        Label cmdLine = new Label(lblPrompt.getText() + " " + command);
        cmdLine.getStyleClass().add("linux-term-command-echo");
        termLinesContainer.getChildren().add(cmdLine);

        // Output
        if (output != null && !output.isEmpty()) {
            Label outLabel = new Label(output.stripTrailing());
            outLabel.getStyleClass().add("linux-term-text");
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
        String displayPath;
        if (path.equals("/home/student") || path.equals("/home/student/oslabx")) {
            displayPath = "~";
        } else if (path.startsWith("/home/student/")) {
            displayPath = "~" + path.substring("/home/student".length());
        } else {
            displayPath = path;
        }
        lblPrompt.setText("student@oslabx:" + displayPath + "$");
    }

    private void scrollToBottom() {
        Platform.runLater(() -> {
            termScrollPane.setVvalue(1.0);
            termInput.requestFocus();
        });
    }

    @FXML
    private void clearTerminal() {
        termLinesContainer.getChildren().clear();
        termLinesContainer.getChildren().add(activePromptBox);
        updateTerminalPrompt();
        scrollToBottom();
    }

    @FXML
    private void copyTerminal() {
        StringBuilder sb = new StringBuilder();
        for (Node n : termLinesContainer.getChildren()) {
            if (n instanceof Label l) {
                sb.append(l.getText()).append("\n");
            }
        }
        Clipboard clipboard = Clipboard.getSystemClipboard();
        ClipboardContent content = new ClipboardContent();
        content.putString(sb.toString());
        clipboard.setContent(content);
    }

    @FXML
    private void pasteTerminal() {
        Clipboard clipboard = Clipboard.getSystemClipboard();
        if (clipboard.hasString()) {
            termInput.setText(termInput.getText() + clipboard.getString());
            termInput.positionCaret(termInput.getText().length());
        }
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
            if (text.contains("notes.txt")) cmd = "cat notes.txt";
            if (text.contains("demo_lab")) cmd = "mkdir demo_lab";
            if (text.contains("uname")) cmd = "uname -a";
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
            Label emptyLbl = new Label("This directory is empty.");
            emptyLbl.getStyleClass().add("linux-empty-folder-label");
            fileRowsContainer.getChildren().add(emptyLbl);
            return;
        }

        for (VirtualNode node : children) {
            HBox row = new HBox(8);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("linux-file-row");
            row.setPrefHeight(28);
            row.setPadding(new Insets(2, 6, 2, 6));

            Node iconNode = createFileIcon(node);

            Label nameLbl = new Label(node.getName());
            nameLbl.getStyleClass().add("linux-file-name");
            nameLbl.setMinWidth(80);
            HBox.setHgrow(nameLbl, Priority.ALWAYS);

            Label typeLbl = new Label(node.getTypeName());
            typeLbl.getStyleClass().add("linux-file-type");
            typeLbl.setPrefWidth(85);
            typeLbl.setMinWidth(85);

            String sizeStr = node.isDirectory() ? "-" : "1 KB";
            Label sizeLbl = new Label(sizeStr);
            sizeLbl.getStyleClass().add("linux-file-size");
            sizeLbl.setPrefWidth(45);
            sizeLbl.setMinWidth(45);

            Label dateLbl = new Label(node.getFormattedDate());
            dateLbl.getStyleClass().add("linux-file-date");
            dateLbl.setPrefWidth(125);
            dateLbl.setMinWidth(125);

            row.getChildren().addAll(iconNode, nameLbl, typeLbl, sizeLbl, dateLbl);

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
            child.getStyleClass().remove("linux-file-row-selected");
        }
        if (row != null) {
            row.getStyleClass().add("linux-file-row-selected");
        }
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
        String[] parts = path.split("/+");

        // Root segment
        Label rootLbl = new Label("/");
        rootLbl.getStyleClass().add("linux-breadcrumb-item");
        rootLbl.setOnMouseClicked(e -> navigateTo(vfs.getRoot()));
        breadcrumbBox.getChildren().add(rootLbl);

        StringBuilder targetPath = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            String part = parts[i];
            if (part.isEmpty()) continue;

            Label sepLbl = new Label(">");
            sepLbl.getStyleClass().add("linux-breadcrumb-sep");
            breadcrumbBox.getChildren().add(sepLbl);

            targetPath.append("/").append(part);
            String pStr = targetPath.toString();

            Label partLbl = new Label(part);
            partLbl.getStyleClass().add("linux-breadcrumb-item");
            if (i == parts.length - 1) {
                partLbl.getStyleClass().add("linux-breadcrumb-active");
            }
            partLbl.setOnMouseClicked(e -> {
                VirtualNode target = vfs.resolve(pStr);
                if (target instanceof VirtualDirectory vd) {
                    navigateTo(vd);
                }
            });
            breadcrumbBox.getChildren().add(partLbl);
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
            svg.setContent("M10 4H4c-1.1 0-1.99.9-1.99 2L2 18c0 1.1.9 2 2 2h16c1.1 0 2-.9 2-2V8c0-1.1-.9-2-2-2h-8l-2-2z");
            svg.setFill(Color.web("#e11d48"));
            svg.setScaleX(0.68);
            svg.setScaleY(0.68);
        } else {
            String lower = node.getName().toLowerCase();
            if (lower.endsWith(".sh")) {
                svg.setContent("M9.4 16.6L4.8 12l4.6-4.6L8 6l-6 6 6 6 1.4-1.4zm5.2 0l4.6-4.6-4.6-4.6L16 6l6 6-6 6-1.4-1.4z");
                svg.setFill(Color.web("#22c55e"));
                svg.setScaleX(0.65);
                svg.setScaleY(0.65);
            } else if (lower.endsWith(".csv")) {
                svg.setContent("M19 3H5c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h14c1.1 0 2-.9 2-2V5c0-1.1-.9-2-2-2zm-2 10h-4v4h-2v-4H7v-2h4V7h2v4h4v2z");
                svg.setFill(Color.web("#10b981"));
                svg.setScaleX(0.65);
                svg.setScaleY(0.65);
            } else {
                svg.setContent("M14 2H6c-1.1 0-1.99.9-1.99 2L4 20c0 1.1.89 2 1.99 2H18c1.1 0 2-.9 2-2V8l-6-6zm2 16H8v-2h8v2zm0-4H8v-2h8v2zm-3-5V3.5L18.5 9H13z");
                svg.setFill(Color.web("#fda4af"));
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
        alert.setHeaderText("File: " + vfs.getUnixPath(file));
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
    private void createNewItem() {
        TextInputDialog dialog = new TextInputDialog("new_folder");
        dialog.setTitle("New Virtual Directory");
        dialog.setHeaderText("Create a new simulated folder in " + vfs.getCurrentPath());
        dialog.setContentText("Directory Name:");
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
        navigateTo(vfs.getHomeDirectory());
    }

    @FXML
    private void quickNavDesktop() {
        VirtualNode node = vfs.resolve("/home/student/oslabx/projects");
        if (node instanceof VirtualDirectory vd) navigateTo(vd);
    }

    @FXML
    private void quickNavDocs() {
        VirtualNode node = vfs.resolve("/home/student/oslabx/documents");
        if (node instanceof VirtualDirectory vd) navigateTo(vd);
    }

    @FXML
    private void quickNavDownloads() {
        VirtualNode node = vfs.resolve("/home/student/oslabx/samples");
        if (node instanceof VirtualDirectory vd) navigateTo(vd);
    }

    @FXML
    private void quickNavPictures() {
        quickNavHome();
    }

    @FXML
    private void quickNavVideos() {
        quickNavHome();
    }

    @FXML
    private void quickNavOSLabX() {
        navigateTo(vfs.getHomeDirectory());
    }

    @FXML
    private void quickNavRoot() {
        navigateTo(vfs.getRoot());
    }

    @FXML
    private void quickNavTrash() {
        VirtualNode node = vfs.resolve("/tmp");
        if (node instanceof VirtualDirectory vd) navigateTo(vd);
    }

    // ──────────────────────────────────────────────────────────────────
    //  Sidebar Navigation Modals & Dialogs
    // ──────────────────────────────────────────────────────────────────

    @FXML
    private void navToHome() {
        returnToHome();
    }

    @FXML
    private void showCommandGuide() {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Linux Command Guide — OSLabX");
        alert.setHeaderText("Essential Linux / Bash Shell Syntax");
        String guide = """
            LINUX / BASH COMMAND REFERENCE:

            1. FILE & DIRECTORY NAVIGATION
               pwd                 : Print working directory
               ls                  : List files and folders
               ls -l               : Detailed list with permissions & sizes
               cd <dir>            : Navigate into directory
               cd ..               : Move up to parent directory
               cd ~                : Return to home (/home/student/oslabx)

            2. FILE MANAGEMENT
               mkdir <name>        : Create new directory
               touch <file>        : Create empty file or update timestamp
               cat <file>          : View contents of text file
               cp <src> <dst>      : Copy file to destination
               mv <src> <dst>      : Move or rename file
               rm <file>           : Remove file
               rm -r <dir>         : Remove directory recursively

            3. OUTPUT & REDIRECTION
               echo "Text"         : Print text to terminal
               echo "Data" > file  : Overwrite file with text
               echo "More" >> file : Append text to file

            4. SYSTEM TELEMETRY
               uname -a            : View kernel and architecture
               whoami              : View active user account
               hostname            : View network machine name
               date                : View current system date/time
               clear               : Clear screen buffer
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
        alert.setTitle("Linux Lab Practice Exercises");
        alert.setHeaderText("Hands-on Educational Lab Tasks");
        String practice = """
            LAB TASKS TO PRACTICE:

            Task 1: Inspect the environment
              - Type 'pwd' to check your location (/home/student/oslabx).
              - Type 'ls -l' to see all files with permissions.
              - Read 'notes.txt' using 'cat notes.txt'.

            Task 2: Create files and directories
              - Create a project directory: 'mkdir my_experiment'
              - Notice it appears instantly in File Explorer!
              - Navigate inside: 'cd my_experiment'

            Task 3: Text manipulation and scripts
              - Write a script: 'echo "echo Hello Linux" > test.sh'
              - Check File Explorer to see your newly created Shell Script.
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
        alert.setTitle("System Monitor (Simulated Linux)");
        alert.setHeaderText("Linux Kernel & Process Telemetry");
        String monitor = """
            SIMULATED LINUX TELEMETRY:
            ------------------------------------------------
            Kernel      : Linux oslabx 6.1.0-21-amd64
            Distro      : OSLabX GNU/Linux 1.0 (Educational)
            CPU Usage   : 9% (Simulated 8 Cores @ 3.6 GHz)
            Memory      : 3.1 GB / 16.0 GB (19% Active)
            Virtual Disk: 54.8 GB Free of 64.0 GB (/dev/vda1)
            Tasks       : 122 total, 1 running, 121 sleeping
            Processes   : systemd, bash, oslabx-agent, kworker
            """;
        TextArea ta = new TextArea(monitor);
        ta.setEditable(false);
        ta.setPrefSize(420, 220);
        alert.getDialogPane().setContent(ta);
        alert.showAndWait();
    }

    @FXML
    private void showProcessManager() {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Process Manager (Simulated Linux)");
        alert.setHeaderText("Active Simulated Processes (ps aux)");
        String ps = """
            USER       PID %CPU %MEM    VSZ   RSS TTY      STAT START   TIME COMMAND
            root         1  0.0  0.1  21948  8924 ?        Ss   09:00   0:01 /sbin/init
            root        42  0.0  0.0      0     0 ?        I<   09:00   0:00 [kworker/0:0H]
            student    418  0.2  0.8 124200 32180 tty1     S+   09:01   0:02 /bin/bash
            student    512  1.4  2.1 482100 84210 ?        Sl   09:01   0:08 oslabx-engine
            student    610  0.0  0.4  51200 16400 tty1     R+   09:15   0:00 ps aux
            """;
        TextArea ta = new TextArea(ps);
        ta.setEditable(false);
        ta.setPrefSize(500, 200);
        alert.getDialogPane().setContent(ta);
        alert.showAndWait();
    }

    @FXML
    private void showSettings() {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Linux Environment Settings");
        alert.setHeaderText("Linux Simulator Configuration");
        alert.setContentText("Virtual Sandbox: Active\nShell: Bash (Simulated)\nHost Filesystem Access: Disabled (Safe Educational Mode)\nEncoding: UTF-8\nHistory: Active");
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
            navTerminal.getStyleClass().remove("linux-nav-item-active");
            if (isTerminalOpen) {
                navTerminal.getStyleClass().add("linux-nav-item-active");
            }
        }
        if (navExplorer != null) {
            navExplorer.getStyleClass().remove("linux-nav-item-active");
            if (isExplorerOpen) {
                navExplorer.getStyleClass().add("linux-nav-item-active");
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
    private void switchToWindows() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/oslabx/fxml/WindowsView.fxml"));
            Parent root = loader.load();
            WindowsController ctrl = loader.getController();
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
        System.out.println("[OSLabX Linux AI Query] " + query);
        chatInput.clear();
    }
}
