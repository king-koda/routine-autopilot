package com.routineautopilot;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

class DevelopmentClientInstance
{
    private static final String PID_PROPERTY = "routineAutopilot.clientPidFile";
    private static final String LAUNCHER = "com.routineautopilot.RoutineAutopilotLauncher";

    static void replacePreviousClient() throws Exception
    {
        String pidFileProperty = System.getProperty(PID_PROPERTY);
        if (pidFileProperty == null)
        {
            throw new IllegalStateException("Launch through the Gradle run task to identify this checkout.");
        }
        Path pidFile = Path.of(pidFileProperty).toAbsolutePath();
        Files.createDirectories(pidFile.getParent());
        Path lockFile = pidFile.resolveSibling(pidFile.getFileName() + ".lock");
        try (FileChannel channel = FileChannel.open(lockFile, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
             FileLock ignored = channel.lock())
        {
            stopPreviousClient(pidFile);
            Files.writeString(pidFile, Long.toString(ProcessHandle.current().pid()));
        }
    }

    private static void stopPreviousClient(Path pidFile) throws Exception
    {
        if (!Files.exists(pidFile))
        {
            return;
        }
        long previousPid;
        try
        {
            previousPid = Long.parseLong(Files.readString(pidFile).trim());
        }
        catch (NumberFormatException exception)
        {
            throw new IOException("Invalid development client PID file: " + pidFile, exception);
        }
        ProcessHandle previous = ProcessHandle.of(previousPid).orElse(null);
        if (previous == null || previous.pid() == ProcessHandle.current().pid() || !previous.isAlive())
        {
            return;
        }
        String commandLine = previous.info().commandLine().orElse("");
        if (!commandLine.contains(LAUNCHER) || !commandLine.contains("-D" + PID_PROPERTY + "=" + pidFile))
        {
            // A stale PID may have been reused by an unrelated process.
            return;
        }
        previous.destroy();
        try
        {
            previous.onExit().get(5, TimeUnit.SECONDS);
        }
        catch (TimeoutException exception)
        {
            previous.destroyForcibly();
            previous.onExit().get(5, TimeUnit.SECONDS);
        }
    }
}
