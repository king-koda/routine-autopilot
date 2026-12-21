package com.routineautopilot.conditions;

import com.routineautopilot.interaction.SceneSelection;
import com.routineautopilot.interaction.ActionText;
import com.routineautopilot.interaction.InventoryActions;
import com.routineautopilot.interaction.KillTargetMatcher;
import com.routineautopilot.interaction.SceneTargetMatcher;
import com.routineautopilot.interaction.ShopWidgets;
import com.routineautopilot.interaction.SpellWidgets;
import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;
import com.routineautopilot.recording.StepClassifier;
import net.runelite.api.Client;
import net.runelite.api.NPC;
import net.runelite.api.events.MenuOptionClicked;

public class RoutineStartActions
{
    public static boolean matches(RoutineStep step, Client client, MenuOptionClicked event)
    {
        if (step == null || client == null || event == null || event.getMenuAction() == null)
        {
            return false;
        }
        StepType clickedType = StepClassifier.classify(event.getMenuAction());
        if (step.type == StepType.WALK && clickedType == StepType.WALK)
        {
            return step.location != null && SceneSelection.selectedTile(client) != null
                && step.location.matches(SceneSelection.selectedTile(client).getWorldLocation());
        }
        if (step.type == StepType.KILL_NPCS && clickedType == StepType.NPC
            && ActionText.matches("Attack", event.getMenuOption()))
        {
            NPC npc = clickedNpc(client, event);
            return npc != null && KillTargetMatcher.matches(step, npc.getId(), npc.getName());
        }
        if (step.type != clickedType || !StepClassifier.shouldRecord(event.getMenuAction())
            || !ActionText.matches(step.option, event.getMenuOption())
            || (step.menuAction != null && !step.menuAction.equals(event.getMenuAction().name())))
        {
            return false;
        }
        if (step.type == StepType.NPC)
        {
            NPC npc = clickedNpc(client, event);
            return npc != null && step.targetId == npc.getId() && step.location != null
                && npc.getWorldLocation() != null && step.location.plane == npc.getWorldLocation().getPlane();
        }
        if (step.type == StepType.OBJECT || step.type == StepType.GROUND_ITEM)
        {
            return SceneTargetMatcher.matchesObject(step, event.getId(), SceneTargetMatcher.objectClickLocation(client, event));
        }
        if (step.type == StepType.ITEM)
        {
            int expectedItem = InventoryActions.getItemId(step);
            return expectedItem > 0 && expectedItem == InventoryActions.getItemId(event);
        }
        if (step.type != StepType.WIDGET)
        {
            return false;
        }
        if (SpellWidgets.isSpellStep(step) && step.spellWidgetId != 0
            && step.spellWidgetId != SpellWidgets.getSpellWidgetId(event))
        {
            return false;
        }
        if (step.widgetId != 0)
        {
            net.runelite.api.widgets.Widget widget = event.getMenuEntry().getWidget();
            int clickedWidgetId = widget == null ? event.getParam1() : widget.getId();
            if (step.widgetId != clickedWidgetId)
            {
                return false;
            }
        }
        if (step.widgetItemId > 0 && step.widgetItemId != ShopWidgets.getItemId(event))
        {
            return false;
        }
        if (step.targetId != event.getId())
        {
            return false;
        }
        return step.target == null || step.target.trim().isEmpty()
            || ActionText.matches(step.target, event.getMenuTarget());
    }

    private static NPC clickedNpc(Client client, MenuOptionClicked event)
    {
        NPC npc = event.getMenuEntry().getNpc();
        if (npc != null || client.getTopLevelWorldView() == null)
        {
            return npc;
        }
        return client.getTopLevelWorldView().npcs().byIndex(event.getId());
    }
}
