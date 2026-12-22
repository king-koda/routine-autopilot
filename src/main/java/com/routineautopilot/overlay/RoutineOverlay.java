package com.routineautopilot.overlay;

import com.routineautopilot.RoutineAutopilotPlugin;
import com.routineautopilot.RoutineAutopilotConfig;
import com.routineautopilot.interaction.KillTargetMatcher;
import com.routineautopilot.interaction.SceneTargetMatcher;
import com.routineautopilot.interaction.SceneTargets;
import com.routineautopilot.interaction.SpellWidgets;
import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.RoutineCondition;
import com.routineautopilot.model.StepType;
import com.routineautopilot.playback.UpcomingRoute;
import com.routineautopilot.routing.SceneRouteFinder;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.awt.Shape;
import java.util.ArrayList;
import java.util.List;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.NPC;
import net.runelite.api.Perspective;
import net.runelite.api.Point;
import net.runelite.api.TileObject;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.coords.WorldArea;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.outline.ModelOutlineRenderer;

public class RoutineOverlay extends Overlay
{
    private static final Color ROUTE_COLOR = new Color(255, 190, 65, 220);
    private static final Color[] CONDITION_COLORS = {
        new Color(255, 190, 65), new Color(75, 210, 255), new Color(235, 110, 220),
        new Color(100, 230, 145), new Color(170, 145, 255), new Color(255, 125, 95)
    };
    private final Client client;
    private final RoutineAutopilotPlugin plugin;
    private final RoutineAutopilotConfig config;
    private final ModelOutlineRenderer modelOutlineRenderer;
    private final SceneRouteFinder routeFinder = new SceneRouteFinder();
    private WorldPoint cachedStart;
    private WorldArea cachedTarget;
    private int cachedGoalDistance;
    private int cachedBaseX;
    private int cachedBaseY;
    private long cacheTime;
    private List<WorldPoint> cachedPath = new ArrayList<>();

    @Inject
    RoutineOverlay(Client client, RoutineAutopilotPlugin plugin, RoutineAutopilotConfig config,
        ModelOutlineRenderer modelOutlineRenderer)
    {
        this.client = client;
        this.plugin = plugin;
        this.config = config;
        this.modelOutlineRenderer = modelOutlineRenderer;
        setPosition(OverlayPosition.DYNAMIC);
        setLayer(OverlayLayer.ABOVE_SCENE);
    }

    @Override
    public Dimension render(Graphics2D graphics)
    {
        long startTime = plugin.getPerformanceDiagnostics().start();
        try
        {
            return renderGuidance(graphics);
        }
        finally
        {
            plugin.getPerformanceDiagnostics().finish("Scene overlay", startTime, 8);
        }
    }

    private Dimension renderGuidance(Graphics2D graphics)
    {
        if (client.getGameState() != GameState.LOGGED_IN || client.getTopLevelWorldView() == null)
        {
            return null;
        }
        if (plugin.isRecordingActive())
        {
            RoutineStep recent = plugin.getRecentRecordingClick();
            if (config.showRecordedSceneHistory())
            {
                drawRecordingHistory(graphics, recent);
            }
            drawRecordingFeedback(graphics, recent);
            return null;
        }
        RoutineStep currentStep = plugin.getGuide().getCurrentStep();
        if (currentStep != null && currentStep.type == StepType.IF_CONDITION)
        {
            if (config.showConditionAreas())
            {
                drawConditionLocations(graphics, currentStep.condition, 0);
            }
            drawPlayerLines(graphics, ConditionInstructions.lines(currentStep.condition, this::conditionName));
            return null;
        }
        UpcomingRoute route = plugin.getGuide().getUpcomingRoute();
        if (route.interaction == null && route.destinations.isEmpty())
        {
            if (currentStep != null && currentStep.requiresManualResolution)
            {
                drawPlayerLabel(graphics, currentStep);
            }
            return null;
        }
        graphics.setColor(ROUTE_COLOR);
        graphics.setStroke(new BasicStroke(3));
        if (currentStep != null && currentStep.type == StepType.KILL_NPCS)
        {
            drawKillTargets(graphics, currentStep);
            return null;
        }
        if (currentStep != null && currentStep.type == StepType.GROUND_ITEM)
        {
            plugin.drawGroundItemOutlines(currentStep.targetId, modelOutlineRenderer, ROUTE_COLOR);
            graphics.setColor(ROUTE_COLOR);
            graphics.setStroke(new BasicStroke(3));
            List<WorldPoint> locations = plugin.getGroundItemLocations(currentStep.targetId);
            for (WorldPoint location : locations)
            {
                drawClickTile(graphics, location, SceneLabels.actionText(currentStep));
            }
            if (locations.isEmpty())
            {
                drawPlayerLabel(graphics, currentStep);
            }
            return null;
        }
        NPC npc = route.interaction != null && route.interaction.type == StepType.NPC
            ? findNpc(route.interaction) : null;
        boolean isGroundInteraction = route.interaction != null && route.interaction.type == StepType.GROUND_ITEM;
        if (!isGroundInteraction || !route.destinations.isEmpty())
        {
            drawRoute(graphics, route, npc);
        }
        if (!isGroundInteraction)
        {
            drawInteraction(graphics, route.interaction, npc);
        }
        WorldPoint interactionLocation = npc != null ? npc.getWorldLocation()
            : route.interaction != null && route.interaction.type == StepType.OBJECT && route.interaction.location != null
                ? route.interaction.location.toWorldPoint() : null;
        if ((currentStep != null && currentStep.requiresManualResolution)
            || !InteractionLabelDistance.isNearTarget(
                client.getLocalPlayer() == null ? null : client.getLocalPlayer().getWorldLocation(), interactionLocation))
        {
            drawPlayerLabel(graphics, currentStep);
        }
        return null;
    }

