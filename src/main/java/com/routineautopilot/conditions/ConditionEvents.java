package com.routineautopilot.conditions;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.function.LongSupplier;
import net.runelite.client.util.Text;

public class ConditionEvents
{
    private static final int MAX_EVENTS = 256;
    private static final long MAX_AGE_MILLIS = 300_000;
    private final LongSupplier clock;
    private final Deque<ObservedEvent> events = new ArrayDeque<>();

    public ConditionEvents()
    {
        this(() -> System.nanoTime() / 1_000_000);
    }

    ConditionEvents(LongSupplier clock)
    {
        this.clock = clock;
    }

    public void recordGameMessage(String message)
    {
        String normalized = normalize(message);
        if (!normalized.isEmpty())
        {
            record(new ObservedEvent(clock.getAsLong(), normalized, -1));
        }
    }

    public void recordSound(int soundId)
    {
        if (soundId >= 0)
        {
            record(new ObservedEvent(clock.getAsLong(), null, soundId));
        }
    }

    public boolean hasGameMessage(String text, int withinSeconds)
    {
        String expected = normalize(text);
        if (expected.isEmpty())
        {
            return false;
        }
        long cutoff = clock.getAsLong() - withinSeconds * 1000L;
        return events.stream().anyMatch(event -> event.time >= cutoff && event.message != null
            && event.message.contains(expected));
    }

    public boolean hasSound(int soundId, int withinSeconds)
    {
        long cutoff = clock.getAsLong() - withinSeconds * 1000L;
        return events.stream().anyMatch(event -> event.time >= cutoff && event.soundId == soundId);
    }

    public void clear()
    {
        events.clear();
    }

    private void record(ObservedEvent event)
    {
        while (!events.isEmpty() && (events.size() >= MAX_EVENTS
            || event.time - events.getFirst().time > MAX_AGE_MILLIS))
        {
            events.removeFirst();
        }
        events.addLast(event);
    }

    private static String normalize(String text)
    {
        if (text == null)
        {
            return "";
        }
        return Text.removeTags(text).trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    private static final class ObservedEvent
    {
        private final long time;
        private final String message;
        private final int soundId;

        private ObservedEvent(long time, String message, int soundId)
        {
            this.time = time;
            this.message = message;
            this.soundId = soundId;
        }
    }
}
