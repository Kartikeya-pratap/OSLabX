package com.oslabx.vfs;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Base abstract node for the virtual file system.
 */
public abstract class VirtualNode {
    private String name;
    private VirtualDirectory parent;
    private LocalDateTime dateModified;

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");

    public VirtualNode(String name, VirtualDirectory parent) {
        this.name = name;
        this.parent = parent;
        this.dateModified = LocalDateTime.now();
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
        this.dateModified = LocalDateTime.now();
    }

    public VirtualDirectory getParent() {
        return parent;
    }

    public void setParent(VirtualDirectory parent) {
        this.parent = parent;
    }

    public LocalDateTime getDateModified() {
        return dateModified;
    }

    public void setDateModified(LocalDateTime dateModified) {
        this.dateModified = dateModified;
    }

    public String getFormattedDate() {
        return dateModified != null ? dateModified.format(FORMATTER) : "14-10-2026 20:15";
    }

    public abstract boolean isDirectory();
    public abstract long getSize();
    public abstract String getTypeName();

    public String getAbsolutePath() {
        if (parent == null) {
            return name;
        }
        String parentPath = parent.getAbsolutePath();
        if (parentPath.endsWith("\\")) {
            return parentPath + name;
        }
        return parentPath + "\\" + name;
    }
}
