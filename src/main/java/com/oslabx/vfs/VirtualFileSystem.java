package com.oslabx.vfs;

import java.util.ArrayList;
import java.util.List;

/**
 * VirtualFileSystem — Complete in-memory virtual file system simulator for OSLabX.
 * Does not touch or modify the host operating system.
 */
public class VirtualFileSystem {

    private final VirtualDirectory root;
    private VirtualDirectory currentDirectory;
    private final List<Runnable> changeListeners = new ArrayList<>();

    public VirtualFileSystem() {
        this.root = new VirtualDirectory("C:", null);
        initDefaultStructure();
    }

    private void initDefaultStructure() {
        // Create C:\OSLabX\Windows
        VirtualDirectory oslabxDir = new VirtualDirectory("OSLabX", root);
        root.addChild(oslabxDir);

        VirtualDirectory windowsDir = new VirtualDirectory("Windows", oslabxDir);
        oslabxDir.addChild(windowsDir);

        // Prepopulate Windows directory matching reference specifications:
        // - documents (Folder)
        // - projects (Folder)
        // - samples (Folder)
        // - notes.txt (Text Document)
        // - example.py (Python File)
        VirtualDirectory docs = new VirtualDirectory("documents", windowsDir);
        docs.addChild(new VirtualFile("readme.txt", docs, "OSLabX Windows Environment Guide\nCommands: dir, cd, mkdir, type, echo, copy, move"));
        docs.addChild(new VirtualFile("cheatsheet.txt", docs, "Quick Reference:\n- help: List commands\n- cls: Clear screen\n- ver: OS version"));
        windowsDir.addChild(docs);

        VirtualDirectory projects = new VirtualDirectory("projects", windowsDir);
        projects.addChild(new VirtualFile("script.cmd", projects, "@echo off\necho Running OSLabX simulation...\necho Complete."));
        windowsDir.addChild(projects);

        VirtualDirectory samples = new VirtualDirectory("samples", windowsDir);
        samples.addChild(new VirtualFile("hello.txt", samples, "Hello from the OSLabX simulated filesystem!"));
        windowsDir.addChild(samples);

        java.time.LocalDateTime defaultTime = java.time.LocalDateTime.of(2026, 10, 14, 20, 15);
        docs.setDateModified(defaultTime);
        projects.setDateModified(defaultTime);
        samples.setDateModified(defaultTime);

        VirtualFile notesFile = new VirtualFile("notes.txt", windowsDir, 
            "OSLabX Windows Learning Laboratory\n" +
            "==================================\n" +
            "This simulated terminal and File Explorer are synchronized.\n" +
            "Try typing commands such as:\n" +
            "  dir\n" +
            "  mkdir my_folder\n" +
            "  echo Learning Windows > test.txt\n" +
            "  type notes.txt\n" +
            "  help\n");
        notesFile.setDateModified(defaultTime);
        windowsDir.addChild(notesFile);

        VirtualFile pyFile = new VirtualFile("example.py", windowsDir, 
            "# OSLabX Python Environment Test\n" +
            "def main():\n" +
            "    print('Simulated Python execution in OSLabX Windows')\n\n" +
            "if __name__ == '__main__':\n" +
            "    main()\n");
        pyFile.setDateModified(defaultTime);
        windowsDir.addChild(pyFile);

        // Set default working directory to C:\OSLabX\Windows
        this.currentDirectory = windowsDir;
    }

    public VirtualDirectory getRoot() {
        return root;
    }

    public VirtualDirectory getCurrentDirectory() {
        return currentDirectory;
    }

    public void setCurrentDirectory(VirtualDirectory dir) {
        if (dir != null) {
            this.currentDirectory = dir;
            notifyListeners();
        }
    }

    public String getCurrentPath() {
        return currentDirectory.getAbsolutePath();
    }

    public VirtualNode resolve(String path) {
        if (path == null || path.isBlank()) return currentDirectory;
        path = path.trim().replace("/", "\\");

        VirtualDirectory start;
        if (path.startsWith("C:\\") || path.startsWith("c:\\")) {
            start = root;
            path = path.substring(3);
        } else if (path.equals("C:") || path.equals("c:")) {
            return root;
        } else if (path.startsWith("\\")) {
            start = root;
            path = path.substring(1);
        } else {
            start = currentDirectory;
        }

        if (path.isEmpty()) return start;

        String[] parts = path.split("\\\\+");
        VirtualNode current = start;

        for (String part : parts) {
            if (part.isEmpty() || part.equals(".")) continue;
            if (part.equals("..")) {
                if (current.getParent() != null) {
                    current = current.getParent();
                }
            } else {
                if (!(current instanceof VirtualDirectory dir)) {
                    return null; // Cannot traverse into a file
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
