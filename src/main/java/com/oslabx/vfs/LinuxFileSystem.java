package com.oslabx.vfs;

import java.util.ArrayList;
import java.util.List;

/**
 * LinuxFileSystem — Linux-style in-memory virtual file system for OSLabX.
 * Uses '/' paths and Unix directory conventions.
 * Does not touch or modify the host operating system.
 */
public class LinuxFileSystem {

    private final VirtualDirectory root;
    private VirtualDirectory currentDirectory;
    private final VirtualDirectory homeDir;
    private final List<Runnable> changeListeners = new ArrayList<>();

    public LinuxFileSystem() {
        this.root = new VirtualDirectory("/", null);
        this.homeDir = initDefaultStructure();
        this.currentDirectory = homeDir;
    }

    private VirtualDirectory initDefaultStructure() {
        // /home
        VirtualDirectory home = new VirtualDirectory("home", root);
        root.addChild(home);

        // /home/student
        VirtualDirectory student = new VirtualDirectory("student", home);
        home.addChild(student);

        // /home/student/oslabx — main working directory
        VirtualDirectory oslabx = new VirtualDirectory("oslabx", student);
        student.addChild(oslabx);

        java.time.LocalDateTime defaultTime = java.time.LocalDateTime.of(2026, 10, 14, 20, 15);

        // Subdirectories
        VirtualDirectory docs = new VirtualDirectory("documents", oslabx);
        docs.addChild(new VirtualFile("readme.txt", docs,
                "OSLabX Linux Environment Guide\nCommands: ls, cd, mkdir, cat, echo, cp, mv"));
        docs.addChild(new VirtualFile("cheatsheet.txt", docs,
                "Quick Reference:\n- help: List commands\n- clear: Clear screen\n- uname -a: System info"));
        docs.setDateModified(defaultTime);
        oslabx.addChild(docs);

        VirtualDirectory projects = new VirtualDirectory("projects", oslabx);
        projects.addChild(new VirtualFile("build.sh", projects,
                "#!/bin/bash\necho Building OSLabX simulation...\necho Complete."));
        projects.setDateModified(defaultTime);
        oslabx.addChild(projects);

        VirtualDirectory samples = new VirtualDirectory("samples", oslabx);
        samples.addChild(new VirtualFile("hello.txt", samples,
                "Hello from the OSLabX simulated Linux filesystem!"));
        samples.setDateModified(defaultTime);
        oslabx.addChild(samples);

        // Files in oslabx home
        VirtualFile notesFile = new VirtualFile("notes.txt", oslabx,
                "OSLabX Linux Learning Laboratory\n" +
                "==================================\n" +
                "This simulated terminal and File Explorer are synchronized.\n" +
                "Try typing commands such as:\n" +
                "  ls\n" +
                "  mkdir my_folder\n" +
                "  echo Learning Linux > test.txt\n" +
                "  cat notes.txt\n" +
                "  help\n");
        notesFile.setDateModified(defaultTime);
        oslabx.addChild(notesFile);

        VirtualFile shFile = new VirtualFile("example.sh", oslabx,
                "#!/bin/bash\n# OSLabX Shell Script Test\necho 'Simulated Bash execution in OSLabX Linux'\n");
        shFile.setDateModified(defaultTime);
        oslabx.addChild(shFile);

        VirtualFile csvFile = new VirtualFile("data.csv", oslabx,
                "name,type,size\ndocuments,folder,-\nprojects,folder,-\nnotes.txt,file,1KB\n");
        csvFile.setDateModified(defaultTime);
        oslabx.addChild(csvFile);

        VirtualFile mdFile = new VirtualFile("readme.md", oslabx,
                "# OSLabX Linux Lab\n\nWelcome to the Linux Learning Environment.\n\nUse the terminal to practice commands.\n");
        mdFile.setDateModified(defaultTime);
        oslabx.addChild(mdFile);

        // System directories
        VirtualDirectory etc = new VirtualDirectory("etc", root);
        etc.addChild(new VirtualFile("hostname", etc, "oslabx\n"));
        etc.addChild(new VirtualFile("os-release", etc,
                "NAME=\"OSLabX Linux\"\nVERSION=\"1.0\"\nID=oslabx\n"));
        etc.setDateModified(defaultTime);
        root.addChild(etc);

        VirtualDirectory var = new VirtualDirectory("var", root);
        VirtualDirectory log = new VirtualDirectory("log", var);
        log.addChild(new VirtualFile("syslog", log, "[OK] OSLabX virtual environment started.\n"));
        log.setDateModified(defaultTime);
        var.addChild(log);
        var.setDateModified(defaultTime);
        root.addChild(var);

        VirtualDirectory tmp = new VirtualDirectory("tmp", root);
        tmp.setDateModified(defaultTime);
        root.addChild(tmp);

        return oslabx;
    }

