package com.routineautopilot.slayer;

import org.junit.Test;

import static org.junit.Assert.*;

public class SlayerTaskWaitTest
{
    @Test
    public void waitsForAnActiveTaskToFinish()
    {
        SlayerTaskWait wait = new SlayerTaskWait();
        assertFalse(wait.observe(0, 0, 5, 2));
        assertFalse(wait.observe(12, 42, 5, 2));
        assertFalse(wait.observe(1, 42, 5, 2));
        assertFalse(wait.observe(0, 42, 5, 2));
        assertTrue(wait.observe(0, 42, 6, 2));
    }

    @Test
    public void supportsWildernessTaskCompletion()
    {
        SlayerTaskWait wait = new SlayerTaskWait();
        assertFalse(wait.observe(1, 42, 5, 2));
        assertTrue(wait.observe(0, 42, 5, 3));
    }
}
