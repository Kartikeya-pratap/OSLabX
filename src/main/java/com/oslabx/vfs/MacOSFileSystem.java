package com.oslabx.vfs;

import java.util.ArrayList;
import java.util.List;

/**
 * MacOSFileSystem — macOS-style in-memory virtual file system for OSLabX.
 * Uses '/' Unix paths, /Users/macos default user directory, and realistic macOS hierarchy.
 * Sandboxed purely in-memory; never touches the host computer.
 */
public class MacOSFileSystem {

    private final VirtualDirectory root;
    private VirtualDirectory currentDirectory;
    private final VirtualDirectory userHomeDir;
    private final List<Runnable> changeListeners = new ArrayList<>();

    public MacOSFileSystem() {
        this.root = new VirtualDirectory("/", null);
        this.userHomeDir = initDefaultStructure();
        this.currentDirectory = userHomeDir;
    }

    private VirtualDirectory initDefaultStructure() {
        java.time.LocalDateTime defaultTime = java.time.LocalDateTime.of(2026, 10, 14, 20, 15);

        // /Applications
        VirtualDirectory applications = new VirtualDirectory("Applications", root);
        applications.addChild(new VirtualFile("OSLabX.app", applications, "OSLabX macOS Learning Laboratory"));
        applications.addChild(new VirtualFile("Terminal.app", applications, "macOS Terminal Emulator"));
        applications.addChild(new VirtualFile("Finder.app", applications, "macOS File Manager"));
        applications.addChild(new VirtualFile("SystemMonitor.app", applications, "System Performance Monitor"));
        applications.setDateModified(defaultTime);
        root.addChild(applications);

        // /Library
        VirtualDirectory library = new VirtualDirectory("Library", root);
        library.setDateModified(defaultTime);
        root.addChild(library);

        // /System
        VirtualDirectory system = new VirtualDirectory("System", root);
        system.setDateModified(defaultTime);
        root.addChild(system);

        // /Users
        VirtualDirectory users = new VirtualDirectory("Users", root);
        root.addChild(users);

        // /Users/macos (Default home matching reference image)
        VirtualDirectory macosUser = new VirtualDirectory("macos", users);
        users.addChild(macosUser);

        // Standard User Folders matching reference
        VirtualDirectory desktop = new VirtualDirectory("Desktop", macosUser);
        desktop.setDateModified(defaultTime);
        macosUser.addChild(desktop);

        VirtualDirectory documents = new VirtualDirectory("Documents", macosUser);
        documents.addChild(new VirtualFile("notes.txt", documents,
                "OSLabX macOS Learning Laboratory\n" +
                "==================================\n" +
                "Welcome to the macOS (Unix) environment.\n" +
                "Commands: ls, cd, pwd, mkdir, touch, cat, open\n"));
        documents.addChild(new VirtualFile("guide.txt", documents,
                "macOS Quick Guide:\n- zsh shell commands\n- Finder drag and drop\n- Launchpad app launcher\n"));
        documents.setDateModified(defaultTime);
        macosUser.addChild(documents);

        VirtualDirectory downloads = new VirtualDirectory("Downloads", macosUser);
        downloads.addChild(new VirtualFile("sample.pdf", downloads, "%PDF-1.4 Simulated PDF Document"));
        downloads.setDateModified(defaultTime);
        macosUser.addChild(downloads);

        VirtualDirectory projects = new VirtualDirectory("Projects", macosUser);
        projects.addChild(new VirtualFile("app.py", projects,
                "#!/usr/bin/env python3\nprint('Hello from OSLabX macOS!')\n"));
        projects.addChild(new VirtualFile("build.sh", projects,
                "#!/bin/zsh\necho 'Building macOS simulation artifact...'\n"));
        projects.setDateModified(defaultTime);
        macosUser.addChild(projects);

        VirtualDirectory pictures = new VirtualDirectory("Pictures", macosUser);
        pictures.setDateModified(defaultTime);
        macosUser.addChild(pictures);

        VirtualDirectory music = new VirtualDirectory("Music", macosUser);
        music.setDateModified(defaultTime);
        macosUser.addChild(music);

        VirtualDirectory videos = new VirtualDirectory("Videos", macosUser);
        videos.setDateModified(defaultTime);
        macosUser.addChild(videos);

        // User files in /Users/macos matching reference screenshot:
        // - README.md
        // - OSLabX
        VirtualFile readmeFile = new VirtualFile("README.md", macosUser,
                "# OSLabX — macOS Learning Environment\n\n" +
                "Welcome to the macOS desktop simulation.\n" +
                "Explore the Finder, Terminal (zsh), System Monitor, and Launchpad.\n");
        readmeFile.setDateModified(defaultTime);
        macosUser.addChild(readmeFile);

        VirtualFile oslabxFile = new VirtualFile("OSLabX", macosUser,
                "OSLabX Educational Operating System Simulator v1.0.0\n" +
                "Environment: macOS Sonoma (Darwin 23.5.0)\n");
        oslabxFile.setDateModified(defaultTime);
        macosUser.addChild(oslabxFile);

        // Trash folder
        VirtualDirectory trash = new VirtualDirectory(".Trash", macosUser);
        trash.setDateModified(defaultTime);
        macosUser.addChild(trash);

        // Set default timestamps
        macosUser.setDateModified(defaultTime);

        return macosUser;
    }

    public VirtualDirectory getRoot() {
        return root;
    }

    public VirtualDirectory getCurrentDirectory() {
        return currentDirectory;
    }

    public VirtualDirectory getUserHomeDirectory() {
        return userHomeDir;
    }

    public void setCurrentDirectory(VirtualDirectory dir) {
        if (dir != null) {
            this.currentDirectory = dir;
            notifyListeners();
        }
    }

    /**
     * Builds and returns a clean Unix path: e.g. /Users/macos
     */
    public String getCurrentPath() {
        return getUnixPath(currentDirectory);
    }

    public String getUnixPath(VirtualNode node) {
        if (node == null) return "/";
        if (node.getParent() == null) return "/";
        List<String> parts = new ArrayList<>();
        VirtualNode current = node;
        while (current != null && current.getParent() != null) {
            parts.add(0, current.getName());
            current = current.getParent();
        }
        return "/" + String.join("/", parts);
    }

    /**
     * Resolves path (absolute or relative, supports '~', '.', '..').
     */
    public VirtualNode resolve(String path) {
        if (path == null || path.isBlank()) return currentDirectory;
        path = path.trim();

        if (path.equals("~")) return userHomeDir;
        if (path.startsWith("~/")) {
            path = path.substring(2);
            return resolveFrom(userHomeDir, path);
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
