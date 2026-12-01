package com.oslabx.vfs;

import java.nio.charset.StandardCharsets;

/**
 * Represents a simulated file inside the virtual filesystem.
 */
public class VirtualFile extends VirtualNode {
    private String content;

    public VirtualFile(String name, VirtualDirectory parent, String content) {
        super(name, parent);
        this.content = content != null ? content : "";
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content != null ? content : "";
        setDateModified(java.time.LocalDateTime.now());
    }

    public void appendContent(String text) {
        this.content += text;
        setDateModified(java.time.LocalDateTime.now());
    }

    @Override
    public boolean isDirectory() {
        return false;
    }

    @Override
    public long getSize() {
        return content.getBytes(StandardCharsets.UTF_8).length;
    }

    @Override
    public String getTypeName() {
        String lower = getName().toLowerCase();
        if (lower.endsWith(".txt")) return "Text File";
        if (lower.endsWith(".sh")) return "Shell Script";
        if (lower.endsWith(".csv")) return "CSV File";
        if (lower.endsWith(".md")) return "Markdown File";
        if (lower.endsWith(".py")) return "Python File";
        if (lower.endsWith(".bat") || lower.endsWith(".cmd")) return "Windows Batch File";
        if (lower.endsWith(".json")) return "JSON File";
        if (lower.endsWith(".log")) return "Log File";
        return "File";
    }

    public String getFormattedSize() {
        long sz = getSize();
        if (sz < 1024) return "1 KB";
        if (sz < 1024 * 1024) return String.format("%d KB", (sz + 1023) / 1024);
        return String.format("%.1f MB", sz / (1024.0 * 1024.0));
    }
}
