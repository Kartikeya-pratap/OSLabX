package com.oslabx.vfs;

import java.util.*;

/**
 * Represents a simulated directory containing virtual files and subdirectories.
 */
public class VirtualDirectory extends VirtualNode {
    private final Map<String, VirtualNode> children = new LinkedHashMap<>();

    public VirtualDirectory(String name, VirtualDirectory parent) {
        super(name, parent);
    }

    public Collection<VirtualNode> getChildren() {
        return children.values();
    }

    public VirtualNode getChild(String name) {
        return children.get(name.toLowerCase());
    }

    public void addChild(VirtualNode node) {
        node.setParent(this);
        children.put(node.getName().toLowerCase(), node);
        setDateModified(java.time.LocalDateTime.now());
    }

    public VirtualNode removeChild(String name) {
        VirtualNode removed = children.remove(name.toLowerCase());
        if (removed != null) {
            removed.setParent(null);
            setDateModified(java.time.LocalDateTime.now());
        }
        return removed;
    }

    public boolean hasChild(String name) {
        return children.containsKey(name.toLowerCase());
    }

    @Override
    public boolean isDirectory() {
        return true;
    }

    @Override
    public long getSize() {
        long total = 0;
        for (VirtualNode child : children.values()) {
            total += child.getSize();
        }
        return total;
    }

    @Override
    public String getTypeName() {
        return "Folder";
    }

    public List<VirtualNode> getSortedChildren() {
        List<VirtualNode> list = new ArrayList<>(children.values());
        list.sort((a, b) -> {
            if (a.isDirectory() && !b.isDirectory()) return -1;
            if (!a.isDirectory() && b.isDirectory()) return 1;
            return 0; // preserve insertion order within same type
        });
        return list;
    }
}
