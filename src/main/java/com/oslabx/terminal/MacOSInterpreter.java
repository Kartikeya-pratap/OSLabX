package com.oslabx.terminal;

import com.oslabx.vfs.MacOSFileSystem;
import com.oslabx.vfs.VirtualDirectory;
import com.oslabx.vfs.VirtualFile;
import com.oslabx.vfs.VirtualNode;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * MacOSInterpreter — Parses and executes simulated macOS zsh commands.
 * Completely sandboxed against MacOSFileSystem; executes zero host system code.
 */
public class MacOSInterpreter {

    private final MacOSFileSystem vfs;
    private VirtualDirectory previousDirectory;
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("MMM dd HH:mm");

    public MacOSInterpreter(MacOSFileSystem vfs) {
        this.vfs = vfs;
        this.previousDirectory = vfs.getCurrentDirectory();
    }

    public static class CommandResult {
        private final String output;
        private final boolean clearScreen;
        private final boolean success;
        private final String openTarget; // Optional target when command is 'open'

        public CommandResult(String output, boolean clearScreen, boolean success) {
            this(output, clearScreen, success, null);
        }

        public CommandResult(String output, boolean clearScreen, boolean success, String openTarget) {
            this.output = output;
            this.clearScreen = clearScreen;
            this.success = success;
            this.openTarget = openTarget;
        }

        public String getOutput() {
            return output;
        }

        public boolean isClearScreen() {
            return clearScreen;
        }

        public boolean isSuccess() {
            return success;
        }

        public String getOpenTarget() {
            return openTarget;
        }
    }

    public CommandResult execute(String rawInput) {
        if (rawInput == null || rawInput.trim().isEmpty()) {
            return new CommandResult("", false, true);
        }

        String trimmed = rawInput.trim();

        // Handle redirection (e.g. echo hello > file.txt or >> file.txt)
        if (trimmed.contains(">")) {
            return handleRedirection(trimmed);
        }

        String[] parts = trimmed.split("\\s+", 2);
        String cmd = parts[0];
        String args = parts.length > 1 ? parts[1].trim() : "";

        return switch (cmd) {
            case "help" -> handleHelp(args);
            case "pwd" -> new CommandResult(vfs.getCurrentPath() + "\n", false, true);
            case "ls" -> handleLs(args);
            case "dir" -> handleLs(args);
            case "cd" -> handleCd(args);
            case "clear" -> new CommandResult("", true, true);
            case "mkdir" -> handleMkdir(args);
            case "touch" -> handleTouch(args);
            case "cat" -> handleCat(args);
            case "echo" -> handleEcho(args);
            case "cp" -> handleCp(args);
            case "mv" -> handleMv(args);
            case "rm" -> handleRm(args);
            case "open" -> handleOpen(args);
            case "uname" -> handleUname(args);
            case "sw_vers" -> handleSwVers(args);
            case "whoami" -> new CommandResult("macos\n", false, true);
            case "hostname" -> new CommandResult("OSLabX\n", false, true);
            case "date" -> new CommandResult(java.time.ZonedDateTime.now().format(DateTimeFormatter.ofPattern("EEE MMM dd HH:mm:ss z yyyy")) + "\n", false, true);
            case "top", "ps" -> handlePs(args);
            case "tree" -> handleTree(args);
            case "exit" -> new CommandResult("Use the menu bar or dock to close the terminal or switch environments.\n", false, true);
            default -> new CommandResult(
                "zsh: command not found: " + parts[0] + "\nType 'help' for a list of available commands.\n",
                false,
                false
            );
        };
    }

    private CommandResult handleHelp(String args) {
        String help = """
            OSLabX macOS (Zsh) Simulator — Commands:
            ------------------------------------------------
            pwd            Print working directory path
            ls [-l]        List files and folders
            cd [dir]       Change directory (~ for home, - for prev)
            mkdir [name]   Create directory
            touch [file]   Create empty file or update timestamp
            cat [file]     Display file contents
            open [target]  Open file, folder, or application
            echo [text]    Print text (supports > and >> redirection)
            cp [src] [dst] Copy file to destination
            mv [src] [dst] Move or rename file
            rm [-r] [file] Remove file or directory
            clear          Clear terminal window
            sw_vers        Display macOS version information
            uname [-a]     Display Darwin kernel information
            whoami         Print current logged in user
            hostname       Print system hostname
            date           Display system date and time
            top / ps       List simulated running processes
            tree           Display graphical directory hierarchy
            help           Show this command reference
            """;
        return new CommandResult(help, false, true);
    }

