package com.routineautopilot.activities;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.IntFunction;
import net.runelite.api.Client;
import net.runelite.api.NPCComposition;
import net.runelite.api.gameval.DBTableID;
import net.runelite.api.gameval.VarbitID;

public class SailingBountyAssignments
{
    private static final int[] TASK_SLOT_VARBITS = {
        VarbitID.PORT_TASK_SLOT_0_ID, VarbitID.PORT_TASK_SLOT_1_ID,
        VarbitID.PORT_TASK_SLOT_2_ID, VarbitID.PORT_TASK_SLOT_3_ID, VarbitID.PORT_TASK_SLOT_4_ID
    };

    private int[] previousSlots;
    private final Map<Integer, Integer> pendingSlots = new LinkedHashMap<>();
    private final Map<Integer, String> targetsByTaskId = new LinkedHashMap<>();

    public static class Observation
    {
        public final Set<String> activeTargets;
        public final Set<String> newlyAcceptedTargets;

        Observation(Set<String> activeTargets, Set<String> newlyAcceptedTargets)
        {
            this.activeTargets = activeTargets;
            this.newlyAcceptedTargets = newlyAcceptedTargets;
        }
    }

    public Observation observe(Client client)
    {
        int[] slots = Arrays.stream(TASK_SLOT_VARBITS).map(client::getVarbitValue).toArray();
        return observe(slots, taskId -> readBountyTarget(client, taskId));
    }

    Observation observe(int[] slots, IntFunction<String> resolveTarget)
    {
        if (previousSlots != null)
        {
            for (int index = 0; index < slots.length; index++)
            {
                if (slots[index] == previousSlots[index])
                {
                    continue;
                }
                pendingSlots.remove(index);
                if (slots[index] > 0)
                {
                    pendingSlots.put(index, slots[index]);
                }
            }
        }
        previousSlots = Arrays.copyOf(slots, slots.length);

        Set<String> activeTargets = new LinkedHashSet<>();
        Set<String> newlyAcceptedTargets = new LinkedHashSet<>();
        for (int index = 0; index < slots.length; index++)
        {
            int taskId = slots[index];
            if (taskId <= 0)
            {
                continue;
            }
            String target = targetsByTaskId.get(taskId);
            if (target == null)
            {
                target = resolveTarget.apply(taskId);
                if (target != null)
                {
                    targetsByTaskId.put(taskId, target);
                }
            }
            if (target != null && !target.isBlank())
            {
                activeTargets.add(target);
                if (pendingSlots.containsKey(index))
                {
                    newlyAcceptedTargets.add(target);
                    pendingSlots.remove(index);
                }
            }
        }
        return new Observation(activeTargets, newlyAcceptedTargets);
    }

    private static String readBountyTarget(Client client, int taskId)
    {
        var rows = client.getDBRowsByValue(DBTableID.PortTask.ID, DBTableID.PortTask.COL_TASK_ID, 0, taskId);
        if (rows == null || rows.isEmpty())
        {
            return null;
        }
        Object[] targets = client.getDBTableField(rows.get(0), DBTableID.PortTask.COL_BOUNTY_TARGET_ALIVE, 0);
        if (targets == null || targets.length == 0 || !(targets[0] instanceof Integer))
        {
            return "";
        }
        int npcId = (Integer) targets[0];
        if (npcId <= 0)
        {
            return "";
        }
        NPCComposition npc = client.getNpcDefinition(npcId);
        return npc == null ? null : npc.getName();
    }

    public void reset()
    {
        previousSlots = null;
        pendingSlots.clear();
        targetsByTaskId.clear();
    }
}
