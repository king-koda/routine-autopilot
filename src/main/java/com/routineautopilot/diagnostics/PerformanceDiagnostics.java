package com.routineautopilot.diagnostics;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.LongSupplier;

public class PerformanceDiagnostics
{
    private static final long LOG_INTERVAL_NANOS = 5_000_000_000L;
    private final BooleanSupplier isEnabled;
    private final LongSupplier currentTime;
    private final Consumer<String> logMessage;
    private final Map<String, Long> lastLogTimes = new HashMap<>();

    public PerformanceDiagnostics(BooleanSupplier isEnabled, Consumer<String> logMessage)
    {
        this(isEnabled, System::nanoTime, logMessage);
    }

    PerformanceDiagnostics(BooleanSupplier isEnabled, LongSupplier currentTime, Consumer<String> logMessage)
    {
        this.isEnabled = isEnabled;
        this.currentTime = currentTime;
        this.logMessage = logMessage;
    }

    public long start()
    {
        return isEnabled.getAsBoolean() ? currentTime.getAsLong() : 0;
    }

    public void finish(String operation, long startTime, long thresholdMilliseconds)
    {
        if (startTime == 0)
        {
            return;
        }
        long endTime = currentTime.getAsLong();
        long duration = endTime - startTime;
        if (duration < thresholdMilliseconds * 1_000_000L)
        {
            return;
        }
        synchronized (lastLogTimes)
        {
            Long lastLogTime = lastLogTimes.get(operation);
            if (lastLogTime != null && endTime - lastLogTime < LOG_INTERVAL_NANOS)
            {
                return;
            }
            lastLogTimes.put(operation, endTime);
        }
        logMessage.accept(String.format(java.util.Locale.ROOT, "%s took %.2f ms", operation, duration / 1_000_000.0));
    }
}