    private void drawRecordingHistory(Graphics2D graphics, RoutineStep recent)
    {
        if (client.getLocalPlayer() == null || client.getLocalPlayer().getWorldLocation() == null)
        {
            return;
        }
        WorldPoint player = client.getLocalPlayer().getWorldLocation();
        graphics.setStroke(new BasicStroke(2));
        graphics.setColor(new Color(255, 190, 65, 150));
        List<RoutineStep> steps = plugin.getRecordedPreviewSteps();
        WorldPoint previousLocation = null;
        for (int index = 0; index < steps.size(); index++)
        {
            RoutineStep step = steps.get(index);
            if (SpellWidgets.isTeleportStep(step)
                || step.type == StepType.WORLD_HOP || step.resultLocation != null)
            {
                previousLocation = null;
                continue;
            }
            if (!isRecordedSceneClick(step))
            {
                continue;
            }
            if (step.location == null)
            {
                previousLocation = null;
                continue;
            }
            WorldPoint location = step.location.toWorldPoint();
            if (location.getPlane() != player.getPlane())
            {
                previousLocation = null;
                continue;
            }
            if (previousLocation != null)
            {
                drawSegment(graphics, previousLocation, location);
            }
            previousLocation = location;
            if (step == recent || LocalPoint.fromWorld(client, location) == null)
            {
                continue;
            }
            String label = SceneLabels.recordedAction(index + 1, SceneLabels.actionText(step));
            if (step.type == StepType.WALK)
            {
                drawClickTile(graphics, location, label);
            }
            else
            {
                drawInteraction(graphics, step, step.type == StepType.NPC ? findNpc(step) : null, label);
            }
        }
    }

    private boolean isRecordedSceneClick(RoutineStep step)
    {
        return step.type == StepType.WALK || step.type == StepType.NPC
            || step.type == StepType.OBJECT || step.type == StepType.GROUND_ITEM;
    }

    private void drawRecordingFeedback(Graphics2D graphics, RoutineStep step)
    {
        if (step == null)
        {
            return;
        }
        graphics.setColor(ROUTE_COLOR);
        graphics.setStroke(new BasicStroke(3));
        List<RoutineStep> steps = plugin.getRecordedPreviewSteps();
        int index = steps.indexOf(step);
        int stepNumber = index < 0 ? steps.size() + 1 : index + 1;
        String label = SceneLabels.recordedAction(stepNumber, SceneLabels.actionText(step));
        NPC npc = step.type == StepType.NPC ? findNpc(step) : null;
        if (step.type == StepType.NPC || step.type == StepType.OBJECT || step.type == StepType.GROUND_ITEM)
        {
            drawInteraction(graphics, step, npc, label);
        }
        else if (step.type == StepType.WALK && step.location != null)
        {
            drawClickTile(graphics, step.location.toWorldPoint(), label);
        }
        drawPlayerText(graphics, label);
    }

