package com.routineautopilot.integration;

import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;
import com.google.common.hash.Hashing;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.events.PluginMessage;
import net.runelite.client.config.ConfigManager;

public class InventorySetupBridge
{
    private static final String NAMESPACE = "inventory-setups";
    private static final String CONFIG_GROUP = "inventorysetups";
    private final EventBus eventBus;
    private final ConfigManager configManager;
    private final Gson gson;
    private RoutineStep activeStep;
    private SetupContents savedContents;
    private int ticksSinceView;
    private final Set<Integer> missingItemIds = new HashSet<>();

    @Inject
    InventorySetupBridge(EventBus eventBus, ConfigManager configManager, Gson gson)
    {
        this.eventBus = eventBus;
        this.configManager = configManager;
        this.gson = gson;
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
            String nameHash = Hashing.murmur3_128().hashUnencodedChars(step.inventorySetupName).toString();
            String savedSetup = configManager.getConfiguration(CONFIG_GROUP, "setupsV3_" + nameHash);
            savedContents = parseSavedContents(savedSetup, step.inventorySetupName, gson);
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
        boolean isActiveSetupAvailable = step.inventorySetupName.equals(data.get("activeSetup"));
        if (!isActiveSetupAvailable && savedContents == null)
        {
            missingItemIds.clear();
            if (++ticksSinceView >= 10)
            {
                viewSetup(step.inventorySetupName);
            }
            return false;
        }
        if (!isActiveSetupAvailable)
        {
            inventory = savedContents.inventory;
            equipment = savedContents.equipment;
        }
        ticksSinceView = 0;
        Map<Integer, Integer> currentInventory = quantities(client.getItemContainer(InventoryID.INV));
        Map<Integer, Integer> currentEquipment = quantities(client.getItemContainer(InventoryID.WORN));
        if (currentInventory == null || currentEquipment == null)
        {
            return false;
        }
        Map<Integer, Integer> expectedInventory = quantities(inventory);
        Map<Integer, Integer> expectedEquipment = quantities(equipment);
        missingItemIds.clear();
        missingItemIds.addAll(findMissingItemIds(expectedInventory, expectedEquipment, currentInventory, currentEquipment));
        return missingItemIds.isEmpty();
    }

    static Set<Integer> findMissingItemIds(Map<Integer, Integer> expectedInventory, Map<Integer, Integer> expectedEquipment,
        Map<Integer, Integer> currentInventory, Map<Integer, Integer> currentEquipment)
    {
        Set<Integer> missingItemIds = new HashSet<>();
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
        return missingItemIds;
    }

    public Set<Integer> getMissingItemIds()
    {
        return new HashSet<>(missingItemIds);
    }

    public void reset()
    {
        activeStep = null;
        savedContents = null;
        ticksSinceView = 0;
        missingItemIds.clear();
    }

    private void viewSetup(String name)
    {
        ticksSinceView = 0;
        eventBus.post(new PluginMessage(NAMESPACE, "view", Map.of("setup", name)));
    }

    static class SetupContents
    {
        final List<Integer> inventory;
        final List<Integer> equipment;

        SetupContents(List<Integer> inventory, List<Integer> equipment)
        {
            this.inventory = inventory;
            this.equipment = equipment;
        }
    }

    static SetupContents parseSavedContents(String json, String expectedName, Gson gson)
    {
        if (json == null || json.isEmpty())
        {
            return null;
        }
        try
        {
            JsonObject setup = gson.fromJson(json, JsonObject.class);
            if (setup == null || !setup.has("name") || !expectedName.equals(setup.get("name").getAsString())
                || !setup.has("inv") || !setup.get("inv").isJsonArray()
                || !setup.has("eq") || !setup.get("eq").isJsonArray())
            {
                return null;
            }
            return new SetupContents(readItemIds(setup.getAsJsonArray("inv")), readItemIds(setup.getAsJsonArray("eq")));
        }
        catch (JsonParseException | IllegalStateException | UnsupportedOperationException | NumberFormatException exception)
        {
            return null;
        }
    }

    private static List<Integer> readItemIds(JsonArray slots)
    {
        List<Integer> ids = new ArrayList<>();
        for (JsonElement slot : slots)
        {
            if (slot != null && slot.isJsonObject() && slot.getAsJsonObject().has("id"))
            {
                ids.add(slot.getAsJsonObject().get("id").getAsInt());
            }
        }
        return ids;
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