    public VirtualDirectory getRoot() {
        return root;
    }

    public VirtualDirectory getCurrentDirectory() {
        return currentDirectory;
    }

    public VirtualDirectory getHomeDirectory() {
        return homeDir;
    }

    public void setCurrentDirectory(VirtualDirectory dir) {
        if (dir != null) {
            this.currentDirectory = dir;
            notifyListeners();
        }
    }

    /**
     * Returns the current path in Unix format: /home/student/oslabx
     */
    public String getCurrentPath() {
        return getUnixPath(currentDirectory);
    }

    /**
     * Builds a Unix-style absolute path for a given node.
     */
    public String getUnixPath(VirtualNode node) {
        if (node == null) return "/";
        if (node.getParent() == null) return "/"; // root
        List<String> parts = new ArrayList<>();
        VirtualNode current = node;
        while (current != null && current.getParent() != null) {
            parts.add(0, current.getName());
            current = current.getParent();
        }
        return "/" + String.join("/", parts);
    }

    /**
     * Resolves a Unix path (absolute or relative).
     * Supports: /absolute/path, relative/path, ., .., ~
     */
    public VirtualNode resolve(String path) {
        if (path == null || path.isBlank()) return currentDirectory;
        path = path.trim();

        // Handle ~ as home directory
        if (path.equals("~")) return homeDir;
        if (path.startsWith("~/")) {
            path = path.substring(2);
            return resolveFrom(homeDir, path);
        }

        VirtualDirectory start;
        if (path.startsWith("/")) {
            start = root;
            path = path.substring(1);
        } else {
            start = currentDirectory;
        }

        if (path.isEmpty()) return start;
        return resolveFrom(start, path);
    }

    private VirtualNode resolveFrom(VirtualDirectory start, String path) {
        String[] parts = path.split("/+");
        VirtualNode current = start;

        for (String part : parts) {
            if (part.isEmpty() || part.equals(".")) continue;
            if (part.equals("..")) {
                if (current.getParent() != null) {
                    current = current.getParent();
                }
            } else {
                if (!(current instanceof VirtualDirectory dir)) {
                    return null;
                }
                VirtualNode child = dir.getChild(part);
                if (child == null) return null;
                current = child;
            }
        }
        return current;
    }

    public boolean createDirectory(String name) {
        if (name == null || name.isBlank()) return false;
        name = name.trim();
        if (currentDirectory.hasChild(name)) return false;
        VirtualDirectory newDir = new VirtualDirectory(name, currentDirectory);
        currentDirectory.addChild(newDir);
        notifyListeners();
        return true;
    }

    public boolean createFile(String name, String content) {
        if (name == null || name.isBlank()) return false;
        name = name.trim();
        VirtualFile file = new VirtualFile(name, currentDirectory, content);
        currentDirectory.addChild(file);
        notifyListeners();
        return true;
    }

    public boolean delete(String name) {
        if (name == null || name.isBlank()) return false;
        VirtualNode removed = currentDirectory.removeChild(name.trim());
        if (removed != null) {
            notifyListeners();
            return true;
        }
        return false;
    }

    public void addChangeListener(Runnable listener) {
        if (listener != null && !changeListeners.contains(listener)) {
            changeListeners.add(listener);
        }
    }

    public void removeChangeListener(Runnable listener) {
        changeListeners.remove(listener);
    }

    public void notifyListeners() {
        for (Runnable listener : changeListeners) {
            try {
                listener.run();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }
}