    private void drawKillTargets(Graphics2D graphics, RoutineStep step)
    {
        if (client.getLocalPlayer() == null || client.getLocalPlayer().getWorldLocation() == null)
        {
            return;
        }
        WorldPoint playerLocation = client.getLocalPlayer().getWorldLocation();
        int remaining = step.useSlayerRemaining ? plugin.getGuide().getSlayerRemaining()
            : Math.max(0, step.requiredKills - plugin.getGuide().getKillCount());
        if (remaining == 0)
        {
            if (step.requiresManualResolution)
            {
                drawPlayerLabel(graphics, step);
            }
            return;
        }
        drawPlayerText(graphics, SceneLabels.playerText(step, KillTargetMatcher.countLabel(step.target, remaining)));
        for (NPC npc : client.getTopLevelWorldView().npcs())
        {
            if (npc == null || npc.isDead() || npc.getWorldLocation() == null
                || npc.getWorldLocation().getPlane() != playerLocation.getPlane()
                || npc.getWorldLocation().distanceTo(playerLocation) > 12
                || !KillTargetMatcher.matches(step, npc.getId(), npc.getName()))
            {
                continue;
            }
            Shape outline = npc.getConvexHull();
            if (outline == null)
            {
                outline = npc.getCanvasTilePoly();
            }
            if (outline == null)
            {
                continue;
            }
            graphics.setColor(ROUTE_COLOR);
            graphics.draw(outline);
            Rectangle bounds = outline.getBounds();
            SceneLabels.drawCentered(graphics, "Attack", (int) bounds.getCenterX(),
                bounds.y - graphics.getFontMetrics().getHeight() - 4);
        }
    }

    private void drawRoute(Graphics2D graphics, UpcomingRoute route, NPC npc)
    {
        if (client.getLocalPlayer() == null || client.getLocalPlayer().getWorldLocation() == null)
        {
            return;
        }
        WorldPoint start = client.getLocalPlayer().getWorldLocation();
        WorldArea destination = null;
        int goalDistance = 0;
        if (route.requiredClick != null)
        {
            destination = new WorldArea(route.requiredClick.toWorldPoint(), 1, 1);
        }
        else if (npc != null)
        {
            destination = npc.getWorldArea();
            goalDistance = 1;
        }
        else if (!route.destinations.isEmpty())
        {
            WorldPoint visibleDestination = visibleWalkingDestination(route);
            if (visibleDestination != null)
            {
                destination = new WorldArea(visibleDestination, 1, 1);
            }
        }
        else if (route.interaction != null && route.interaction.location != null)
        {
            destination = new WorldArea(route.interaction.location.toWorldPoint(), 1, 1);
            goalDistance = 1;
        }
        if (destination == null || start.getPlane() != destination.getPlane())
        {
            return;
        }
        List<WorldPoint> path = pathToDestination(start, destination, goalDistance);
        if (path.isEmpty())
        {
            // Outside the loaded scene or without a walkable route, show the destination direction.
            drawSegment(graphics, start, destination.toWorldPoint());
            if (!route.destinations.isEmpty())
            {
                drawClickTile(graphics, destination.toWorldPoint());
            }
            return;
        }
        for (int index = 1; index < path.size(); index++)
        {
            drawSegment(graphics, path.get(index - 1), path.get(index));
        }
        if (route.requiredClick != null)
        {
            drawClickTile(graphics, route.requiredClick.toWorldPoint());
        }
        else if (!route.destinations.isEmpty() && path.size() > 1)
        {
            drawClickTile(graphics, path.get(Math.min(8, path.size() - 1)));
        }
        if (route.requiredClick == null && npc != null && npc.getWorldLocation() != null && !path.isEmpty())
        {
            drawSegment(graphics, path.get(path.size() - 1), npc.getWorldLocation());
        }
    }

    private WorldPoint visibleWalkingDestination(UpcomingRoute route)
    {
        for (int index = route.destinations.size() - 1; index >= 0; index--)
        {
            WorldPoint destination = route.destinations.get(index).toWorldPoint();
            if (destination.getPlane() == client.getTopLevelWorldView().getPlane() && LocalPoint.fromWorld(client, destination) != null)
            {
                return destination;
            }
        }
        return null;
    }

    private void drawClickTile(Graphics2D graphics, WorldPoint location)
    {
        drawClickTile(graphics, location, "Click");
    }

    private void drawClickTile(Graphics2D graphics, WorldPoint location, String label)
    {
        LocalPoint local = LocalPoint.fromWorld(client, location);
        Polygon tile = local == null ? null : Perspective.getCanvasTilePoly(client, local);
        if (tile == null)
        {
            return;
        }
        graphics.draw(tile);
        Rectangle bounds = tile.getBounds();
        SceneLabels.drawCentered(graphics, label, (int) bounds.getCenterX(),
            bounds.y - graphics.getFontMetrics().getHeight() - 4);
    }

