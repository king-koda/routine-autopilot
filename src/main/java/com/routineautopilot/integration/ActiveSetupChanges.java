package com.routineautopilot.integration;

public class ActiveSetupChanges
{
    private String activeSetup = "";

    public String observe(Object value)
    {
        if (!(value instanceof String))
        {
            return null;
        }
        String nextSetup = (String) value;
        if (activeSetup.equals(nextSetup))
        {
            return null;
        }
        activeSetup = nextSetup;
        return activeSetup.isEmpty() ? null : activeSetup;
    }
}
