package com.routineautopilot.playback;

import com.routineautopilot.interaction.ActionText;
import com.routineautopilot.interaction.DialogueOutcomes;
import com.routineautopilot.interaction.InterfaceClosures;
import com.routineautopilot.interaction.InterfaceActionOutcomes;
import com.routineautopilot.interaction.InventoryActions;
import com.routineautopilot.interaction.InventoryChanges;
import com.routineautopilot.interaction.ItemInteractionOutcomes;
import com.routineautopilot.interaction.MovementActions;
import com.routineautopilot.interaction.NpcOutcomeMessages;
import com.routineautopilot.interaction.SceneTransitionObservation;
import com.routineautopilot.interaction.ShopWidgets;
import com.routineautopilot.interaction.SpellWidgets;
import com.routineautopilot.interaction.TeleportDiscontinuity;
import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.StepType;

import java.util.HashMap;
import java.util.Map;
import net.runelite.api.Client;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.NPC;
import net.runelite.api.TileObject;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.HitsplatApplied;
import net.runelite.api.events.WidgetLoaded;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.gameval.InterfaceID;

public class ActionConfirmation
{
    private static final int TELEPORT_LANDING_TOLERANCE = 20;
    private RoutineStep step;
    private Client client;
    private int npcIndex = -1;
    private String npcName;
    private int clickedItemId = -1;
    private String startingWidgetState;
    private WorldPoint startingLocation;
    private WorldPoint actionOrigin;
    private Map<Integer, Integer> startingInventory;
    private Map<Integer, Integer> startingEquipment;
    private String startingDialogue;
    private boolean hasHitTarget;
    private int expectedInterfaceGroup = -1;
    private boolean wasExpectedInterfaceOpen;
    private final TeleportDiscontinuity teleportMovement = new TeleportDiscontinuity();
    private final SceneTransitionObservation sceneTransition = new SceneTransitionObservation();
    private long teleportJumpTime;

    boolean isWaiting()
    {
        return step != null;
    }

    public void start(RoutineStep step, Client client, NPC npc)
    {
        start(step, client, npc, -1);
    }

    void start(RoutineStep step, Client client, NPC npc, int clickedItemId)
    {
        this.step = step;
        sceneTransition.start(MovementActions.isSceneEntrance(step));
        this.client = client;
        expectedInterfaceGroup = InterfaceActionOutcomes.expectedGroup(step);
        wasExpectedInterfaceOpen = expectedInterfaceGroup >= 0 && InterfaceClosures.isOpen(client, expectedInterfaceGroup);
        this.clickedItemId = clickedItemId;
        hasHitTarget = false;
        teleportMovement.reset();
        teleportJumpTime = 0;
        npcIndex = npc == null ? -1 : npc.getIndex();
        npcName = npc == null ? null : npc.getName();
        startingLocation = client.getLocalPlayer() == null ? null : client.getLocalPlayer().getWorldLocation();
        actionOrigin = startingLocation;
        if (SpellWidgets.isTeleportStep(step))
        {
            teleportMovement.observe(client);
        }
        startingInventory = inventoryContents(client.getItemContainer(InventoryID.INV));
        startingEquipment = inventoryContents(client.getItemContainer(InventoryID.WORN));
        if (ShopWidgets.isQuantitySelection(step))
        {
            startingWidgetState = widgetState(client, step.widgetId);
        }
        if (DialogueOutcomes.isDialogueChoice(step))
        {
            startingDialogue = DialogueOutcomes.dialogueText(client);
        }
    }

    void startDialogue(RoutineStep step, Client client, String previousDialogue)
    {
        start(step, client, null);
        startingDialogue = previousDialogue;
    }

    void clear()
    {
        sceneTransition.start(false);
        step = null;
        client = null;
        expectedInterfaceGroup = -1;
        wasExpectedInterfaceOpen = false;
        npcIndex = -1;
        npcName = null;
        clickedItemId = -1;
        startingWidgetState = null;
        startingLocation = null;
        actionOrigin = null;
        startingInventory = null;
        startingEquipment = null;
        startingDialogue = null;
        hasHitTarget = false;
        teleportMovement.reset();
        teleportJumpTime = 0;
    }

    void observeClientTeleportMovement()
    {
        if (SpellWidgets.isTeleportStep(step) && teleportMovement.observe(client))
        {
            teleportJumpTime = System.nanoTime();
        }
    }

    void observeSceneState(net.runelite.api.GameState state)
    {
        sceneTransition.observe(state);
    }

    public boolean confirmsNpcMessage(net.runelite.api.events.ChatMessage event)
    {
        return isNpcAction("Pickpocket") && NpcOutcomeMessages.isPickpocketSuccess(event, npcName);
    }

    public boolean confirmsHit(HitsplatApplied event)
    {
        boolean hitTarget = isNpcAction("Attack") && event.getActor() instanceof NPC
            && ((NPC) event.getActor()).getIndex() == npcIndex
            && event.getHitsplat() != null && event.getHitsplat().isMine()
            && event.getHitsplat().getAmount() > 0;
        if (!hitTarget)
        {
            return false;
        }
        hasHitTarget = true;
        return !step.waitForNpcDeath;
    }