    private List<WorldPoint> pathToDestination(WorldPoint start, WorldArea target, int goalDistance)
    {
        int baseX = client.getTopLevelWorldView().getBaseX();
        int baseY = client.getTopLevelWorldView().getBaseY();
        long now = System.currentTimeMillis();
        boolean isCacheValid = start.equals(cachedStart) && isSameArea(target, cachedTarget)
            && goalDistance == cachedGoalDistance && baseX == cachedBaseX && baseY == cachedBaseY
            && now - cacheTime < 2000;
        if (!isCacheValid)
        {
            long startTime = plugin.getPerformanceDiagnostics().start();
            try
            {
                cachedPath = routeFinder.findPath(client.getTopLevelWorldView(), start, target, goalDistance);
            }
            finally
            {
                plugin.getPerformanceDiagnostics().finish("Route calculation", startTime, 5);
            }
            cachedStart = start;
            cachedTarget = target;
            cachedGoalDistance = goalDistance;
            cachedBaseX = baseX;
            cachedBaseY = baseY;
            cacheTime = now;
        }
        return cachedPath;
    }

    private boolean isSameArea(WorldArea first, WorldArea second)
    {
        return second != null && first.getX() == second.getX() && first.getY() == second.getY()
            && first.getWidth() == second.getWidth() && first.getHeight() == second.getHeight()
            && first.getPlane() == second.getPlane();
    }

    private void drawSegment(Graphics2D graphics, WorldPoint start, WorldPoint end)
    {
        if (!config.showRouteLines())
        {
            return;
        }
        LocalPoint startLocal = LocalPoint.fromWorld(client, start);
        LocalPoint endLocal = LocalPoint.fromWorld(client, end);
        if (startLocal == null || endLocal == null)
        {
            return;
        }
        drawLine(graphics, Perspective.localToMinimap(client, startLocal),
            Perspective.localToMinimap(client, endLocal));
        drawLine(graphics, Perspective.localToCanvas(client, startLocal, client.getTopLevelWorldView().getPlane()),
            Perspective.localToCanvas(client, endLocal, client.getTopLevelWorldView().getPlane()));
    }

    private void drawLine(Graphics2D graphics, Point start, Point end)
    {
        if (start != null && end != null)
        {
            graphics.drawLine(start.getX(), start.getY(), end.getX(), end.getY());
        }
    }

    private void drawInteraction(Graphics2D graphics, RoutineStep step, NPC npc)
    {
        drawInteraction(graphics, step, npc, null);
    }

    private void drawInteraction(Graphics2D graphics, RoutineStep step, NPC npc, String recordedLabel)
    {
        if (step == null)
        {
            return;
        }
        if (step.type == StepType.NPC)
        {
            if (npc != null)
            {
                Shape outline = npc.getConvexHull();
                if (outline == null)
                {
                    outline = npc.getCanvasTilePoly();
                }
                if (outline != null)
                {
                    graphics.draw(outline);
                }
                String action = "Talk-to".equalsIgnoreCase(step.option) ? "Talk" : step.option;
                String label = action + " " + npc.getName();
                if (outline != null)
                {
                    Rectangle bounds = outline.getBounds();
                    SceneLabels.drawCentered(graphics, recordedLabel == null ? label : recordedLabel, (int) bounds.getCenterX(),
                        bounds.y - graphics.getFontMetrics().getHeight() - 4);
                }
                return;
            }
        }
        TileObject object = SceneTargets.findObject(client, step);
        if (object != null && object.getClickbox() != null)
        {
            Shape clickbox = object.getClickbox();
            graphics.draw(clickbox);
            Rectangle bounds = clickbox.getBounds();
            SceneLabels.drawCentered(graphics, recordedLabel == null ? SceneLabels.actionText(step) : recordedLabel, (int) bounds.getCenterX(),
                bounds.y - graphics.getFontMetrics().getHeight() - 4);
            return;
        }
        if (step.location == null || step.location.plane != client.getTopLevelWorldView().getPlane())
        {
            return;
        }
        LocalPoint local = LocalPoint.fromWorld(client, step.location.toWorldPoint());
        Polygon tile = local == null ? null : Perspective.getCanvasTilePoly(client, local);
        if (tile != null)
        {
            graphics.draw(tile);
            Rectangle bounds = tile.getBounds();
            SceneLabels.drawCentered(graphics, recordedLabel == null ? SceneLabels.actionText(step) : recordedLabel,
                (int) bounds.getCenterX(), bounds.y - graphics.getFontMetrics().getHeight() - 4);
        }
    }

