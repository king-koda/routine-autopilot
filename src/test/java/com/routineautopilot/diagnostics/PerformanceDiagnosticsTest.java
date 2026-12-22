package com.routineautopilot.diagnostics;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.Test;
import static org.junit.Assert.*;

public class PerformanceDiagnosticsTest
{
    @Test
    public void disabledDiagnosticsDoNotReadTheClockOrLog()
    {
        List<String> messages = new ArrayList<>();
        PerformanceDiagnostics diagnostics = new PerformanceDiagnostics(() -> false,
            () -> { throw new AssertionError("Clock should not be read"); }, messages::add);

        long startTime = diagnostics.start();
        diagnostics.finish("Sidebar refresh", startTime, 15);

        assertTrue(messages.isEmpty());
    }

    @Test
    public void logsSlowOperationsAndLimitsRepeatedMessages()
    {
        AtomicLong clock = new AtomicLong(1);
        List<String> messages = new ArrayList<>();
        PerformanceDiagnostics diagnostics = new PerformanceDiagnostics(() -> true, clock::get, messages::add);

        long startTime = diagnostics.start();
        clock.addAndGet(20_000_000);
        diagnostics.finish("Sidebar refresh", startTime, 15);
        diagnostics.finish("Sidebar refresh", startTime, 15);
        diagnostics.finish("Game tick", startTime, 10);

        assertEquals(2, messages.size());
        assertEquals("Sidebar refresh took 20.00 ms", messages.get(0));
        clock.addAndGet(5_000_000_000L);
        diagnostics.finish("Sidebar refresh", startTime, 15);
        assertEquals(3, messages.size());
    }

    @Test
    public void ignoresOperationsBelowThreshold()
    {
        AtomicLong clock = new AtomicLong(1);
        List<String> messages = new ArrayList<>();
        PerformanceDiagnostics diagnostics = new PerformanceDiagnostics(() -> true, clock::get, messages::add);

        long startTime = diagnostics.start();
        clock.addAndGet(4_000_000);
        diagnostics.finish("Route calculation", startTime, 5);

        assertTrue(messages.isEmpty());
    }
}
