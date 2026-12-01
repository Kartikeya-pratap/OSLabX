package com.oslabx.vfs;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class LinuxFileSystemTest {

    private LinuxFileSystem lfs;

    @BeforeEach
    public void setUp() {
        lfs = new LinuxFileSystem();
    }

    @Test
    public void testLinuxInitialStructure() {
        assertNotNull(lfs.getRoot());
        assertEquals("/", lfs.getCurrentPath().startsWith("/") ? "/" : lfs.getRoot().getName());
        assertEquals("/home/student/oslabx", lfs.getCurrentPath());

        VirtualNode docs = lfs.resolve("documents");
        assertNotNull(docs);
        assertTrue(docs.isDirectory());

        VirtualNode notes = lfs.resolve("notes.txt");
        assertNotNull(notes);
        assertFalse(notes.isDirectory());

        VirtualNode exampleSh = lfs.resolve("example.sh");
        assertNotNull(exampleSh);
        assertEquals("Shell Script", exampleSh.getTypeName());
    }

    @Test
    public void testUnixPathResolution() {
        VirtualNode root = lfs.resolve("/");
        assertNotNull(root);
        assertEquals(lfs.getRoot(), root);

        VirtualNode home = lfs.resolve("~");
        assertNotNull(home);
        assertEquals(lfs.getHomeDirectory(), home);

        VirtualNode etc = lfs.resolve("/etc");
        assertNotNull(etc);
        assertTrue(etc.isDirectory());
    }

    @Test
    public void testLinuxFileCreation() {
        boolean ok = lfs.createFile("script.py", "print('hello')");
        assertTrue(ok);

        VirtualNode node = lfs.resolve("script.py");
        assertNotNull(node);
        assertTrue(node instanceof VirtualFile);
        assertEquals("print('hello')", ((VirtualFile) node).getContent());
    }
}