    private CommandResult handleLs(String args) {
        boolean longFormat = args.contains("-l");
        String pathArg = "";
        for (String token : args.split("\\s+")) {
            if (!token.startsWith("-") && !token.isBlank()) {
                pathArg = token;
                break;
            }
        }

        VirtualDirectory targetDir = vfs.getCurrentDirectory();
        if (!pathArg.isEmpty()) {
            VirtualNode node = vfs.resolve(pathArg);
            if (node instanceof VirtualDirectory vd) {
                targetDir = vd;
            } else if (node instanceof VirtualFile vf) {
                return formatSingleFileLs(vf, longFormat);
            } else {
                return new CommandResult("ls: " + pathArg + ": No such file or directory\n", false, false);
            }
        }

        List<VirtualNode> children = targetDir.getSortedChildren();
        if (children.isEmpty()) {
            return new CommandResult("", false, true);
        }

        if (longFormat) {
            StringBuilder sb = new StringBuilder();
            sb.append("total ").append(children.size() * 2).append("\n");
            for (VirtualNode node : children) {
                String date = node.getDateModified().format(TIME_FORMAT);
                if (node.isDirectory()) {
                    sb.append(String.format("drwxr-xr-x  2 macos  staff  4096 %s %s\n", date, node.getName()));
                } else {
                    sb.append(String.format("-rw-r--r--  1 macos  staff  %4d %s %s\n", node.getSize(), date, node.getName()));
                }
            }
            return new CommandResult(sb.toString(), false, true);
        } else {
            // Formatted columnar listing matching macOS terminal
            StringBuilder sb = new StringBuilder();
            int col = 0;
            for (VirtualNode node : children) {
                String displayName = node.isDirectory() ? node.getName() + "/" : node.getName();
                sb.append(String.format("%-16s", displayName));
                col++;
                if (col % 4 == 0) {
                    sb.append("\n");
                }
            }
            if (col % 4 != 0) {
                sb.append("\n");
            }
            return new CommandResult(sb.toString(), false, true);
        }
    }

    private CommandResult formatSingleFileLs(VirtualFile vf, boolean longFormat) {
        if (longFormat) {
            String date = vf.getDateModified().format(TIME_FORMAT);
            String out = String.format("-rw-r--r--  1 macos  staff  %4d %s %s\n", vf.getSize(), date, vf.getName());
            return new CommandResult(out, false, true);
        } else {
            return new CommandResult(vf.getName() + "\n", false, true);
        }
    }

    private CommandResult handleCd(String args) {
        if (args.isEmpty() || args.equals("~")) {
            previousDirectory = vfs.getCurrentDirectory();
            vfs.setCurrentDirectory(vfs.getUserHomeDirectory());
            return new CommandResult("", false, true);
        }

        if (args.equals("-")) {
            VirtualDirectory target = previousDirectory != null ? previousDirectory : vfs.getUserHomeDirectory();
            previousDirectory = vfs.getCurrentDirectory();
            vfs.setCurrentDirectory(target);
            return new CommandResult(vfs.getCurrentPath() + "\n", false, true);
        }

        VirtualNode node = vfs.resolve(args);
        if (node instanceof VirtualDirectory dir) {
            previousDirectory = vfs.getCurrentDirectory();
            vfs.setCurrentDirectory(dir);
            return new CommandResult("", false, true);
        } else if (node instanceof VirtualFile) {
            return new CommandResult("cd: not a directory: " + args + "\n", false, false);
        } else {
            return new CommandResult("cd: no such file or directory: " + args + "\n", false, false);
        }
    }

