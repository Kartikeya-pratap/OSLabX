package com.oslabx.terminal;

import com.oslabx.vfs.MacOSFileSystem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class MacOSInterpreterTest {

    private MacOSFileSystem mfs;
    private MacOSInterpreter interpreter;

    @BeforeEach
    public void setUp() {
        mfs = new MacOSFileSystem();
        interpreter = new MacOSInterpreter(mfs);
    }

    @Test
    public void testPwdAndWhoami() {
        MacOSInterpreter.CommandResult pwdRes = interpreter.execute("pwd");
        assertTrue(pwdRes.isSuccess());
        assertEquals("/Users/macos\n", pwdRes.getOutput());

        MacOSInterpreter.CommandResult whoRes = interpreter.execute("whoami");
        assertTrue(whoRes.isSuccess());
        assertEquals("macos\n", whoRes.getOutput());
    }

    @Test
    public void testLsCommand() {
        MacOSInterpreter.CommandResult lsRes = interpreter.execute("ls");
        assertTrue(lsRes.isSuccess());
        assertTrue(lsRes.getOutput().contains("README.md"));
        assertTrue(lsRes.getOutput().contains("Projects/"));

        MacOSInterpreter.CommandResult lsLRes = interpreter.execute("ls -l");
        assertTrue(lsLRes.isSuccess());
        assertTrue(lsLRes.getOutput().contains("total"));
        assertTrue(lsLRes.getOutput().contains("drwxr-xr-x"));
    }

    @Test
    public void testCdNavigation() {
        MacOSInterpreter.CommandResult cdRes = interpreter.execute("cd Documents");
        assertTrue(cdRes.isSuccess());
        assertEquals("/Users/macos/Documents", mfs.getCurrentPath());

        MacOSInterpreter.CommandResult cdUp = interpreter.execute("cd ..");
        assertTrue(cdUp.isSuccess());
        assertEquals("/Users/macos", mfs.getCurrentPath());

        MacOSInterpreter.CommandResult cdHome = interpreter.execute("cd ~");
        assertTrue(cdHome.isSuccess());
        assertEquals("/Users/macos", mfs.getCurrentPath());
    }

    @Test
    public void testEchoCatAndRedirection() {
        MacOSInterpreter.CommandResult echoRes = interpreter.execute("echo 'Apple Silicon M3 Max' > system.info");
        assertTrue(echoRes.isSuccess());

        MacOSInterpreter.CommandResult catRes = interpreter.execute("cat system.info");
        assertTrue(catRes.isSuccess());
        assertTrue(catRes.getOutput().contains("Apple Silicon M3 Max"));
    }

    @Test
    public void testUnameSwVersAndDate() {
        MacOSInterpreter.CommandResult unameRes = interpreter.execute("uname -a");
        assertTrue(unameRes.isSuccess());
        assertTrue(unameRes.getOutput().contains("Darwin"));

        MacOSInterpreter.CommandResult swRes = interpreter.execute("sw_vers");
        assertTrue(swRes.isSuccess());
        assertTrue(swRes.getOutput().contains("macOS Sonoma"));

        MacOSInterpreter.CommandResult dateRes = interpreter.execute("date");
        assertTrue(dateRes.isSuccess());
        assertFalse(dateRes.getOutput().isEmpty());
    }

    @Test
    public void testClearAndOpen() {
        MacOSInterpreter.CommandResult clearRes = interpreter.execute("clear");
        assertTrue(clearRes.isClearScreen());

        MacOSInterpreter.CommandResult openCalc = interpreter.execute("open -a Calculator");
        assertTrue(openCalc.isSuccess());
        assertEquals("calculator", openCalc.getOpenTarget());
    }
}
