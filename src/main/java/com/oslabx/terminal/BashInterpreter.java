package com.oslabx.terminal;

import com.oslabx.vfs.LinuxFileSystem;
import com.oslabx.vfs.VirtualDirectory;
import com.oslabx.vfs.VirtualFile;
import com.oslabx.vfs.VirtualNode;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * BashInterpreter — Parses and executes simulated Linux Bash commands.
 * Completely sandboxed against LinuxFileSystem; executes no host system code.
 */
public class BashInterpreter {

    private final LinuxFileSystem vfs;
    private VirtualDirectory previousDirectory;
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("MMM dd HH:mm");

    public BashInterpreter(LinuxFileSystem vfs) {
        this.vfs = vfs;
        this.previousDirectory = vfs.getCurrentDirectory();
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
            case "uname" -> handleUname(args);
            case "whoami" -> new CommandResult("student\n", false, true);
            case "hostname" -> new CommandResult("oslabx\n", false, true);
            case "date" -> new CommandResult(java.time.LocalDateTime.now().format(DateTimeFormatter.ofPattern("EEE MMM dd HH:mm:ss yyyy")) + "\n", false, true);
            case "tree" -> handleTree(args);
            case "exit" -> new CommandResult("Use the top navigation bar to return to Home or switch environments.\n", false, true);
            default -> new CommandResult(
                "bash: " + parts[0] + ": command not found\nType 'help' to see available commands.\n",
                false,
                false
            );
        };
    }

    private CommandResult handleHelp(String args) {
        String help = """
            OSLabX Linux Bash Simulator — Supported Commands:
            --------------------------------------------------
            pwd            Print current working directory path
            ls [-l]        List directory contents and details
            cd [dir]       Change working directory (~ for home, - for prev, .. for parent)
            mkdir [name]   Create a new directory
            touch [file]   Create an empty file or update timestamp
            cat [file]     Display file content
            echo [text]    Print text (supports > and >> redirection)
            cp [src] [dst] Copy file to destination
            mv [src] [dst] Move or rename file
            rm [-r] [path] Remove file or directory
            clear          Clear terminal display
            uname [-a]     Print operating system information
            whoami         Display current user identity
            hostname       Display system hostname
            date           Display current date and time
            tree           Display directory tree hierarchy
            help           Display this guide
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
                return new CommandResult("ls: cannot access '" + pathArg + "': No such file or directory\n", false, false);
            }
        }

        List<VirtualNode> children = targetDir.getSortedChildren();
        if (children.isEmpty()) {
            return new CommandResult("", false, true);
        }

        if (longFormat) {
            StringBuilder sb = new StringBuilder();
            sb.append("total ").append(children.size() * 4).append("\n");
            for (VirtualNode node : children) {
                String date = node.getDateModified().format(TIME_FORMAT);
                if (node.isDirectory()) {
                    sb.append(String.format("drwxr-xr-x 2 student student 4096 %s %s/\n", date, node.getName()));
                } else {
                    sb.append(String.format("-rw-r--r-- 1 student student %4d %s %s\n", node.getSize(), date, node.getName()));
                }
            }
            return new CommandResult(sb.toString(), false, true);
        } else {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < children.size(); i++) {
                VirtualNode node = children.get(i);
                if (node.isDirectory()) {
                    sb.append(node.getName()).append("/");
                } else {
                    sb.append(node.getName());
                }
                if (i < children.size() - 1) {
                    sb.append("  ");
                }
            }
            sb.append("\n");
            return new CommandResult(sb.toString(), false, true);
        }
    }

    private CommandResult formatSingleFileLs(VirtualFile vf, boolean longFormat) {
        if (longFormat) {
            String date = vf.getDateModified().format(TIME_FORMAT);
            String out = String.format("-rw-r--r-- 1 student student %4d %s %s\n", vf.getSize(), date, vf.getName());
            return new CommandResult(out, false, true);
        } else {
            return new CommandResult(vf.getName() + "\n", false, true);
        }
    }

    private CommandResult handleCd(String args) {
        if (args.isEmpty() || args.equals("~")) {
            previousDirectory = vfs.getCurrentDirectory();
            vfs.setCurrentDirectory(vfs.getHomeDirectory());
            return new CommandResult("", false, true);
        }

        if (args.equals("-")) {
            VirtualDirectory target = previousDirectory != null ? previousDirectory : vfs.getHomeDirectory();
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
            return new CommandResult("bash: cd: " + args + ": Not a directory\n", false, false);
        } else {
            return new CommandResult("bash: cd: " + args + ": No such file or directory\n", false, false);
        }
    }

    private CommandResult handleMkdir(String args) {
        if (args.isEmpty()) {
            return new CommandResult("mkdir: missing operand\nTry 'mkdir --help' for more information.\n", false, false);
        }
        String name = args.startsWith("-p ") ? args.substring(3).trim() : args.trim();
        boolean ok = vfs.createDirectory(name);
        if (ok) {
            return new CommandResult("", false, true);
        } else {
            return new CommandResult("mkdir: cannot create directory '" + name + "': File or directory exists\n", false, false);
        }
    }

    private CommandResult handleTouch(String args) {
        if (args.isEmpty()) {
            return new CommandResult("touch: missing file operand\n", false, false);
        }
        String name = args.trim();
        VirtualNode existing = vfs.resolve(name);
        if (existing != null) {
            existing.setDateModified(java.time.LocalDateTime.now());
            vfs.notifyListeners();
            return new CommandResult("", false, true);
        }
        boolean ok = vfs.createFile(name, "");
        return new CommandResult(ok ? "" : "touch: cannot create file '" + name + "'\n", false, ok);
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
            return new CommandResult("bash: syntax error near unexpected token 'newline'\n", false, false);
        }

        String content = "";
        if (left.startsWith("echo ")) {
            content = left.substring(5).trim();
            if (content.startsWith("\"") && content.endsWith("\"") && content.length() >= 2) {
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
            return new CommandResult("bash: " + filename + ": Is a directory\n", false, false);
        } else {
            boolean ok = vfs.createFile(filename, content);
            return new CommandResult(ok ? "" : "bash: error writing file\n", false, ok);
        }
    }

    private CommandResult handleCp(String args) {
        String[] parts = args.split("\\s+");
        if (parts.length < 2) {
            return new CommandResult("cp: missing destination file operand after '" + args + "'\n", false, false);
        }
        VirtualNode srcNode = vfs.resolve(parts[0]);
        if (!(srcNode instanceof VirtualFile srcFile)) {
            return new CommandResult("cp: cannot stat '" + parts[0] + "': No such file\n", false, false);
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
            return new CommandResult("mv: missing destination file operand after '" + args + "'\n", false, false);
        }
        VirtualNode srcNode = vfs.resolve(parts[0]);
        if (srcNode == null) {
            return new CommandResult("mv: cannot stat '" + parts[0] + "': No such file or directory\n", false, false);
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
                return new CommandResult("rm: cannot remove '" + targetName + "': Is a directory (use -r)\n", false, false);
            }
        } else {
            return new CommandResult("rm: cannot remove '" + targetName + "': No such file or directory\n", false, false);
        }
    }

    private CommandResult handleUname(String args) {
        if (args.contains("-a")) {
            return new CommandResult("Linux oslabx 6.1.0-21-amd64 #1 SMP PREEMPT_DYNAMIC Debian 6.1.90-1 x86_64 GNU/Linux\n", false, true);
        }
        return new CommandResult("Linux\n", false, true);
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
