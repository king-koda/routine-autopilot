package com.routineautopilot.interaction;

import net.runelite.api.ChatMessageType;
import net.runelite.api.events.ChatMessage;
import org.junit.Test;

import static org.junit.Assert.*;

public class NpcOutcomeMessagesTest
{
    @Test
    public void onlyAcceptsSuccessfulPickpocketOfTheTarget()
    {
        ChatMessage message = new ChatMessage();
        message.setType(ChatMessageType.GAMEMESSAGE);
        message.setMessage("You pick the woman's pocket.");
        assertTrue(NpcOutcomeMessages.isPickpocketSuccess(message, "Woman"));
        assertFalse(NpcOutcomeMessages.isPickpocketSuccess(message, "Man"));

        message.setMessage("You fail to pick the woman's pocket.");
        assertFalse(NpcOutcomeMessages.isPickpocketSuccess(message, "Woman"));

        message.setType(ChatMessageType.PUBLICCHAT);
        message.setMessage("You pick the woman's pocket.");
        assertFalse(NpcOutcomeMessages.isPickpocketSuccess(message, "Woman"));
    }
}
