package com.routineautopilot.slayer;

import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.gameval.DBTableID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;

public class SlayerAssignments
{
    public static class Assignment
    {
        public final String name;
        final int remaining;

        Assignment(String name, int remaining)
        {
            this.name = name;
            this.remaining = remaining;
        }
    }

    private String previousAssignment;
    private boolean isInitialised;

    public boolean isNewAssignment(int targetId, int bossId, int remaining, int completed, int wildernessCompleted)
    {
        if (remaining <= 0)
        {
            previousAssignment = null;
            isInitialised = true;
            return false;
        }
        String identity = targetId + ":" + (targetId == 98 ? bossId : 0) + ":" + completed + ":" + wildernessCompleted;
        boolean isNew = isInitialised && !identity.equals(previousAssignment);
        previousAssignment = identity;
        isInitialised = true;
        return isNew;
    }

    public void reset()
    {
        previousAssignment = null;
        isInitialised = false;
    }

    public static Assignment read(Client client)
    {
        if (client.getGameState() != GameState.LOGGED_IN)
        {
            return null;
        }
        int remaining = client.getVarpValue(VarPlayerID.SLAYER_COUNT);
        if (remaining <= 0)
        {
            return null;
        }
        int target = client.getVarpValue(VarPlayerID.SLAYER_TARGET);
        int row;
        if (target == 98)
        {
            var rows = client.getDBRowsByValue(DBTableID.SlayerTaskSublist.ID,
                DBTableID.SlayerTaskSublist.COL_TASK_SUBTABLE_ID, 0,
                client.getVarbitValue(VarbitID.SLAYER_TARGET_BOSSID));
            if (rows.isEmpty())
            {
                return null;
            }
            Object[] tasks = client.getDBTableField(rows.get(0), DBTableID.SlayerTaskSublist.COL_TASK, 0);
            if (tasks.length == 0 || !(tasks[0] instanceof Integer))
            {
                return null;
            }
            row = (Integer) tasks[0];
        }
        else
        {
            var rows = client.getDBRowsByValue(DBTableID.SlayerTask.ID, DBTableID.SlayerTask.COL_ID, 0, target);
            if (rows.isEmpty())
            {
                return null;
            }
            row = rows.get(0);
        }
        Object[] names = client.getDBTableField(row, DBTableID.SlayerTask.COL_NAME_UPPERCASE, 0);
        if (names.length == 0 || !(names[0] instanceof String))
        {
            return null;
        }
        return new Assignment((String) names[0], remaining);
    }
}
