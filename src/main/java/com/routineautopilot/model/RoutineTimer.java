package com.routineautopilot.model;

import java.util.UUID;

public class RoutineTimer
{
    public String id = UUID.randomUUID().toString();
    public String name;
    public int durationSeconds = 60;

    @Override
    public String toString()
    {
        return name;
    }

    public enum Action
    {
        START("Start"), STOP("Stop"), RESET("Reset");

        private final String label;

        Action(String label)
        {
            this.label = label;
        }

        @Override
        public String toString()
        {
            return label;
        }
    }
}