    private void drawPlayerLabel(Graphics2D graphics, RoutineStep step)
    {
        if (client.getLocalPlayer() == null || step == null)
        {
            return;
        }
        drawPlayerText(graphics, SceneLabels.playerText(step, SceneLabels.actionText(step)));
    }

    private void drawPlayerText(Graphics2D graphics, String text)
    {
        if (text == null || text.isEmpty())
        {
            return;
        }
        drawPlayerLines(graphics, List.of(text));
    }

    private void drawPlayerLines(Graphics2D graphics, List<String> lines)
    {
        if (client.getLocalPlayer() == null)
        {
            return;
        }
        Polygon playerTile = client.getLocalPlayer().getCanvasTilePoly();
        if (playerTile == null)
        {
            return;
        }
        Rectangle bounds = playerTile.getBounds();
        int top = bounds.y + bounds.height + 4;
        int lineHeight = graphics.getFontMetrics().getHeight() + 5;
        for (String line : lines)
        {
            SceneLabels.drawCentered(graphics, line, (int) bounds.getCenterX(), top);
            top += lineHeight;
        }
    }

    private String conditionName(RoutineCondition.Kind kind, int id)
    {
        if (id < 0)
        {
            return null;
        }
        switch (kind)
        {
            case INVENTORY_ITEM:
            case EQUIPMENT_ITEM:
            case BANK_ITEM:
                net.runelite.api.ItemComposition item = client.getItemDefinition(id);
                return item == null ? null : item.getName();
            case NPC_NEAR:
                net.runelite.api.NPCComposition npc = client.getNpcDefinition(id);
                return npc == null ? null : npc.getName();
            case OBJECT_NEAR:
                net.runelite.api.ObjectComposition object = client.getObjectDefinition(id);
                return object == null ? null : object.getName();
            case INTERFACE_OPEN:
                return "Interface " + id;
            default:
                return null;
        }
    }

    private int drawConditionLocations(Graphics2D graphics, RoutineCondition condition, int locationIndex)
    {
        if (condition == null)
        {
            return locationIndex;
        }
        if (condition.kind == RoutineCondition.Kind.LOCATION)
        {
            Color color = CONDITION_COLORS[locationIndex % CONDITION_COLORS.length];
            if (condition.plane == client.getTopLevelWorldView().getPlane())
            {
                drawLocationRadius(graphics, condition, color, locationIndex + 1);
            }
            return locationIndex + 1;
        }
        if (condition.isGroup() && condition.children != null)
        {
            for (RoutineCondition child : condition.children)
            {
                locationIndex = drawConditionLocations(graphics, child, locationIndex);
            }
        }
        return locationIndex;
    }

    private void drawLocationRadius(Graphics2D graphics, RoutineCondition condition, Color color, int number)
    {
        int radius = Math.max(0, Math.min(32, condition.radius));
        Graphics2D locationGraphics = (Graphics2D) graphics.create();
        try
        {
            locationGraphics.setStroke(new BasicStroke(2));
            for (int x = -radius; x <= radius; x++)
            {
                for (int y = -radius; y <= radius; y++)
                {
                    // WorldPoint distance uses the square (Chebyshev) radius.
                    if (!isConditionRadiusEdge(x, y, radius))
                    {
                        continue;
                    }
                    Polygon tile = conditionTile(condition.x + x, condition.y + y, condition.plane);
                    if (tile != null)
                    {
                        locationGraphics.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 45));
                        locationGraphics.fill(tile);
                        locationGraphics.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 175));
                        locationGraphics.draw(tile);
                    }
                }
            }
            Polygon center = conditionTile(condition.x, condition.y, condition.plane);
            if (center != null)
            {
                locationGraphics.setColor(color);
                locationGraphics.fill(center);
                Rectangle bounds = center.getBounds();
                SceneLabels.drawCentered(locationGraphics, number + " · r=" + radius,
                    (int) bounds.getCenterX(), bounds.y - locationGraphics.getFontMetrics().getHeight() - 4, color);
            }
        }
        finally
        {
            locationGraphics.dispose();
        }
    }

    private Polygon conditionTile(int x, int y, int plane)
    {
        LocalPoint local = LocalPoint.fromWorld(client, new WorldPoint(x, y, plane));
        return local == null ? null : Perspective.getCanvasTilePoly(client, local);
    }

    static boolean isConditionRadiusEdge(int offsetX, int offsetY, int radius)
    {
        return radius >= 0 && Math.max(Math.abs(offsetX), Math.abs(offsetY)) == radius;
    }

    private NPC findNpc(RoutineStep step)
    {
        return SceneTargetMatcher.findNpc(client, step);
    }
}