    private CommandResult handleMkdir(String args) {
        if (args.isEmpty()) {
            return new CommandResult("mkdir: usage: mkdir [-p] directory-name\n", false, false);
        }
        String name = args.startsWith("-p ") ? args.substring(3).trim() : args.trim();
        boolean ok = vfs.createDirectory(name);
        if (ok) {
            return new CommandResult("", false, true);
        } else {
            return new CommandResult("mkdir: " + name + ": File exists\n", false, false);
        }
    }

    private CommandResult handleTouch(String args) {
        if (args.isEmpty()) {
            return new CommandResult("touch: usage: touch file-name\n", false, false);
        }
        String name = args.trim();
        VirtualNode existing = vfs.resolve(name);
        if (existing != null) {
            existing.setDateModified(java.time.LocalDateTime.now());
            vfs.notifyListeners();
            return new CommandResult("", false, true);
        }
        boolean ok = vfs.createFile(name, "");
        return new CommandResult(ok ? "" : "touch: cannot create file " + name + "\n", false, ok);
    }

    private CommandResult handleCat(String args) {
        if (args.isEmpty()) {
            return new CommandResult("cat: missing operand\n", false, false);
        }
        VirtualNode node = vfs.resolve(args);
        if (node instanceof VirtualFile file) {
            return new CommandResult(file.getContent() + (file.getContent().endsWith("\n") ? "" : "\n"), false, true);
        } else if (node instanceof VirtualDirectory) {
            return new CommandResult("cat: " + args + ": Is a directory\n", false, false);
        } else {
            return new CommandResult("cat: " + args + ": No such file or directory\n", false, false);
        }
    }

    private CommandResult handleEcho(String args) {
        return new CommandResult(args + "\n", false, true);
    }

    private CommandResult handleRedirection(String trimmed) {
        boolean append = trimmed.contains(">>");
        String op = append ? ">>" : ">";
        String[] parts = trimmed.split(op, 2);
        String left = parts[0].trim();
        String filename = parts[1].trim();

        if (filename.isEmpty()) {
            return new CommandResult("zsh: parse error near `\\n'\n", false, false);
        }

        String content = "";
        if (left.startsWith("echo ")) {
            content = left.substring(5).trim();
            if (content.startsWith("\"") && content.endsWith("\"") && content.length() >= 2) {
                content = content.substring(1, content.length() - 1);
            } else if (content.startsWith("'") && content.endsWith("'") && content.length() >= 2) {
                content = content.substring(1, content.length() - 1);
            }
        } else {
            CommandResult res = execute(left);
            content = res.getOutput();
        }

        VirtualNode existing = vfs.resolve(filename);
        if (existing instanceof VirtualFile file) {
            if (append) {
                file.appendContent("\n" + content);
            } else {
                file.setContent(content);
            }
            vfs.notifyListeners();
            return new CommandResult("", false, true);
        } else if (existing instanceof VirtualDirectory) {
            return new CommandResult("zsh: " + filename + ": is a directory\n", false, false);
        } else {
            boolean ok = vfs.createFile(filename, content);
            return new CommandResult(ok ? "" : "zsh: error writing file\n", false, ok);
        }
    }

    private CommandResult handleCp(String args) {
        String[] parts = args.split("\\s+");
        if (parts.length < 2) {
            return new CommandResult("cp: missing destination operand\n", false, false);
        }
        VirtualNode srcNode = vfs.resolve(parts[0]);
        if (!(srcNode instanceof VirtualFile srcFile)) {
            return new CommandResult("cp: " + parts[0] + ": No such file or directory\n", false, false);
        }

        String destName = parts[1];
        VirtualNode destNode = vfs.resolve(destName);
        if (destNode instanceof VirtualDirectory destDir) {
            destDir.addChild(new VirtualFile(srcFile.getName(), destDir, srcFile.getContent()));
        } else {
            vfs.createFile(destName, srcFile.getContent());
        }
        vfs.notifyListeners();
        return new CommandResult("", false, true);
    }

