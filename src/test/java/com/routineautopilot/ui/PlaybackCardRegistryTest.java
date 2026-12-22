package com.routineautopilot.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.util.HashMap;
import java.util.Map;
import org.junit.Test;
import static org.junit.Assert.*;

public class PlaybackCardRegistryTest
{
    @Test
    public void rebuildingTheStepListKeepsTheInteractiveAutoTriggerCard()
    {
        SidebarCard trigger = new SidebarCard(new BorderLayout(), Color.BLACK, Color.GRAY);
        SidebarCard previousStep = new SidebarCard(new BorderLayout(), Color.BLACK, Color.GRAY);
        Map<Integer, SidebarCard> cards = new HashMap<>();
        cards.put(0, trigger);
        cards.put(1, previousStep);

        RoutinePanel.retainTriggerCard(cards, 0);

        assertSame(trigger, cards.get(0));
        assertFalse(cards.containsKey(1));
    }

    @Test
    public void rebuildingWithoutAnAutoTriggerClearsOldCards()
    {
        Map<Integer, SidebarCard> cards = new HashMap<>();
        cards.put(0, new SidebarCard(new BorderLayout(), Color.BLACK, Color.GRAY));

        RoutinePanel.retainTriggerCard(cards, -1);

        assertTrue(cards.isEmpty());
    }
}
