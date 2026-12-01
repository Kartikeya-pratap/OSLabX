package com.oslabx.terminal;

import com.oslabx.vfs.VirtualDirectory;
import com.oslabx.vfs.VirtualFile;
import com.oslabx.vfs.VirtualFileSystem;
import com.oslabx.vfs.VirtualNode;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * CommandInterpreter — Parses and executes simulated Windows Command Prompt commands.
 * Completely sandboxed against the VirtualFileSystem; executes no host system code.
 */
public class CommandInterpreter {

    private final VirtualFileSystem vfs;
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("dd-MM-yyyy  HH:mm");

    public CommandInterpreter(VirtualFileSystem vfs) {
        this.vfs = vfs;
    }

    public static class CommandResult {
        private final String output;
        private final boolean clearScreen;
        private final boolean success;

        public CommandResult(String output, boolean clearScreen, boolean success) {
            this.output = output;
            this.clearScreen = clearScreen;
            this.success = success;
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
    }

    public CommandResult execute(String rawInput) {
        if (rawInput == null || rawInput.trim().isEmpty()) {
            return new CommandResult("", false, true);
        }

        String trimmed = rawInput.trim();

        // Handle redirection (e.g. echo hello > file.txt)
        if (trimmed.contains(">")) {
            return handleRedirection(trimmed);
        }

        String[] parts = trimmed.split("\\s+", 2);
        String cmd = parts[0].toLowerCase();
        String args = parts.length > 1 ? parts[1].trim() : "";

        return switch (cmd) {
            case "help" -> handleHelp(args);
            case "dir" -> handleDir(args);
            case "cd", "chdir" -> handleCd(args);
            case "cls", "clear" -> new CommandResult("", true, true);
            case "mkdir", "md" -> handleMkdir(args);
            case "type" -> handleType(args);
            case "echo" -> handleEcho(args);
            case "copy" -> handleCopy(args);
            case "move" -> handleMove(args);
            case "del", "erase" -> handleDel(args);
            case "ver" -> new CommandResult("Microsoft Windows [Version 10.0.22631.4037]\n", false, true);
            case "tree" -> handleTree(args);
            case "exit" -> new CommandResult("Use navigation bar to switch environments or exit.\n", false, true);
            default -> new CommandResult(
                "'" + parts[0] + "' is not recognized as an internal or external command,\noperable program or batch file.\nType 'help' for a list of available simulated commands.\n",
                false,
                false
            );
        };
    }

    private CommandResult handleHelp(String args) {
        StringBuilder sb = new StringBuilder();
        sb.append("For more information on a specific command, type HELP command-name\n\n");
        sb.append("CD             Displays the name of or changes the current directory.\n");
        sb.append("CLS            Clears the screen.\n");
        sb.append("COPY           Copies one or more files to another location.\n");
        sb.append("DEL            Deletes one or more files.\n");
        sb.append("DIR            Displays a list of files and subdirectories in a directory.\n");
        sb.append("ECHO           Displays messages, or writes to a file with '>'.\n");
        sb.append("EXIT           Quits the CMD.EXE program (simulated).\n");
        sb.append("HELP           Provides Help information for Windows commands.\n");
        sb.append("MKDIR          Creates a directory.\n");
        sb.append("MOVE           Moves one or more files from one directory to another.\n");
        sb.append("TREE           Graphically displays the folder structure of a drive or path.\n");
        sb.append("TYPE           Displays the contents of a text file.\n");
        sb.append("VER            Displays the Windows version.\n");
        return new CommandResult(sb.toString(), false, true);
    }

    private CommandResult handleDir(String args) {
        VirtualDirectory targetDir = vfs.getCurrentDirectory();
        if (!args.isEmpty()) {
            VirtualNode node = vfs.resolve(args);
            if (node instanceof VirtualDirectory vd) {
                targetDir = vd;
            } else if (node instanceof VirtualFile vf) {
                return formatSingleFileDir(vf);
            } else {
                return new CommandResult("File Not Found\n", false, false);
            }
        }

        StringBuilder sb = new StringBuilder();
        sb.append(" Volume in drive C has no label.\n");
        sb.append(" Volume Serial Number is 4C28-98E1\n\n");
        sb.append(" Directory of ").append(targetDir.getAbsolutePath()).append("\n\n");

        int fileCount = 0;
        int dirCount = 0;
        long totalBytes = 0;

        for (VirtualNode node : targetDir.getSortedChildren()) {
            String date = node.getDateModified().format(TIME_FORMAT);
            if (node.isDirectory()) {
                dirCount++;
                sb.append(String.format("%s    <DIR>          %s\n", date, node.getName()));
            } else {
                fileCount++;
                totalBytes += node.getSize();
                sb.append(String.format("%s              %,d %s\n", date, node.getSize(), node.getName()));
            }
        }

        sb.append(String.format("              %d File(s)     %,d bytes\n", fileCount, totalBytes));
        sb.append(String.format("              %d Dir(s)   42,109,842,432 bytes free\n", dirCount));
        return new CommandResult(sb.toString(), false, true);
    }

    private CommandResult formatSingleFileDir(VirtualFile vf) {
        String date = vf.getDateModified().format(TIME_FORMAT);
        String out = String.format(" Directory of %s\n\n%s              %,d %s\n               1 File(s)     %,d bytes\n",
                vf.getParent().getAbsolutePath(), date, vf.getSize(), vf.getName(), vf.getSize());
        return new CommandResult(out, false, true);
    }