    private CommandResult handleMv(String args) {
        String[] parts = args.split("\\s+");
        if (parts.length < 2) {
            return new CommandResult("mv: missing destination operand\n", false, false);
        }
        VirtualNode srcNode = vfs.resolve(parts[0]);
        if (srcNode == null) {
            return new CommandResult("mv: " + parts[0] + ": No such file or directory\n", false, false);
        }

        String destName = parts[1];
        VirtualNode destNode = vfs.resolve(destName);
        if (destNode instanceof VirtualDirectory destDir) {
            srcNode.getParent().removeChild(srcNode.getName());
            destDir.addChild(srcNode);
        } else {
            srcNode.setName(destName);
        }
        vfs.notifyListeners();
        return new CommandResult("", false, true);
    }

    private CommandResult handleRm(String args) {
        boolean recursive = args.startsWith("-r ") || args.startsWith("-rf ");
        String targetName = args;
        if (args.startsWith("-r ")) targetName = args.substring(3).trim();
        else if (args.startsWith("-rf ")) targetName = args.substring(4).trim();
        targetName = targetName.trim();

        if (targetName.isEmpty()) {
            return new CommandResult("rm: missing operand\n", false, false);
        }

        VirtualNode node = vfs.resolve(targetName);
        if (node instanceof VirtualFile) {
            vfs.delete(node.getName());
            return new CommandResult("", false, true);
        } else if (node instanceof VirtualDirectory) {
            if (recursive) {
                vfs.delete(node.getName());
                return new CommandResult("", false, true);
            } else {
                return new CommandResult("rm: " + targetName + ": is a directory (use -r)\n", false, false);
            }
        } else {
            return new CommandResult("rm: " + targetName + ": No such file or directory\n", false, false);
        }
    }

    private CommandResult handleOpen(String args) {
        if (args.isEmpty()) {
            return new CommandResult("open: missing file, folder, or application name\n", false, false);
        }
        String target = args.trim();
        if (target.startsWith("-a ")) {
            target = target.substring(3).trim();
        }
        return new CommandResult("Opening " + target + "...\n", false, true, target.toLowerCase());
    }

    private CommandResult handleUname(String args) {
        if (args.contains("-a")) {
            return new CommandResult("Darwin OSLabX.local 23.5.0 Darwin Kernel Version 23.5.0: root:xnu-10063.121.3~5/RELEASE_ARM64_T8103 arm64\n", false, true);
        }
        return new CommandResult("Darwin\n", false, true);
    }

    private CommandResult handleSwVers(String args) {
        String info = """
            ProductName:            macOS Sonoma
            ProductVersion:         14.5
            BuildVersion:           23F79
            """;
        return new CommandResult(info, false, true);
    }

    private CommandResult handlePs(String args) {
        String ps = """
            PID TTY           TIME CMD
            512 ttys000    0:00.08 -zsh
            624 ttys000    0:00.02 /Applications/OSLabX.app
            780 ttys000    0:00.01 /System/Library/CoreServices/Finder.app
            890 ttys000    0:00.04 /Applications/Utilities/SystemMonitor.app
            """;
        return new CommandResult(ps, false, true);
    }

    private CommandResult handleTree(String args) {
        VirtualDirectory dir = vfs.getCurrentDirectory();
        if (!args.isEmpty()) {
            VirtualNode node = vfs.resolve(args);
            if (node instanceof VirtualDirectory vd) dir = vd;
        }
        StringBuilder sb = new StringBuilder();
        sb.append(vfs.getUnixPath(dir)).append("\n");
        buildTree(dir, "", sb);
        return new CommandResult(sb.toString(), false, true);
    }

    private void buildTree(VirtualDirectory dir, String prefix, StringBuilder sb) {
        List<VirtualNode> list = dir.getSortedChildren();
        for (int i = 0; i < list.size(); i++) {
            VirtualNode child = list.get(i);
            boolean isLast = (i == list.size() - 1);
            if (child.isDirectory()) {
                sb.append(prefix).append(isLast ? "└── " : "├── ").append(child.getName()).append("/\n");
                buildTree((VirtualDirectory) child, prefix + (isLast ? "    " : "│   "), sb);
            } else {
                sb.append(prefix).append(isLast ? "└── " : "├── ").append(child.getName()).append("\n");
            }
        }
    }
}
