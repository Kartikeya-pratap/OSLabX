package com.oslabx.vfs;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class VirtualFileSystemTest {

    private VirtualFileSystem vfs;

    @BeforeEach
    public void setUp() {
        vfs = new VirtualFileSystem();
    }

    @Test
    public void testInitialStructure() {
        assertNotNull(vfs.getRoot());
        assertEquals("C:", vfs.getRoot().getName());
        assertEquals("C:\\OSLabX\\Windows", vfs.getCurrentPath());

        VirtualNode docs = vfs.resolve("documents");
        assertNotNull(docs);
        assertTrue(docs.isDirectory());

        VirtualNode notes = vfs.resolve("notes.txt");
        assertNotNull(notes);
        assertFalse(notes.isDirectory());
    }

    @Test
    public void testCreateDirectoryAndFile() {
        boolean dirCreated = vfs.createDirectory("test_dir");
        assertTrue(dirCreated);
        assertNotNull(vfs.resolve("test_dir"));

        boolean fileCreated = vfs.createFile("test_file.txt", "Sample Content");
        assertTrue(fileCreated);
        VirtualNode node = vfs.resolve("test_file.txt");
        assertNotNull(node);
        assertTrue(node instanceof VirtualFile);
        assertEquals("Sample Content", ((VirtualFile) node).getContent());
    }

    @Test
    public void testListenerNotification() {
        boolean[] notified = {false};
        vfs.addChangeListener(() -> notified[0] = true);

        vfs.createDirectory("notified_dir");
        assertTrue(notified[0]);
    }
}
