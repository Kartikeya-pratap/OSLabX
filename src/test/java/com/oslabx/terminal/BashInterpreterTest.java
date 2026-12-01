package com.oslabx.terminal;

import com.oslabx.vfs.LinuxFileSystem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class BashInterpreterTest {

    private LinuxFileSystem lfs;
    private BashInterpreter interpreter;

    @BeforeEach
    public void setUp() {
        lfs = new LinuxFileSystem();
        interpreter = new BashInterpreter(lfs);
    }

    @Test
    public void testPwdAndWhoami() {
        BashInterpreter.CommandResult pwdRes = interpreter.execute("pwd");
        assertTrue(pwdRes.isSuccess());
        assertEquals("/home/student/oslabx\n", pwdRes.getOutput());

        BashInterpreter.CommandResult whoRes = interpreter.execute("whoami");
        assertTrue(whoRes.isSuccess());
        assertEquals("student\n", whoRes.getOutput());
    }

    @Test
    public void testLsCommand() {
        BashInterpreter.CommandResult lsRes = interpreter.execute("ls");
        assertTrue(lsRes.isSuccess());
        assertTrue(lsRes.getOutput().contains("notes.txt"));
        assertTrue(lsRes.getOutput().contains("documents/"));

        BashInterpreter.CommandResult lsLRes = interpreter.execute("ls -l");
        assertTrue(lsLRes.isSuccess());
        assertTrue(lsLRes.getOutput().contains("total"));
        assertTrue(lsLRes.getOutput().contains("drwxr-xr-x"));
    }

    @Test
    public void testCdAndTilde() {
        BashInterpreter.CommandResult cdRes = interpreter.execute("cd documents");
        assertTrue(cdRes.isSuccess());
        assertEquals("/home/student/oslabx/documents", lfs.getCurrentPath());

        BashInterpreter.CommandResult cdHome = interpreter.execute("cd ~");
        assertTrue(cdHome.isSuccess());
        assertEquals("/home/student/oslabx", lfs.getCurrentPath());
    }

    @Test
    public void testCatAndRedirection() {
        BashInterpreter.CommandResult echoRes = interpreter.execute("echo 'Linux is awesome' > output.txt");
        assertTrue(echoRes.isSuccess());

        BashInterpreter.CommandResult catRes = interpreter.execute("cat output.txt");
        assertTrue(catRes.isSuccess());
        assertTrue(catRes.getOutput().contains("Linux is awesome"));
    }

    @Test
    public void testUnameAndClear() {
        BashInterpreter.CommandResult unameRes = interpreter.execute("uname -a");
        assertTrue(unameRes.isSuccess());
        assertTrue(unameRes.getOutput().contains("Linux oslabx"));

        BashInterpreter.CommandResult clearRes = interpreter.execute("clear");
        assertTrue(clearRes.isClearScreen());
    }
}