    boolean confirmsNpcDeath(net.runelite.api.events.ActorDeath event)
    {
        return isNpcAction("Attack") && step.waitForNpcDeath && hasHitTarget
            && event.getActor() instanceof NPC && ((NPC) event.getActor()).getIndex() == npcIndex;
    }

    public boolean confirmsWidget(WidgetLoaded event)
    {
        if (step == null)
        {
            return false;
        }
        if (MovementActions.isObjectTransition(step))
        {
            return false;
        }
        if (SpellWidgets.isTeleportStep(step))
        {
            return false;
        }
        int group = event.getGroupId();
        if (expectedInterfaceGroup >= 0 && expectedInterfaceGroup == group
            && !wasExpectedInterfaceOpen && !isNpcAction("Attack"))
        {
            return true;
        }
        if (!isNpcAction("Attack") && step.resultWidgetGroup > 0 && step.resultWidgetGroup == group)
        {
            return true;
        }
        if (isNpcAction("Bank") || isNpcAction("Bank-bank"))
        {
            return group == InterfaceID.BANKMAIN;
        }
        if (isNpcAction("Trade") || isNpcAction("Trade with"))
        {
            return group == InterfaceID.SHOPMAIN;
        }
        if (isNpcAction("Talk-to") || isNpcAction("Talk"))
        {
            return group == InterfaceID.CHAT_LEFT || group == InterfaceID.CHATMENU
                || group == InterfaceID.CHAT_RIGHT || group == InterfaceID.OBJECTBOX;
        }
        return false;
    }

    boolean confirmsOpenedInterface()
    {
        return step != null && client != null && expectedInterfaceGroup >= 0 && !wasExpectedInterfaceOpen
            && !MovementActions.isObjectTransition(step) && !SpellWidgets.isTeleportStep(step)
            && !isNpcAction("Attack") && InterfaceClosures.isOpen(client, expectedInterfaceGroup);
    }

    boolean confirmsInventory(ItemContainer inventory)
    {
        if (step == null || inventory == null || isNpcAction("Pickpocket") || SpellWidgets.isTeleportStep(step) || ShopWidgets.isQuantitySelection(step) || isNpcAction("Attack") || isNpcAction("Talk-to")
            || isNpcAction("Talk") || isNpcAction("Trade") || isNpcAction("Trade with"))
        {
            return false;
        }
        if (MovementActions.isObjectTransition(step))
        {
            return false;
        }
        Map<Integer, Integer> currentInventory = inventoryContents(inventory);
        if (ItemInteractionOutcomes.isEquip(step) || ItemInteractionOutcomes.isUnequip(step))
        {
            return false;
        }
        if (ItemInteractionOutcomes.isGroundPickup(step))
        {
            return InventoryChanges.increasedBy(startingInventory, currentInventory, step.targetId, 1);
        }
        if (ItemInteractionOutcomes.isBankTransfer(step))
        {
            return ItemInteractionOutcomes.confirmsBankTransfer(step, startingInventory, currentInventory);
        }
        if (ShopWidgets.isPurchase(step))
        {
            if (client == null || !InterfaceClosures.isOpen(client, InterfaceID.SHOPMAIN))
            {
                return false;
            }
            int itemId = clickedItemId > 0 ? clickedItemId : step.widgetItemId;
            if (itemId <= 0)
            {
                itemId = findNamedItem(currentInventory, step.target);
            }
            int expectedQuantity = InventoryChanges.recordedPurchaseQuantity(step, itemId);
            return InventoryChanges.increasedBy(startingInventory, currentInventory, itemId, expectedQuantity);
        }
        if (InventoryActions.isDrop(step))
        {
            int itemId = clickedItemId > 0 ? clickedItemId : InventoryActions.getItemId(step);
            if (itemId <= 0 || startingInventory == null || !startingInventory.containsKey(itemId))
            {
                itemId = findNamedItem(startingInventory, step.target);
            }
            int expectedQuantity = InventoryChanges.recordedDropQuantity(step, itemId);
            return InventoryChanges.decreasedBy(startingInventory, currentInventory, itemId, expectedQuantity);
        }
        return InventoryChanges.matchesRecordedChange(step, startingInventory, currentInventory);
    }

    boolean confirmsEquipment(ItemContainer equipment)
    {
        if (step == null || equipment == null || startingEquipment == null)
        {
            return false;
        }
        int itemId = ItemInteractionOutcomes.itemId(step);
        Map<Integer, Integer> currentEquipment = inventoryContents(equipment);
        if (ItemInteractionOutcomes.isEquip(step))
        {
            return InventoryChanges.increased(startingEquipment, currentEquipment, itemId);
        }
        if (ItemInteractionOutcomes.isUnequip(step))
        {
            return InventoryChanges.decreased(startingEquipment, currentEquipment, itemId);
        }
        return false;
    }

