package com.routineautopilot.playback;

import com.routineautopilot.model.Routine;
import com.routineautopilot.model.RoutineTimer;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/** Countdown state for one playback session. Linked subroutines share the session. */
public class RoutineTimers
{
    private final Map<String, TimerState> states = new HashMap<>();

    private static class TimerState
    {
        long durationNanos;
        long remainingNanos;
        long startedAt;
        boolean isRunning;

        TimerState(int seconds)
        {
            durationNanos = TimeUnit.SECONDS.toNanos(seconds);
            remainingNanos = durationNanos;
        }

        long remainingAt(long now)
        {
            return isRunning ? Math.max(0, remainingNanos - (now - startedAt)) : remainingNanos;
        }
    }

    public synchronized void register(Routine routine)
    {
        if (routine == null || routine.timers == null)
        {
            return;
        }
        for (RoutineTimer timer : routine.timers)
        {
            if (timer != null && timer.id != null && timer.durationSeconds > 0)
            {
                states.compute(timer.id, (id, state) -> state == null
                    || state.durationNanos != TimeUnit.SECONDS.toNanos(timer.durationSeconds)
                    ? new TimerState(timer.durationSeconds) : state);
            }
        }
    }

    public synchronized boolean apply(String timerId, RoutineTimer.Action action)
    {
        TimerState state = states.get(timerId);
        if (state == null || action == null)
        {
            return false;
        }
        long now = System.nanoTime();
        if (action == RoutineTimer.Action.START && !state.isRunning && state.remainingNanos > 0)
        {
            state.startedAt = now;
            state.isRunning = true;
        }
        else if (action == RoutineTimer.Action.STOP)
        {
            state.remainingNanos = state.remainingAt(now);
            state.isRunning = false;
        }
        else if (action == RoutineTimer.Action.RESET)
        {
            state.remainingNanos = state.durationNanos;
            state.isRunning = false;
        }
        return true;
    }

    public synchronized Integer remainingSeconds(String timerId)
    {
        TimerState state = states.get(timerId);
        if (state == null)
        {
            return null;
        }
        long remaining = state.remainingAt(System.nanoTime());
        return (int) ((remaining + TimeUnit.SECONDS.toNanos(1) - 1) / TimeUnit.SECONDS.toNanos(1));
    }

    public synchronized boolean isRunning(String timerId)
    {
        TimerState state = states.get(timerId);
        return state != null && state.isRunning && state.remainingAt(System.nanoTime()) > 0;
    }

    public synchronized void clear()
    {
        states.clear();
    }
}
