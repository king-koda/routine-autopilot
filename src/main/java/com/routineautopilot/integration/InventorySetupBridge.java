package com.routineautopilot.integration;

import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.InventoryID;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.events.PluginMessage;

public class InventorySetupBridge
{
    private static final String NAMESPACE = "inventory-setups";
    private final EventBus eventBus;
    private RoutineStep activeStep;
    private int ticksSinceView;
    private final Set<Integer> missingItemIds = new HashSet<>();

    @Inject
    InventorySetupBridge(EventBus eventBus)
    {
        this.eventBus = eventBus;
    }

    public List<String> getSetupNames()
    {
        List<String> names = new ArrayList<>();
        Map<String, Object> data = new HashMap<>();
        data.put("setups", names);
        eventBus.post(new PluginMessage(NAMESPACE, "get-setups", data));
        return names;
    }

    public boolean check(RoutineStep step, Client client)
    {
        if (step == null || step.type != StepType.LOAD_SETUP || step.inventorySetupName == null)
        {
            reset();
            return false;
        }
        if (activeStep != step)
        {
            reset();
            activeStep = step;
            viewSetup(step.inventorySetupName);
            return false;
        }
        List<Integer> inventory = new ArrayList<>();
        List<Integer> equipment = new ArrayList<>();
        Map<String, Object> data = new HashMap<>();
        data.put("inventoryItemIds", inventory);
        data.put("equipmentItemIds", equipment);
        data.put("additionalItemIds", new ArrayList<Integer>());
        eventBus.post(new PluginMessage(NAMESPACE, "get-active-setup-contents", data));
        if (!step.inventorySetupName.equals(data.get("activeSetup")))
        {
            missingItemIds.clear();
            if (++ticksSinceView >= 10)
            {
                viewSetup(step.inventorySetupName);
            }
            return false;
        }
        ticksSinceView = 0;
        Map<Integer, Integer> currentInventory = quantities(client.getItemContainer(InventoryID.INVENTORY));
        Map<Integer, Integer> currentEquipment = quantities(client.getItemContainer(InventoryID.EQUIPMENT));
        if (currentInventory == null || currentEquipment == null)
        {
            return false;
        }
        Map<Integer, Integer> expectedInventory = quantities(inventory);
        Map<Integer, Integer> expectedEquipment = quantities(equipment);
        missingItemIds.clear();
        Map<Integer, Integer> owned = new HashMap<>(currentInventory);
        currentEquipment.forEach((id, count) -> owned.merge(id, count, Integer::sum));
        Map<Integer, Integer> required = new HashMap<>(expectedInventory);
        expectedEquipment.forEach((id, count) -> required.merge(id, count, Integer::sum));
        required.forEach((id, count) ->
        {
            if (owned.getOrDefault(id, 0) < count)
            {
                missingItemIds.add(id);
            }
        });
        return expectedInventory.equals(currentInventory) && expectedEquipment.equals(currentEquipment);
    }

    public Set<Integer> getMissingItemIds()
    {
        return new HashSet<>(missingItemIds);
    }

    public void reset()
    {
        activeStep = null;
        ticksSinceView = 0;
        missingItemIds.clear();
    }

    private void viewSetup(String name)
    {
        ticksSinceView = 0;
        eventBus.post(new PluginMessage(NAMESPACE, "view", Map.of("setup", name)));
    }

    static Map<Integer, Integer> quantities(List<Integer> ids)
    {
        Map<Integer, Integer> quantities = new HashMap<>();
        for (Integer id : ids)
        {
            if (id != null && id > 0)
            {
                quantities.merge(id, 1, Integer::sum);
            }
        }
        return quantities;
    }

    private Map<Integer, Integer> quantities(ItemContainer container)
    {
        if (container == null)
        {
            return null;
        }
        Map<Integer, Integer> quantities = new HashMap<>();
        for (Item item : container.getItems())
        {
            if (item != null && item.getId() > 0 && item.getQuantity() > 0)
            {
                quantities.merge(item.getId(), 1, Integer::sum);
            }
        }
        return quantities;
    }
}