    boolean confirmsObjectChange(TileObject object)
    {
        if (client == null || client.getGameState() != net.runelite.api.GameState.LOGGED_IN)
        {
            return false;
        }
        return step != null && step.type == StepType.OBJECT && !MovementActions.isObjectTransition(step)
            && step.location != null
            && object != null && object.getId() == step.targetId
            && step.location.matches(object.getWorldLocation());
    }

    boolean confirmsWidgetSelection()
    {
        if (step == null || !ShopWidgets.isQuantitySelection(step) || startingWidgetState == null)
        {
            return false;
        }
        String currentState = widgetState(client, step.widgetId);
        return currentState != null && !startingWidgetState.equals(currentState);
    }

    boolean confirmsDialogueAdvance()
    {
        return step != null && client != null && startingDialogue != null && !startingDialogue.isEmpty()
            && !startingDialogue.equals(DialogueOutcomes.dialogueText(client));
    }

    private String widgetState(Client client, int widgetId)
    {
        if (client == null)
        {
            return null;
        }
        net.runelite.api.widgets.Widget widget = client.getWidget(widgetId);
        if (widget == null || widget.isHidden())
        {
            return null;
        }
        return widget.getText() + "|" + widget.getTextColor() + "|" + widget.getSpriteId() + "|" + widget.getOpacity();
    }

    boolean confirmsSelection(Client client)
    {
        if (step == null || client.getSelectedWidget() == null)
        {
            return false;
        }
        // Selecting a spell only arms it. Its effect must be observed separately.
        if (SpellWidgets.isSpellStep(step))
        {
            return false;
        }
        return step.type == StepType.ITEM && "Use".equalsIgnoreCase(step.option)
            && step.actionItemId > 0 && client.getSelectedWidget().getItemId() == step.actionItemId;
    }

    boolean confirmsMovement(WorldPoint location)
    {
        if (step == null || startingLocation == null || location == null || isNpcAction("Attack"))
        {
            return false;
        }
        if (MovementActions.isNpcTravel(step) && step.resultLocation != null)
        {
            WorldPoint previousLocation = startingLocation;
            startingLocation = location;
            WorldPoint destination = step.resultLocation.toWorldPoint();
            boolean changedScene = previousLocation.getPlane() != location.getPlane()
                || previousLocation.distanceTo(location) > 8;
            return changedScene && destination.getPlane() == location.getPlane() && destination.distanceTo(location) <= 8;
        }
        if (MovementActions.isObjectTransition(step))
        {
            if (MovementActions.isSceneEntrance(step) && sceneTransition.isComplete()
                && client.getGameState() == net.runelite.api.GameState.LOGGED_IN)
            {
                return true;
            }
            WorldPoint previousLocation = startingLocation;
            startingLocation = location;
            boolean changedScene = previousLocation.getPlane() != location.getPlane()
                || previousLocation.distanceTo(location) > 3;
            return changedScene && MovementActions.reachedObjectDestination(step, actionOrigin, location);
        }
        // Compare consecutive ticks so ordinary walking cannot eventually look like a teleport.
        boolean changedPlane = startingLocation.getPlane() != location.getPlane();
        boolean jumped = changedPlane || startingLocation.distanceTo(location) > 3;
        startingLocation = location;
        if (SpellWidgets.isTeleportStep(step))
        {
            if (!jumped)
            {
                if (teleportJumpTime == 0 || System.nanoTime() - teleportJumpTime > 1_500_000_000L || actionOrigin == null
                    || actionOrigin.getPlane() != location.getPlane() || actionOrigin.equals(location))
                {
                    return false;
                }
                if (step.resultLocation == null)
                {
                    return actionOrigin.distanceTo(location) <= 3;
                }
                WorldPoint destination = step.resultLocation.toWorldPoint();
                return destination.getPlane() == location.getPlane() && destination.distanceTo(location) <= 1
                    && destination.distanceTo(location) < destination.distanceTo(actionOrigin);
            }
            if (step.resultLocation != null)
            {
                WorldPoint destination = step.resultLocation.toWorldPoint();
                return destination.getPlane() == location.getPlane()
                    && destination.distanceTo(location) <= TELEPORT_LANDING_TOLERANCE;
            }
            return true;
        }
        return (SpellWidgets.isSpellStep(step) || step.type == StepType.ITEM) && jumped;
    }

    private int findNamedItem(Map<Integer, Integer> inventory, String name)
    {
        if (inventory == null || name == null || client == null)
        {
            return -1;
        }
        for (int itemId : inventory.keySet())
        {
            String itemName = client.getItemDefinition(itemId).getName();
            if (ActionText.matches(name, itemName))
            {
                return itemId;
            }
        }
        return -1;
    }

    private boolean isNpcAction(String option)
    {
        return step != null && step.type == StepType.NPC && option.equalsIgnoreCase(step.option);
    }

    private Map<Integer, Integer> inventoryContents(ItemContainer container)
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
                quantities.merge(item.getId(), item.getQuantity(), Integer::sum);
            }
        }
        return quantities;
    }
}