    private CommandResult handleCd(String args) {
        if (args.isEmpty()) {
            return new CommandResult(vfs.getCurrentPath() + "\n", false, true);
        }

        VirtualNode node = vfs.resolve(args);
        if (node instanceof VirtualDirectory dir) {
            vfs.setCurrentDirectory(dir);
            return new CommandResult("", false, true);
        } else if (node instanceof VirtualFile) {
            return new CommandResult("The directory name is invalid.\n", false, false);
        } else {
            return new CommandResult("The system cannot find the path specified.\n", false, false);
        }
    }

    private CommandResult handleMkdir(String args) {
        if (args.isEmpty()) {
            return new CommandResult("The syntax of the command is incorrect.\n", false, false);
        }
        boolean ok = vfs.createDirectory(args);
        if (ok) {
            return new CommandResult("", false, true);
        } else {
            return new CommandResult("A subdirectory or file " + args + " already exists.\n", false, false);
        }
    }

    private CommandResult handleType(String args) {
        if (args.isEmpty()) {
            return new CommandResult("The syntax of the command is incorrect.\n", false, false);
        }
        VirtualNode node = vfs.resolve(args);
        if (node instanceof VirtualFile file) {
            return new CommandResult(file.getContent() + "\n", false, true);
        } else if (node instanceof VirtualDirectory) {
            return new CommandResult("Access is denied.\n", false, false);
        } else {
            return new CommandResult("The system cannot find the file specified.\n", false, false);
        }
    }

    private CommandResult handleEcho(String args) {
        return new CommandResult(args + "\n", false, true);
    }

    private CommandResult handleRedirection(String trimmed) {
        String[] parts = trimmed.split(">", 2);
        String left = parts[0].trim();
        String filename = parts[1].trim();

        if (filename.isEmpty()) {
            return new CommandResult("The syntax of the command is incorrect.\n", false, false);
        }

        String content = "";
        if (left.toLowerCase().startsWith("echo ")) {
            content = left.substring(5).trim();
        } else {
            CommandResult res = execute(left);
            content = res.getOutput();
        }

        VirtualNode existing = vfs.resolve(filename);
        if (existing instanceof VirtualFile file) {
            file.setContent(content);
            vfs.notifyListeners();
            return new CommandResult("", false, true);
        } else if (existing instanceof VirtualDirectory) {
            return new CommandResult("Access is denied.\n", false, false);
        } else {
            boolean ok = vfs.createFile(filename, content);
            return new CommandResult(ok ? "" : "Error writing file.\n", false, ok);
        }
    }

    private CommandResult handleCopy(String args) {
        String[] parts = args.split("\\s+");
        if (parts.length < 2) {
            return new CommandResult("The syntax of the command is incorrect.\n", false, false);
        }
        VirtualNode srcNode = vfs.resolve(parts[0]);
        if (!(srcNode instanceof VirtualFile srcFile)) {
            return new CommandResult("The system cannot find the file specified.\n", false, false);
        }

        String destName = parts[1];
        VirtualNode destNode = vfs.resolve(destName);
        if (destNode instanceof VirtualDirectory destDir) {
            destDir.addChild(new VirtualFile(srcFile.getName(), destDir, srcFile.getContent()));
        } else {
            vfs.createFile(destName, srcFile.getContent());
        }
        vfs.notifyListeners();
        return new CommandResult("        1 file(s) copied.\n", false, true);
    }

    private CommandResult handleMove(String args) {
        String[] parts = args.split("\\s+");
        if (parts.length < 2) {
            return new CommandResult("The syntax of the command is incorrect.\n", false, false);
        }
        VirtualNode srcNode = vfs.resolve(parts[0]);
        if (srcNode == null) {
            return new CommandResult("The system cannot find the file specified.\n", false, false);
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
        return new CommandResult("        1 file(s) moved.\n", false, true);
    }

    private CommandResult handleDel(String args) {
        if (args.isEmpty()) {
            return new CommandResult("The syntax of the command is incorrect.\n", false, false);
        }
        VirtualNode node = vfs.resolve(args);
        if (node instanceof VirtualFile) {
            vfs.delete(node.getName());
            return new CommandResult("", false, true);
        } else if (node instanceof VirtualDirectory) {
            return new CommandResult(args + "\\*, Are you sure (Y/N)? (Use RD for directories)\n", false, false);
        } else {
            return new CommandResult("Could Not Find " + args + "\n", false, false);
        }
    }

    private CommandResult handleTree(String args) {
        VirtualDirectory dir = vfs.getCurrentDirectory();
        if (!args.isEmpty()) {
            VirtualNode node = vfs.resolve(args);
            if (node instanceof VirtualDirectory vd) dir = vd;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Folder PATH listing for volume C:\n");
        sb.append(dir.getAbsolutePath()).append("\n");
        buildTree(dir, "", sb);
        return new CommandResult(sb.toString(), false, true);
    }

    private void buildTree(VirtualDirectory dir, String prefix, StringBuilder sb) {
        List<VirtualNode> list = dir.getSortedChildren();
        for (int i = 0; i < list.size(); i++) {
            VirtualNode child = list.get(i);
            boolean isLast = (i == list.size() - 1);
            if (child.isDirectory()) {
                sb.append(prefix).append(isLast ? "└───" : "├───").append(child.getName()).append("\n");
                buildTree((VirtualDirectory) child, prefix + (isLast ? "    " : "│   "), sb);
            }
        }
    }
}
