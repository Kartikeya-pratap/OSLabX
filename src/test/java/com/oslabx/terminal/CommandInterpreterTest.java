package com.oslabx.terminal;

import com.oslabx.vfs.VirtualFileSystem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class CommandInterpreterTest {

    private VirtualFileSystem vfs;
    private CommandInterpreter interpreter;

    @BeforeEach
    public void setUp() {
        vfs = new VirtualFileSystem();
        interpreter = new CommandInterpreter(vfs);
    }

    @Test
    public void testDirCommand() {
        CommandInterpreter.CommandResult res = interpreter.execute("dir");
        assertTrue(res.isSuccess());
        assertTrue(res.getOutput().contains("Directory of C:\\OSLabX\\Windows"));
        assertTrue(res.getOutput().contains("notes.txt"));
        assertTrue(res.getOutput().contains("documents"));
    }

    @Test
    public void testTypeAndEchoRedirection() {
        CommandInterpreter.CommandResult echoRes = interpreter.execute("echo Hello World > test.txt");
        assertTrue(echoRes.isSuccess());

        CommandInterpreter.CommandResult typeRes = interpreter.execute("type test.txt");
        assertTrue(typeRes.isSuccess());
        assertTrue(typeRes.getOutput().contains("Hello World"));
    }

    @Test
    public void testCdAndCls() {
        CommandInterpreter.CommandResult cdRes = interpreter.execute("cd documents");
        assertTrue(cdRes.isSuccess());
        assertEquals("C:\\OSLabX\\Windows\\documents", vfs.getCurrentPath());

        CommandInterpreter.CommandResult clsRes = interpreter.execute("cls");
        assertTrue(clsRes.isClearScreen());
    }
}
