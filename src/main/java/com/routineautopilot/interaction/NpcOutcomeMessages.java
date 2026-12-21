package com.routineautopilot.interaction;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.runelite.api.ChatMessageType;
import net.runelite.api.events.ChatMessage;
import net.runelite.client.util.Text;

public class NpcOutcomeMessages
{
    private static final Pattern PICKPOCKET_SUCCESS = Pattern.compile(
        "^You pick (?:the )?(.+?)'s? pocket\\.", Pattern.CASE_INSENSITIVE);

    public static boolean isPickpocketSuccess(ChatMessage event, String npcName)
    {
        if (event == null || npcName == null || event.getMessage() == null
            || (event.getType() != ChatMessageType.GAMEMESSAGE && event.getType() != ChatMessageType.SPAM))
        {
            return false;
        }
        Matcher match = PICKPOCKET_SUCCESS.matcher(Text.removeTags(event.getMessage()));
        return match.find() && ActionText.matches(match.group(1), npcName);
    }
}
