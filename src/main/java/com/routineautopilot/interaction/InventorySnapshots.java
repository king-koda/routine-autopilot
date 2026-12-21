package com.routineautopilot.interaction;

import com.routineautopilot.model.RecordedItem;

import java.util.ArrayList;
import java.util.List;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;

public class InventorySnapshots
{
    public static List<RecordedItem> capture(ItemContainer container)
    {
        List<RecordedItem> items = new ArrayList<>();
        if (container == null)
        {
            return items;
        }
        for (Item item : container.getItems())
        {
            if (item != null && item.getId() > 0 && item.getQuantity() > 0)
            {
                items.add(new RecordedItem(item.getId(), item.getQuantity()));
            }
        }
        return items;
    }
}
