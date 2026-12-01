package com.oslabx.vfs;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

public class MacOSFileSystemTest {

    private MacOSFileSystem mfs;

    @BeforeEach
    public void setUp() {
        mfs = new MacOSFileSystem();
    }

    @Test
    public void testMacOSInitialStructure() {
        assertNotNull(mfs.getRoot());
        assertEquals("/Users/macos", mfs.getCurrentPath());
        assertNotNull(mfs.getUserHomeDirectory());
        assertEquals("macos", mfs.getUserHomeDirectory().getName());

        // Verify standard macOS user directories from reference
        VirtualNode projects = mfs.resolve("Projects");
        assertNotNull(projects);
        assertTrue(projects.isDirectory());

        VirtualNode docs = mfs.resolve("Documents");
        assertNotNull(docs);
        assertTrue(docs.isDirectory());

        VirtualNode downloads = mfs.resolve("Downloads");
        assertNotNull(downloads);
        assertTrue(downloads.isDirectory());

        // Verify files in /Users/macos
        VirtualNode readme = mfs.resolve("README.md");
        assertNotNull(readme);
        assertFalse(readme.isDirectory());

        VirtualNode oslabx = mfs.resolve("OSLabX");
        assertNotNull(oslabx);
        assertFalse(oslabx.isDirectory());
    }

    @Test
    public void testUnixPathResolution() {
        VirtualNode root = mfs.resolve("/");
        assertNotNull(root);
        assertEquals(mfs.getRoot(), root);

        VirtualNode home = mfs.resolve("~");
        assertNotNull(home);
        assertEquals(mfs.getUserHomeDirectory(), home);

        VirtualNode apps = mfs.resolve("/Applications");
        assertNotNull(apps);
        assertTrue(apps.isDirectory());

        VirtualNode relativeProjects = mfs.resolve("~/Projects");
        assertNotNull(relativeProjects);
        assertEquals("Projects", relativeProjects.getName());
    }

    @Test
    public void testFileAndDirectoryCreationAndNotification() {
        AtomicBoolean notified = new AtomicBoolean(false);
        mfs.addChangeListener(() -> notified.set(true));

        boolean dirOk = mfs.createDirectory("TestFolder");
        assertTrue(dirOk);
        assertTrue(notified.get());
        assertNotNull(mfs.resolve("TestFolder"));

        notified.set(false);
        boolean fileOk = mfs.createFile("script.py", "print('macOS test')");
        assertTrue(fileOk);
        assertTrue(notified.get());

        VirtualNode fileNode = mfs.resolve("script.py");
        assertNotNull(fileNode);
        assertTrue(fileNode instanceof VirtualFile);
        assertEquals("print('macOS test')", ((VirtualFile) fileNode).getContent());

        notified.set(false);
        boolean delOk = mfs.delete("script.py");
        assertTrue(delOk);
        assertTrue(notified.get());
        assertNull(mfs.resolve("script.py"));
    }
}
