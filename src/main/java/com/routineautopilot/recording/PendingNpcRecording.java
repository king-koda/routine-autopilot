package com.routineautopilot.recording;

import com.routineautopilot.interaction.MovementActions;
import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.playback.ActionConfirmation;

import net.runelite.api.Client;
import net.runelite.api.NPC;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.HitsplatApplied;
import net.runelite.api.events.WidgetLoaded;

class PendingNpcRecording
{
    final RoutineStep step;
    final long sequence;
    final int npcIndex;
    private final ActionConfirmation confirmation = new ActionConfirmation();
    private final long createdAt = System.currentTimeMillis();
    private WorldPoint lastLocation;

    PendingNpcRecording(RoutineStep step, long sequence, Client client, NPC npc)
    {
        this.step = step;
        this.sequence = sequence;
        npcIndex = npc.getIndex();
        lastLocation = client.getLocalPlayer() == null ? null : client.getLocalPlayer().getWorldLocation();
        confirmation.start(step, client, npc);
    }

    boolean isExpired()
    {
        long timeout = isAction("Attack") ? 30000 : 15000;
        return System.currentTimeMillis() - createdAt > timeout;
    }

    boolean isAction(String action)
    {
        return action.equalsIgnoreCase(step.option);
    }

    boolean confirmsHit(HitsplatApplied event)
    {
        return confirmation.confirmsHit(event);
    }

    boolean confirmsInterface(WidgetLoaded event)
    {
        if (isAction("Attack") || isAction("Pickpocket") || isTravelAction())
        {
            return false;
        }
        return confirmation.confirmsWidget(event);
    }

    boolean confirmsMessage(net.runelite.api.events.ChatMessage event)
    {
        return confirmation.confirmsNpcMessage(event);
    }

    boolean confirmsTravel(WorldPoint location)
    {
        if (!isTravelAction() || location == null)
        {
            return false;
        }
        WorldPoint previous = lastLocation;
        lastLocation = location;
        return previous != null && (previous.getPlane() != location.getPlane() || previous.distanceTo(location) > 8);
    }

    boolean isTravelAction()
    {
        return MovementActions.isNpcTravel(step);
    }
}
