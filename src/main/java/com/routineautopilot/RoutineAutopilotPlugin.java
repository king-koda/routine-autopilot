package com.routineautopilot;

import com.routineautopilot.diagnostics.PerformanceDiagnostics;
import com.routineautopilot.interaction.SceneSelection;
import com.routineautopilot.integration.InventorySetupBridge;
import com.routineautopilot.integration.ActiveSetupChanges;
import com.routineautopilot.integration.InventorySetupSections;
import com.routineautopilot.conditions.ConditionEvaluator;
import com.routineautopilot.conditions.ConditionEvents;
import com.routineautopilot.conditions.RoutineSuggestionMatches;
import com.routineautopilot.conditions.RoutineStartActions;
import com.routineautopilot.ui.RoutineSuggestionPopup;
import com.routineautopilot.ui.RoutineNavigationIcon;
import com.routineautopilot.interaction.DialogueKeyboard;
import com.routineautopilot.interaction.DialogueOutcomes;
import com.routineautopilot.interaction.SceneTargetMatcher;
import com.routineautopilot.model.ConditionalBlocks;
import com.routineautopilot.model.LoopRangeEdits;
import com.routineautopilot.model.Routine;
import com.routineautopilot.model.RoutineCategory;
import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.SavedImport;
import com.routineautopilot.model.SelectedNpc;
import com.routineautopilot.model.StepType;
import com.routineautopilot.overlay.ItemHighlightOverlay;
import com.routineautopilot.overlay.GroundItemHighlights;
import com.routineautopilot.overlay.RoutineOverlay;
import com.routineautopilot.playback.RoutineGuide;
import com.routineautopilot.recording.RoutineRecorder;
import com.routineautopilot.recording.StepClassifier;
import com.routineautopilot.sharing.GitHubRoutineCatalog;
import com.routineautopilot.sharing.RoutineShareCodec;
import com.routineautopilot.sharing.RoutineDependencies;
import com.routineautopilot.sharing.RoutineStore;
import com.routineautopilot.ui.RoutineCollections;
import com.routineautopilot.ui.RoutinePanel;
import com.routineautopilot.ui.RoutineStepIcons;
import com.routineautopilot.ui.SidebarIcon;
import com.routineautopilot.ui.StepOrder;

import com.google.gson.Gson;
import com.google.inject.Provides;
import java.util.List;
import javax.inject.Inject;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.overlay.OverlayManager;

@PluginDescriptor(name = "Routine Autopilot", description = "Record routines and follow visual guidance", tags = {"routine", "guide", "farming"})
public class RoutineAutopilotPlugin extends Plugin
{
    private final GroundItemHighlights groundItemHighlights = new GroundItemHighlights();

    public List<net.runelite.api.coords.WorldPoint> getGroundItemLocations(int itemId)
    {
        return groundItemHighlights.getLocations(itemId);
    }

    public void drawGroundItemOutlines(int itemId, net.runelite.client.ui.overlay.outline.ModelOutlineRenderer renderer,
        java.awt.Color color)
    {
        groundItemHighlights.drawOutlines(itemId, renderer, color);
    }
    @Inject private Client client;
    @Inject private ClientThread clientThread;
    @Inject private net.runelite.client.input.KeyManager keyManager;
    @Inject private ClientToolbar toolbar;
    @Inject private OverlayManager overlayManager;
    @Inject private ConfigManager configManager;
    @Inject private RoutineAutopilotConfig config;
    @Inject private Gson gson;
    @Inject private GitHubRoutineCatalog githubRoutineCatalog;
    @Inject private RoutineOverlay overlay;
    @Inject private ItemHighlightOverlay itemOverlay;
    @Inject private RoutineStepIcons stepIcons;
    @Inject private InventorySetupBridge inventorySetupBridge;
    @Inject private net.runelite.client.game.ItemManager itemManager;

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(RoutineAutopilotPlugin.class);
    private final PerformanceDiagnostics performanceDiagnostics =
        new PerformanceDiagnostics(() -> config != null && config.performanceDiagnostics(), log::info);

    public PerformanceDiagnostics getPerformanceDiagnostics()
    {
        return performanceDiagnostics;
    }

    private final RoutineRecorder recorder = new RoutineRecorder();
    private final ActiveSetupChanges activeSetupChanges = new ActiveSetupChanges();
    private int lastRecordingPreviewSize = -1;
    private volatile javax.swing.JDialog routineSuggestionPrompt;
    private volatile List<Routine> suggestionRoutines = java.util.Collections.emptyList();
    private final RoutineSuggestionMatches suggestionMatches = new RoutineSuggestionMatches();
    private final java.util.Map<String, Long> lastActionSuggestions = new java.util.HashMap<>();
    private static final long ACTION_SUGGESTION_COOLDOWN_MS = 30_000;
    private final DialogueKeyboard dialogueKeyboard = new DialogueKeyboard(
        selection -> clientThread.invokeLater(() -> handleDialogueKey(selection)));
    private final ConditionEvents conditionEvents = new ConditionEvents();
    private RoutineGuide guide = new RoutineGuide(() -> config.walkingClickTolerance(), conditionEvents,
        () -> config.teleportDiagnostics());
    private final java.util.Map<String, SuggestedActionProgress> suggestedActionProgress = new java.util.HashMap<>();
    private final java.util.concurrent.atomic.AtomicBoolean isPanelRefreshQueued =
        new java.util.concurrent.atomic.AtomicBoolean();
    private RoutineStore store;
    private volatile SavedImport previewImport;
    private RoutinePanel panel;
    private NavigationButton navigation;
    private Routine replacementRoutine;
    private int replacementIndex = -1;
    private volatile java.util.function.Consumer<SelectedNpc> npcSelection;
    private volatile java.util.function.BiConsumer<Integer, String> objectSelection;
    private volatile java.util.function.Consumer<net.runelite.api.coords.WorldPoint> tileSelection;
    private volatile java.util.function.Consumer<Integer> soundSelection;
    private boolean isInsertingSteps;
    private boolean isRecordingSubroutine;

    @Provides
    RoutineAutopilotConfig provideConfig(ConfigManager configManager)
    {
        return configManager.getConfig(RoutineAutopilotConfig.class);
    }

    @Override
    protected void startUp()
    {
        keyManager.registerKeyListener(dialogueKeyboard);
        store = new RoutineStore(configManager, gson);
        guide.setSubroutineLookup(this::findLinkedSubroutine);
        panel = new RoutinePanel(this);
        navigation = NavigationButton.builder().tooltip("Routine Autopilot")
            .icon(RoutineNavigationIcon.create()).priority(7).panel(panel).build();
        toolbar.addNavigation(navigation);
        overlayManager.add(overlay);
        overlayManager.add(itemOverlay);
        refreshPanel();
    }

    @Override
    protected void shutDown()
    {
        groundItemHighlights.clear();
        keyManager.unregisterKeyListener(dialogueKeyboard);
        dialogueKeyboard.update(client, false);
        npcSelection = null;
        objectSelection = null;
        soundSelection = null;
        conditionEvents.clear();
        tileSelection = null;
        toolbar.removeNavigation(navigation);
        overlayManager.remove(overlay);
        overlayManager.remove(itemOverlay);
        recorder.stop();
        guide.stop();
        closeRoutineSuggestionPrompt();
        suggestionMatches.reset();
        lastActionSuggestions.clear();
    }

    public boolean shouldShowCategoryNames()
    {
        return config.showCategoryNames();
    }

    @Subscribe
    public void onConfigChanged(net.runelite.client.events.ConfigChanged event)
    {
        if ("routineautopilot".equals(event.getGroup())
            && ("showCategoryNames".equals(event.getKey()) || "routines".equals(event.getKey())))
        {
            refreshPanel();
        }
    }

    public RoutineGuide getGuide()
    {
        return guide;
    }

    public RoutineStepIcons getStepIcons()
    {
        return stepIcons;
    }

    public InventorySetupBridge getInventorySetupBridge()
    {
        return inventorySetupBridge;
    }

    public List<String> getInventorySetupNames()
    {
        return inventorySetupBridge.getSetupNames();
    }

    public java.util.Map<String, String> getInventorySetupCategories()
    {
        // Inventory Setups' message API supplies names only. Its saved sections are read when available.
        String sections = configManager.getConfiguration("inventorysetups", "sections");
        return InventorySetupSections.categoriesBySetup(sections, gson);
    }

    public boolean isSelectingTile()
    {
        return tileSelection != null;
    }

    public void beginTileSelection(java.util.function.Consumer<net.runelite.api.coords.WorldPoint> selection)
    {
        clientThread.invokeLater(() ->
        {
            tileSelection = selection;
            refreshPanel();
        });
    }

    public void cancelTileSelection()
    {
        clientThread.invokeLater(() ->
        {
            java.util.function.Consumer<net.runelite.api.coords.WorldPoint> selection = tileSelection;
            tileSelection = null;
            refreshPanel();
            if (selection != null)
            {
                SwingUtilities.invokeLater(() -> selection.accept(null));
            }
        });
    }

    private boolean handleTileSelection(MenuOptionClicked event)
    {
        java.util.function.Consumer<net.runelite.api.coords.WorldPoint> selection = tileSelection;
        if (selection == null)
        {
            return false;
        }
        event.consume();
        if (event.getMenuAction() != net.runelite.api.MenuAction.WALK || SceneSelection.selectedTile(client) == null)
        {
            return true;
        }
        net.runelite.api.coords.WorldPoint location = SceneSelection.selectedTile(client).getWorldLocation();
        tileSelection = null;
        refreshPanel();
        SwingUtilities.invokeLater(() -> selection.accept(location));
        return true;
    }

    public boolean isSelectingNpc()
    {
        return npcSelection != null;
    }

    public boolean isSelectingObject()
    {
        return objectSelection != null;
    }

    public boolean isSelectingSound()
    {
        return soundSelection != null;
    }

    public void captureNextSound(java.util.function.Consumer<Integer> selection)
    {
        clientThread.invokeLater(() ->
        {
            soundSelection = selection;
            refreshPanel();
        });
    }

    public void cancelSoundSelection()
    {
        clientThread.invokeLater(() ->
        {
            soundSelection = null;
            refreshPanel();
        });
    }

    private void observeSound(int soundId)
    {
        if (client.getGameState() != GameState.LOGGED_IN || soundId < 0)
        {
            return;
        }
        conditionEvents.recordSound(soundId);
        java.util.function.Consumer<Integer> selection = soundSelection;
        if (selection != null)
        {
            soundSelection = null;
            refreshPanel();
            SwingUtilities.invokeLater(() -> selection.accept(soundId));
        }
    }

    @Subscribe
    public void onSoundEffectPlayed(net.runelite.api.events.SoundEffectPlayed event)
    {
        observeSound(event.getSoundId());
    }

    @Subscribe
    public void onAreaSoundEffectPlayed(net.runelite.api.events.AreaSoundEffectPlayed event)
    {
        observeSound(event.getSoundId());
    }

    public void beginObjectSelection(java.util.function.BiConsumer<Integer, String> selection)
    {
        clientThread.invokeLater(() ->
        {
            objectSelection = selection;
            refreshPanel();
        });
    }

    public void cancelObjectSelection()
    {
        clientThread.invokeLater(() ->
        {
            java.util.function.BiConsumer<Integer, String> selection = objectSelection;
            objectSelection = null;
            refreshPanel();
            if (selection != null)
            {
                SwingUtilities.invokeLater(() -> selection.accept(null, null));
            }
        });
    }

    private boolean handleObjectSelection(MenuOptionClicked event)
    {
        java.util.function.BiConsumer<Integer, String> selection = objectSelection;
        if (selection == null)
        {
            return false;
        }
        event.consume();
        if (StepClassifier.classify(event.getMenuAction()) != StepType.OBJECT || event.getId() < 0)
        {
            return true;
        }
        int objectId = event.getId();
        String objectName = net.runelite.client.util.Text.removeTags(event.getMenuTarget());
        objectSelection = null;
        refreshPanel();
        SwingUtilities.invokeLater(() -> selection.accept(objectId, objectName));
        return true;
    }

    public void beginNpcSelection(java.util.function.Consumer<SelectedNpc> selection)
    {
        clientThread.invokeLater(() ->
        {
            npcSelection = selection;
            refreshPanel();
        });
    }

    public void cancelNpcSelection()
    {
        clientThread.invokeLater(() ->
        {
            java.util.function.Consumer<SelectedNpc> selection = npcSelection;
            npcSelection = null;
            refreshPanel();
            if (selection != null)
            {
                SwingUtilities.invokeLater(() -> selection.accept(null));
            }
        });
    }

    private boolean handleNpcSelection(MenuOptionClicked event)
    {
        java.util.function.Consumer<SelectedNpc> selection = npcSelection;
        if (selection == null)
        {
            return false;
        }
        event.consume();
        if (StepClassifier.classify(event.getMenuAction()) != StepType.NPC
            || client.getTopLevelWorldView() == null)
        {
            return true;
        }
        net.runelite.api.NPC npc = SceneTargetMatcher.clickedNpc(client, event);
        if (npc == null || npc.getName() == null)
        {
            return true;
        }
        SelectedNpc selected = new SelectedNpc(npc.getId(), npc.getName());
        npcSelection = null;
        refreshPanel();
        SwingUtilities.invokeLater(() -> selection.accept(selected));
        return true;
    }

    public List<Routine> getRoutines()
    {
        return store.load();
    }

    public List<RoutineCategory> getCategories()
    {
        return store.loadCategories();
    }

    public GitHubRoutineCatalog getMarketplaceCatalog()
    {
        return githubRoutineCatalog;
    }

    public boolean ensureMarketplaceConsent(java.awt.Component parent)
    {
        String hasAccepted = configManager.getConfiguration("routineautopilot", "githubMarketplaceConsent");
        if (!"true".equals(hasAccepted))
        {
            int result = JOptionPane.showConfirmDialog(parent,
                "The marketplace connects directly to GitHub to search public submissions. "
                    + "GitHub receives your IP address as part of the connection. Searches run locally. "
                    + "Routine Autopilot does not collect or publish your IP address. Continue?",
                "GitHub marketplace connection", JOptionPane.YES_NO_OPTION, JOptionPane.INFORMATION_MESSAGE);
            if (result != JOptionPane.YES_OPTION)
            {
                return false;
            }
            configManager.setConfiguration("routineautopilot", "githubMarketplaceConsent", true);
        }
        return true;
    }

    public String exportRoutine(Routine routine)
    {
        return exportCollection(java.util.Collections.singletonList(routine), store.loadCategories());
    }

    public String exportCollection(List<Routine> routines, List<RoutineCategory> categories)
    {
        List<Routine> included = RoutineDependencies.includeLinkedSubroutines(routines, store.load());
        return RoutineShareCodec.exportCollection(included, categories, gson);
    }

    public void importRoutine(String share)
    {
        clientThread.invokeLater(() ->
        {
            try
            {
                RoutineShareCodec.ImportedCollection imported = RoutineShareCodec.importCollection(share, gson);
                SwingUtilities.invokeLater(() ->
                {
                    String name = (String) JOptionPane.showInputDialog(null, "Import name:", "Save Import",
                        JOptionPane.PLAIN_MESSAGE, null, null, null);
                    if (name == null || name.trim().isEmpty())
                    {
                        return;
                    }
                    clientThread.invokeLater(() ->
                    {
                        SavedImport saved = new SavedImport();
                        saved.id = java.util.UUID.randomUUID().toString();
                        saved.name = name.trim();
                        saved.createdAt = System.currentTimeMillis();
                        saved.routines.addAll(imported.routines);
                        saved.categories.addAll(imported.categories);
                        List<SavedImport> imports = store.loadImports();
                        imports.add(saved);
                        store.saveImports(imports);
                        refreshPanel();
                    });
                });
            }
            catch (IllegalArgumentException exception)
            {
                showMessage(exception.getMessage());
            }
        });
    }

    public List<SavedImport> getSavedImports()
    {
        return store.loadImports();
    }

    private Routine findLinkedSubroutine(String id)
    {
        SavedImport currentImport = previewImport;
        List<Routine> routines = currentImport == null ? store.load() : currentImport.routines;
        return routines.stream().filter(routine -> routine.isSubroutine && java.util.Objects.equals(routine.id, id))
            .findFirst().orElse(null);
    }

    public boolean isImportPreview()
    {
        return previewImport != null;
    }

    public void startImportPreview(SavedImport saved, Routine routine)
    {
        clientThread.invokeLater(() ->
        {
            recorder.stop();
            clearReplacement();
            previewImport = saved;
            guide.start(routine);
            refreshPanel();
        });
    }

    public void deleteImportedRoutine(String importId, String routineId)
    {
        clientThread.invokeLater(() ->
        {
            List<SavedImport> imports = store.loadImports();
            SavedImport saved = imports.stream().filter(entry -> java.util.Objects.equals(entry.id, importId))
                .findFirst().orElse(null);
            if (saved == null)
            {
                return;
            }
            Routine referencingRoutine = saved.routines.stream()
                .filter(routine -> !java.util.Objects.equals(routine.id, routineId))
                .filter(routine -> routine.steps.stream().anyMatch(step -> step.type == StepType.SUBROUTINE_LINK
                    && java.util.Objects.equals(step.linkedSubroutineId, routineId)))
                .findFirst().orElse(null);
            if (referencingRoutine != null)
            {
                showMessage("This entry is linked from " + referencingRoutine.name + ". Delete the referencing entry first.");
                return;
            }
            saved.routines.removeIf(routine -> java.util.Objects.equals(routine.id, routineId));
            store.saveImports(imports);
            refreshPanel();
        });
    }

    public void updateImport(String id, boolean isFavourite, boolean isOpened, boolean isDeleted)
    {
        clientThread.invokeLater(() ->
        {
            List<SavedImport> imports = store.loadImports();
            for (SavedImport saved : imports)
            {
                if (!java.util.Objects.equals(saved.id, id))
                {
                    continue;
                }
                if (isDeleted)
                {
                    imports.remove(saved);
                    break;
                }
                if (isOpened)
                {
                    saved.usageCount++;
                    saved.lastUsedAt = System.currentTimeMillis();
                }
                else
                {
                    saved.isFavourite = isFavourite;
                }
                break;
            }
            store.saveImports(imports);
            if (!isOpened)
            {
                refreshPanel();
            }
        });
    }

    public void consumeImport(String id)
    {
        clientThread.invokeLater(() ->
        {
            List<SavedImport> imports = store.loadImports();
            SavedImport selected = imports.stream().filter(saved -> java.util.Objects.equals(saved.id, id))
                .findFirst().orElse(null);
            if (selected == null)
            {
                return;
            }
            List<Routine> routines = store.load();
            List<RoutineCategory> categories = store.loadCategories();
            categories.addAll(selected.categories);
            for (Routine routine : selected.routines)
            {
                routine.createdAt = System.currentTimeMillis();
                routine.position = routines.size();
                routines.add(routine);
            }
            store.saveCategories(categories);
            store.save(routines);
            imports.remove(selected);
            store.saveImports(imports);
            refreshPanel();
        });
    }

    public net.runelite.client.game.ItemManager getItemManager()
    {
        return itemManager;
    }

    public void saveCategory(String categoryId, String name, SidebarIcon.Symbol icon, int itemIconId)
    {
        saveCategory(categoryId, name, icon, itemIconId, null);
    }

    public void saveCategory(String categoryId, String name, SidebarIcon.Symbol icon, int itemIconId,
        Boolean isSubroutineCategory)
    {
        clientThread.invokeLater(() ->
        {
            List<RoutineCategory> categories = store.loadCategories();
            RoutineCategory category = categories.stream().filter(item -> item.id.equals(categoryId)).findFirst().orElse(null);
            if (category == null)
            {
                category = new RoutineCategory();
                category.id = java.util.UUID.randomUUID().toString();
                category.isSubroutineCategory = isSubroutineCategory;
                categories.add(category);
            }
            category.name = name;
            category.icon = icon == null ? null : icon.name();
            category.itemIconId = itemIconId;
            store.saveCategories(categories);
            refreshPanel();
        });
    }

    public void deleteCategory(String categoryId)
    {
        clientThread.invokeLater(() ->
        {
            List<RoutineCategory> categories = store.loadCategories();
            categories.removeIf(category -> category.id.equals(categoryId));
            List<Routine> routines = store.load();
            for (Routine routine : RoutineCollections.inCategory(routines, categoryId))
            {
                RoutineCollections.move(routines, routine, null, null, true);
            }
            store.save(routines);
            store.saveCategories(categories);
            refreshPanel();
        });
    }

    public void moveRoutine(String routineId, String categoryId, String targetId, boolean isAfter, boolean isSubroutineDestination)
    {
        clientThread.invokeLater(() ->
        {
            List<Routine> routines = store.load();
            Routine moved = routines.stream().filter(routine -> routine.id.equals(routineId)).findFirst().orElse(null);
            if (!RoutineCollections.canMove(routines, store.loadCategories(), moved, categoryId, targetId,
                isSubroutineDestination))
            {
                return;
            }
            RoutineCollections.move(routines, moved, categoryId, targetId, isAfter);
            store.save(routines);
            refreshPanel();
        });
    }

    public void startRecording()
    {
        startRecording(false);
    }

    public void startRecording(boolean isSubroutine)
    {
        clientThread.invokeLater(() ->
        {
            if (client.getGameState() != GameState.LOGGED_IN)
            {
                showMessage("Log in before recording.");
                return;
            }
            guide.stop();
            clearReplacement();
            isRecordingSubroutine = isSubroutine;
            recorder.start(client, isSubroutine);
            refreshPanel();
        });
    }

    public boolean isReplacingRemainder()
    {
        return replacementRoutine != null && !isInsertingSteps;
    }

    public boolean isRecordingSubroutine()
    {
        return isRecordingSubroutine;
    }

    public boolean isRecordingPaused()
    {
        return recorder.isPaused();
    }

    public boolean isRecordingActive()
    {
        return recorder.isRecording();
    }

    public Routine getRecordingPreview()
    {
        return recorder.getPreview();
    }

    public RoutineStep getRecentRecordingClick()
    {
        return recorder.getRecentClick();
    }

    public boolean isRecordedStep(RoutineStep step)
    {
        return recorder.isRecorded(step);
    }

    public List<RoutineStep> getRecordedPreviewSteps()
    {
        return recorder.getPreviewSteps();
    }

    public boolean isRecordingDraft(Routine routine)
    {
        return routine != null && recorder.getDraft() == routine;
    }

    public void toggleRecordingPause()
    {
        clientThread.invokeLater(() ->
        {
            if (!recorder.isRecording())
            {
                return;
            }
            if (recorder.isPaused())
            {
                if (!ConditionalBlocks.hasValidConditions(recorder.getDraft().steps))
                {
                    showMessage("Add at least one valid condition to each IF block before resuming.");
                    return;
                }
                recorder.resume();
            }
            else
            {
                recorder.pause();
            }
            refreshPanel();
        });
    }

    public boolean isRecordingInsertedSteps()
    {
        return isInsertingSteps;
    }

    public void recordAfterStep(Routine routine, int index)
    {
        clientThread.invokeLater(() ->
        {
            if (isRecordingDraft(routine) && client.getGameState() == GameState.LOGGED_IN
                && index >= 0 && index < routine.steps.size())
            {
                if (!ConditionalBlocks.hasValidConditions(routine.steps))
                {
                    showMessage("Add at least one valid condition to each IF block before resuming.");
                    return;
                }
                recorder.resumeAt(index + 1);
                refreshPanel();
                return;
            }
            if (client.getGameState() != GameState.LOGGED_IN || guide.getRoutine() != routine
                || index < 0 || index >= routine.steps.size())
            {
                showMessage("Log in and select a valid step before recording.");
                return;
            }
            guide.stop();
            replacementRoutine = routine;
            replacementIndex = index + 1;
            isInsertingSteps = true;
            recorder.start(client);
            refreshPanel();
        });
    }

    public void recordInsertedStepsInPlayback(Routine routine, int insertionIndex)
    {
        clientThread.invokeLater(() ->
        {
            if (isRecordingDraft(routine) && client.getGameState() == GameState.LOGGED_IN)
            {
                if (!ConditionalBlocks.hasValidConditions(routine.steps))
                {
                    showMessage("Add at least one valid condition to each IF block before resuming.");
                    return;
                }
                recorder.resumeAt(insertionIndex);
                refreshPanel();
                return;
            }
            if (client.getGameState() != GameState.LOGGED_IN || guide.getRoutine() != routine || insertionIndex < 0
                || insertionIndex > routine.steps.size())
            {
                showMessage("Log in and select a valid insertion point.");
                return;
            }
            guide.stop();
            replacementRoutine = routine;
            replacementIndex = insertionIndex;
            isInsertingSteps = true;
            recorder.start(client);
            refreshPanel();
        });
    }

    public void deleteRoutineStep(Routine routine, int index)
    {
        clientThread.invokeLater(() ->
        {
            if (index < 0 || index >= routine.steps.size())
            {
                return;
            }
            StepType type = routine.steps.get(index).type;
            if (type == StepType.END_IF)
            {
                return;
            }
            int pairedIndex = type == StepType.IF_CONDITION ? ConditionalBlocks.matchingEnd(routine.steps, index) : -1;
            if (type == StepType.IF_CONDITION && pairedIndex < 0)
            {
                showMessage("This conditional block has an unmatched marker.");
                return;
            }
            int firstIndex = pairedIndex < 0 ? index : Math.min(index, pairedIndex);
            int lastIndex = pairedIndex < 0 ? index : Math.max(index, pairedIndex);
            boolean isRemovingSuggestionCondition = firstIndex == 0 && pairedIndex >= 0
                && routine.steps.get(0).type == StepType.IF_CONDITION
                && RoutineSuggestionMatches.suggestionTrigger(routine) == Routine.SuggestionTrigger.CONDITION
                && routine.suggestWhen == null;
            java.util.function.IntConsumer onRemoved = removedIndex ->
            {
                if (guide.getRoutine() == routine)
                {
                    guide.onStepRemoved(removedIndex);
                }
            };
            LoopRangeEdits.removeStepAndEmptyLoops(routine.steps, lastIndex, onRemoved);
            if (firstIndex != lastIndex)
            {
                LoopRangeEdits.removeStepAndEmptyLoops(routine.steps, firstIndex, onRemoved);
            }
            if (isRemovingSuggestionCondition)
            {
                routine.suggestionTrigger = Routine.SuggestionTrigger.FIRST_ACTION;
            }
            replaceSavedRoutine(routine);
            refreshPanel();
        });
    }

    public void insertConditionalBlockAfter(Routine routine, int index, RoutineStep condition, Runnable onInserted)
    {
        clientThread.invokeLater(() ->
        {
            if (index < -1 || index >= routine.steps.size() || condition.type != StepType.IF_CONDITION)
            {
                return;
            }
            boolean hasCurrentStep = guide.getRoutine() == routine && guide.getCurrentStep() != null;
            RoutineStep end = new RoutineStep();
            end.type = StepType.END_IF;
            LoopRangeEdits.insertSteps(routine.steps, index + 1, java.util.Arrays.asList(condition, end));
            if (hasCurrentStep && guide.getStepIndex() > index)
            {
                guide.jumpToStep(guide.getStepIndex() + 2);
            }
            // The editor saves the block only after its condition is valid.
            SwingUtilities.invokeLater(onInserted);
            refreshPanel();
        });
    }

    public void readPlayerLocation(java.util.function.Consumer<net.runelite.api.coords.WorldPoint> callback)
    {
        clientThread.invokeLater(() ->
        {
            net.runelite.api.coords.WorldPoint location = client.getLocalPlayer() == null
                ? null : client.getLocalPlayer().getWorldLocation();
            SwingUtilities.invokeLater(() -> callback.accept(location));
        });
    }

    public void extractSubroutine(Routine source, int startIndex, int endIndex, String name, String categoryId,
        java.util.function.Consumer<Routine> callback)
    {
        clientThread.invokeLater(() ->
        {
            if (name == null || name.trim().isEmpty() || startIndex < 0 || endIndex < startIndex
                || endIndex >= source.steps.size())
            {
                return;
            }
            Routine subroutine = new Routine();
            subroutine.id = java.util.UUID.randomUUID().toString();
            subroutine.name = name.trim();
            subroutine.createdAt = System.currentTimeMillis();
            subroutine.isSubroutine = true;
            subroutine.categoryId = categoryId;
            List<RoutineStep> selectedSteps = source.steps.subList(startIndex, endIndex + 1);
            subroutine.steps = new java.util.ArrayList<>(java.util.Arrays.asList(
                gson.fromJson(gson.toJson(selectedSteps), RoutineStep[].class)));
            com.routineautopilot.model.RoutineTimerReferences.copyReferencedTimers(
                java.util.Collections.singletonList(source), subroutine.steps, subroutine);
            List<Routine> routines = store.load();
            routines.add(subroutine);
            store.save(routines);
            refreshPanel();
            SwingUtilities.invokeLater(() -> callback.accept(subroutine));
        });
    }

    public void insertSubroutineAfter(Routine routine, int insertionIndex, Routine subroutine, boolean isLinked)
    {
        clientThread.invokeLater(() ->
        {
            if (insertionIndex < 0 || insertionIndex > routine.steps.size() || routine.id.equals(subroutine.id))
            {
                return;
            }
            List<Routine> library = store.load();
            List<Routine> dependencies;
            try
            {
                dependencies = RoutineDependencies.includeLinkedSubroutines(
                    java.util.Collections.singletonList(subroutine), library);
            }
            catch (IllegalArgumentException exception)
            {
                showMessage(exception.getMessage());
                return;
            }
            if (isLinked && dependencies.stream().anyMatch(dependency -> java.util.Objects.equals(dependency.id, routine.id)))
            {
                showMessage("This link would create a circular subroutine reference.");
                return;
            }
            List<RoutineStep> steps;
            if (isLinked)
            {
                RoutineStep link = new RoutineStep();
                link.type = com.routineautopilot.model.StepType.SUBROUTINE_LINK;
                link.linkedSubroutineId = subroutine.id;
                link.linkedSubroutineName = subroutine.name;
                steps = java.util.Collections.singletonList(link);
            }
            else
            {
                steps = RoutineDependencies.copyExpandedSteps(subroutine, library, gson);
                com.routineautopilot.model.RoutineTimerReferences.copyReferencedTimers(
                    dependencies, steps, routine);
            }
            LoopRangeEdits.insertSteps(routine.steps, insertionIndex, steps);
            if (guide.getRoutine() == routine && guide.getStepIndex() >= insertionIndex)
            {
                guide.jumpToStep(guide.getStepIndex() + steps.size());
            }
            replaceSavedRoutine(routine);
            refreshPanel();
        });
    }

    public void moveEditedStep(Routine routine, int sourceIndex, int insertionIndex)
    {
        clientThread.invokeLater(() ->
        {
            List<RoutineStep> reordered = new java.util.ArrayList<>(routine.steps);
            if (StepOrder.move(reordered, sourceIndex, insertionIndex) < 0)
            {
                return;
            }
            if (!ConditionalBlocks.isBalanced(reordered))
            {
                showMessage("Keep each IF and End IF paired when moving steps.");
                return;
            }
            RoutineStep currentStep = guide.getRoutine() == routine ? guide.getCurrentStep() : null;
            if (!LoopRangeEdits.preserveLoopStartsAfterReorder(routine.steps, reordered))
            {
                showMessage("Keep each loop start before its end and avoid crossing loop ranges.");
                return;
            }
            routine.steps.clear();
            routine.steps.addAll(reordered);
            if (currentStep != null)
            {
                guide.jumpToStep(routine.steps.indexOf(currentStep));
            }
            replaceSavedRoutine(routine);
            refreshPanel();
        });
    }

    public void insertStepAfter(Routine routine, int index, RoutineStep step)
    {
        insertStepAfter(routine, index, step, null);
    }

    public void insertStepAfter(Routine routine, int index, RoutineStep step, Runnable onInserted)
    {
        clientThread.invokeLater(() ->
        {
            if (step == null || index < -1 || index >= routine.steps.size())
            {
                return;
            }
            LoopRangeEdits.insertSteps(routine.steps, index + 1, java.util.Collections.singletonList(step));
            if (guide.getRoutine() == routine && guide.getCurrentStep() != null && guide.getStepIndex() > index)
            {
                guide.jumpToStep(guide.getStepIndex() + 1);
            }
            replaceSavedRoutine(routine);
            if (onInserted != null)
            {
                SwingUtilities.invokeLater(onInserted);
            }
            refreshPanel();
        });
    }

    public void recordFrom(Routine routine, int index)
    {
        clientThread.invokeLater(() ->
        {
            if (client.getGameState() != GameState.LOGGED_IN || index < 0 || index >= routine.steps.size())
            {
                showMessage("Log in and select a valid step before recording.");
                return;
            }
            guide.stop();
            replacementRoutine = routine;
            replacementIndex = index;
            recorder.start(client);
            refreshPanel();
        });
    }

    public void startGuideFrom(Routine routine, int index)
    {
        clientThread.invokeLater(() ->
        {
            previewImport = null;
            recorder.stop();
            clearReplacement();
            recordRoutineUse(routine);
            guide.startFrom(routine, index);
            refreshPanel();
        });
    }

    public void stageLeadingSuggestionCondition(Routine routine, Runnable onStaged)
    {
        clientThread.invokeLater(() ->
        {
            boolean wasInserted = ConditionalBlocks.setLeadingCondition(routine.steps, routine.suggestWhen);
            if (wasInserted && guide.getRoutine() == routine && guide.getCurrentStep() != null)
            {
                guide.jumpToStep(guide.getStepIndex() + 1);
            }
            SwingUtilities.invokeLater(onStaged);
        });
    }

    public void discardLeadingSuggestionBlock(Routine routine)
    {
        clientThread.invokeLater(() ->
        {
            int endIndex = ConditionalBlocks.matchingEnd(routine.steps, 0);
            if (endIndex < 0)
            {
                return;
            }
            routine.steps.remove(endIndex);
            routine.steps.remove(0);
            if (guide.getRoutine() == routine && guide.getCurrentStep() != null)
            {
                guide.jumpToStep(Math.max(0, guide.getStepIndex() - 1));
            }
            refreshPanel();
        });
    }

    public void saveLeadingSuggestionCondition(Routine routine, com.routineautopilot.model.RoutineCondition condition)
    {
        clientThread.invokeLater(() ->
        {
            if (condition == null || !condition.isValid(0) || routine.steps == null || routine.steps.isEmpty())
            {
                return;
            }
            ConditionalBlocks.setLeadingCondition(routine.steps, condition);
            if (guide.getRoutine() == routine && guide.getCurrentStep() != null)
            {
                guide.jumpToStep(0);
            }
            routine.suggestWhen = null;
            routine.isSuggestionConditionSetupPending = false;
            routine.suggestionTrigger = Routine.SuggestionTrigger.CONDITION;
            routine.isSuggestionEnabled = true;
            routine.isSuggestionSilenced = false;
            replaceSavedRoutine(routine);
            refreshPanel();
        });
    }

    public void saveEditedRoutine(Routine routine)
    {
        clientThread.invokeLater(() ->
        {
            replaceSavedRoutine(routine);
            if (guide.getRoutine() == routine)
            {
                guide.getTimers().register(routine);
            }
            if (guide.getRoutine() != null && guide.getRoutine() != routine && guide.getRoutine().id.equals(routine.id))
            {
                guide.stop();
            }
            refreshPanel();
        });
    }

    public void saveKillStep(Routine routine, RoutineStep original, RoutineStep killStep)
    {
        clientThread.invokeLater(() ->
        {
            int index = routine.steps.indexOf(original);
            if (index < 0 || killStep.type != StepType.KILL_NPCS
                || !(original.type == StepType.KILL_NPCS
                    || com.routineautopilot.interaction.KillTargetMatcher.isAttackStep(original)))
            {
                return;
            }
            killStep.condition = original.condition;
            routine.steps.set(index, killStep);
            replaceSavedRoutine(routine);
            refreshPanel();
        });
    }

    public void saveRoutineMetadata(Routine routine)
    {
        clientThread.invokeLater(() ->
        {
            if (routine.categoryId != null && store.loadCategories().stream().noneMatch(category ->
                category.id.equals(routine.categoryId) && category.isAvailableFor(routine.isSubroutine)))
            {
                routine.categoryId = null;
            }
            replaceSavedRoutine(routine);
            refreshPanel();
        });
    }

    private void replaceSavedRoutine(Routine routine)
    {
        if (isRecordingDraft(routine))
        {
            return;
        }
        if (!ConditionalBlocks.hasValidConditions(routine.steps))
        {
            showMessage("Add at least one valid condition to each IF block before saving.");
            return;
        }
        List<Routine> routines = store.load();
        for (int index = 0; index < routines.size(); index++)
        {
            if (routines.get(index).id.equals(routine.id))
            {
                routines.set(index, routine);
                store.save(routines);
                return;
            }
        }
    }

    private void clearReplacement()
    {
        replacementRoutine = null;
        replacementIndex = -1;
        isInsertingSteps = false;
        isRecordingSubroutine = false;
    }

    public void finishRecording(String name)
    {
        clientThread.invokeLater(() ->
        {
            recorder.observeDialogue(client);
            Routine draft = recorder.getDraft();
            if (draft != null && !ConditionalBlocks.hasValidConditions(draft.steps))
            {
                showMessage("Add at least one valid condition to each IF block before saving.");
                return;
            }
            Routine routine = recorder.stop();
            if (routine == null)
            {
                return;
            }
            if (routine.steps.isEmpty())
            {
                resumeAfterInsertion();
                clearReplacement();
                showMessage("No interactions were recorded.");
                refreshPanel();
                return;
            }
            if (replacementRoutine != null)
            {
                Routine original = replacementRoutine;
                com.routineautopilot.model.RoutineTimerReferences.copyReferencedTimers(
                    java.util.Collections.singletonList(routine), routine.steps, original);
                if (isInsertingSteps)
                {
                    LoopRangeEdits.insertSteps(original.steps, replacementIndex, routine.steps);
                    int insertedIndex = replacementIndex;
                    replaceSavedRoutine(original);
                    clearReplacement();
                    guide.startFrom(original, insertedIndex);
                    refreshPanel();
                    return;
                }
                original.steps = new java.util.ArrayList<>(original.steps.subList(0, replacementIndex));
                original.steps.addAll(routine.steps);
                replaceSavedRoutine(original);
                clearReplacement();
                refreshPanel();
                return;
            }
            routine.name = name;
            routine.createdAt = System.currentTimeMillis();
            routine.isSubroutine = isRecordingSubroutine;
            if (!routine.isSubroutine)
            {
                RoutineAutopilotConfig.DefaultSuggestionAction defaultAction = config.defaultSuggestionAction();
                boolean isDisabledByDefault = defaultAction == RoutineAutopilotConfig.DefaultSuggestionAction.NEVER;
                routine.suggestionTrigger = isDisabledByDefault
                    ? Routine.SuggestionTrigger.NEVER : Routine.SuggestionTrigger.FIRST_ACTION;
                routine.isSuggestionSilenced = isDisabledByDefault;
                routine.isSuggestionConditionSetupPending =
                    defaultAction == RoutineAutopilotConfig.DefaultSuggestionAction.CONDITION;
            }
            isRecordingSubroutine = false;
            List<Routine> routines = store.load();
            routines.add(routine);
            RoutineCollections.move(routines, routine, null, null, true);
            store.save(routines);
            refreshPanel();
        });
    }

    public void discardRecording()
    {
        clientThread.invokeLater(() ->
        {
            recorder.stop();
            resumeAfterInsertion();
            clearReplacement();
            refreshPanel();
        });
    }

    private void resumeAfterInsertion()
    {
        if (isInsertingSteps && replacementRoutine != null)
        {
            guide.startFrom(replacementRoutine, Math.max(0, replacementIndex - 1));
        }
    }

    public void startGuide(Routine routine)
    {
        clientThread.invokeLater(() ->
        {
            previewImport = null;
            recorder.stop();
            clearReplacement();
            recordRoutineUse(routine);
            guide.start(routine);
            refreshPanel();
        });
    }

    private void recordRoutineUse(Routine routine)
    {
        routine.usageCount++;
        routine.lastUsedAt = System.currentTimeMillis();
        replaceSavedRoutine(routine);
    }

    public void toggleRoutineLoop(Routine routine)
    {
        clientThread.invokeLater(() ->
        {
            List<Routine> routines = store.load();
            for (Routine saved : routines)
            {
                if (saved.id.equals(routine.id))
                {
                    saved.isLooping = !saved.isLooping;
                    routine.isLooping = saved.isLooping;
                    if (guide.getRoutine() != null && saved.id.equals(guide.getRoutine().id))
                    {
                        guide.getRoutine().isLooping = saved.isLooping;
                    }
                    store.save(routines);
                    refreshPanel();
                    return;
                }
            }
        });
    }

    public void toggleFavourite(Routine routine)
    {
        clientThread.invokeLater(() ->
        {
            List<Routine> routines = store.load();
            for (Routine saved : routines)
            {
                if (saved.id.equals(routine.id))
                {
                    saved.isFavourite = !saved.isFavourite;
                    store.save(routines);
                    refreshPanel();
                    return;
                }
            }
        });
    }

    public void stopGuide()
    {
        clientThread.invokeLater(() ->
        {
            guide.stop();
            previewImport = null;
            refreshPanel();
        });
    }

    void confirmAction()
    {
        clientThread.invokeLater(() ->
        {
            guide.confirmAction();
            refreshPanel();
        });
    }

    public void setConditionEditorOpen(boolean isOpen)
    {
        guide.setConditionEditorOpen(isOpen);
    }

    public void changeStep(boolean isForward)
    {
        clientThread.invokeLater(() ->
        {
            if (isForward)
            {
                guide.skipCurrent();
            }
            else
            {
                guide.previous();
            }
            refreshPanel();
        });
    }

    public void jumpToStep(Routine routine, int index)
    {
        clientThread.invokeLater(() ->
        {
            if (guide.getRoutine() != routine)
            {
                return;
            }
            guide.navigateToStep(index);
            refreshPanel();
        });
    }

    public void deleteRoutine(Routine routine)
    {
        deleteRoutines(java.util.Collections.singleton(routine.id));
    }

    public void deleteRoutines(java.util.Set<String> routineIds)
    {
        java.util.Set<String> selectedIds = new java.util.HashSet<>(routineIds);
        if (selectedIds.isEmpty())
        {
            return;
        }
        clientThread.invokeLater(() ->
        {
            List<Routine> routines = store.load();
            List<Routine> references = com.routineautopilot.model.RoutineDeletion.findRemainingReferences(routines, selectedIds);
            if (!references.isEmpty())
            {
                showMessage("Nothing was deleted. Remove the subroutine links from " + references.get(0).name
                    + " or include that routine in the selection.");
                return;
            }
            routines.removeIf(saved -> selectedIds.contains(saved.id));
            store.save(routines);
            if (guide.getRoutine() != null && selectedIds.contains(guide.getRoutine().id))
            {
                guide.stop();
            }
            refreshPanel();
        });
    }

    @Subscribe
    public void onClientTick(net.runelite.api.events.ClientTick event)
    {
        recorder.observeClientTeleportMovement(client);
        guide.observeClientTeleportMovement();
        observeSuggestedActions(RoutineGuide::observeClientTeleportMovement);
        boolean shouldObserve = recorder.isRecording() || DialogueOutcomes.isDialogueChoice(guide.getCurrentStep())
            || suggestedActionProgress.values().stream()
                .anyMatch(progress -> DialogueOutcomes.isDialogueChoice(progress.getGuide().getCurrentStep()));
        dialogueKeyboard.update(client, shouldObserve);
    }

    private void handleDialogueKey(DialogueKeyboard.Selection selection)
    {
        recorder.recordDialogueKey(selection);
        guide.onDialogueKey(client, selection);
        observeSuggestedActions(suggested -> suggested.onDialogueKey(client, selection));
    }

    private void observeSuggestedActions(java.util.function.Consumer<RoutineGuide> observation)
    {
        for (SuggestedActionProgress progress : suggestedActionProgress.values())
        {
            progress.observe(observation);
        }
    }

    private void checkRoutineSuggestions()
    {
        if (client.getGameState() != GameState.LOGGED_IN || !config.suggestMatchingRoutines())
        {
            suggestionMatches.reset();
            closeRoutineSuggestionPrompt();
            return;
        }
        if (recorder.isRecording() || guide.getRoutine() != null)
        {
            closeRoutineSuggestionPrompt();
            return;
        }
        List<Routine> matches = suggestionMatches.update(suggestionRoutines,
            routine -> ConditionEvaluator.evaluate(RoutineSuggestionMatches.suggestionCondition(routine), client,
                conditionEvents) == ConditionEvaluator.Result.TRUE);
        if (matches.isEmpty())
        {
            return;
        }
        SwingUtilities.invokeLater(() ->
        {
            if (routineSuggestionPrompt != null)
            {
                routineSuggestionPrompt.dispose();
            }
            routineSuggestionPrompt = RoutineSuggestionPopup.show(panel, matches, this::startConditionSuggestedRoutine,
                this::silenceRoutineSuggestion);
        });
    }

    private void checkActionSuggestions(MenuOptionClicked event)
    {
        if (!config.suggestMatchingRoutines() || client.getGameState() != GameState.LOGGED_IN
            || recorder.isRecording() || guide.getRoutine() != null
            || (routineSuggestionPrompt != null && routineSuggestionPrompt.isVisible()))
        {
            return;
        }
        long now = System.currentTimeMillis();
        List<Routine> matches = new java.util.ArrayList<>();
        for (Routine routine : suggestionRoutines)
        {
            if (routine.id == null || !RoutineSuggestionMatches.usesFirstAction(routine)
                || now - lastActionSuggestions.getOrDefault(routine.id, 0L) < ACTION_SUGGESTION_COOLDOWN_MS
                || !RoutineStartActions.matches(RoutineSuggestionMatches.firstRecordedAction(routine), client, event))
            {
                continue;
            }
            matches.add(routine);
            lastActionSuggestions.put(routine.id, now);
        }
        if (matches.isEmpty())
        {
            return;
        }
        suggestedActionProgress.clear();
        for (Routine routine : matches)
        {
            RoutineGuide suggestedGuide = new RoutineGuide(() -> config.walkingClickTolerance(), conditionEvents,
                () -> config.teleportDiagnostics());
            suggestedGuide.setSubroutineLookup(this::findLinkedSubroutine);
            SuggestedActionProgress progress = SuggestedActionProgress.track(suggestedGuide, routine,
                RoutineSuggestionMatches.firstRecordedAction(routine), client, event);
            if (progress != null)
            {
                suggestedActionProgress.put(routine.id, progress);
            }
        }
        SwingUtilities.invokeLater(() ->
        {
            if (routineSuggestionPrompt != null && routineSuggestionPrompt.isVisible())
            {
                return;
            }
            routineSuggestionPrompt = RoutineSuggestionPopup.show(panel, matches,
                routine -> startSuggestedRoutine(routine, true), this::silenceRoutineSuggestion);
        });
    }

    private void closeRoutineSuggestionPrompt()
    {
        if (routineSuggestionPrompt == null)
        {
            return;
        }
        SwingUtilities.invokeLater(() ->
        {
            if (routineSuggestionPrompt != null)
            {
                routineSuggestionPrompt.dispose();
                routineSuggestionPrompt = null;
            }
        });
    }

    private void startConditionSuggestedRoutine(Routine selected)
    {
        startSuggestedRoutine(selected, false);
    }

    private void startSuggestedRoutine(Routine selected, boolean isActionSuggestion)
    {
        clientThread.invokeLater(() ->
        {
            if (recorder.isRecording() || guide.getRoutine() != null || !config.suggestMatchingRoutines())
            {
                return;
            }
            for (Routine routine : store.load())
            {
                if (!java.util.Objects.equals(routine.id, selected.id))
                {
                    continue;
                }
                boolean isStillEligible = isActionSuggestion ? RoutineSuggestionMatches.usesFirstAction(routine)
                    : ConditionEvaluator.evaluate(RoutineSuggestionMatches.suggestionCondition(routine), client,
                        conditionEvents) == ConditionEvaluator.Result.TRUE;
                if (isStillEligible)
                {
                    recordRoutineUse(routine);
                    SuggestedActionProgress progress = isActionSuggestion ? suggestedActionProgress.get(routine.id) : null;
                    if (progress != null)
                    {
                        guide = progress.getGuide();
                    }
                    else
                    {
                        guide.start(routine);
                    }
                    suggestedActionProgress.clear();
                    refreshPanel();
                    return;
                }
            }
        });
    }

    private void silenceRoutineSuggestion(Routine selected)
    {
        clientThread.invokeLater(() ->
        {
            for (Routine routine : store.load())
            {
                if (java.util.Objects.equals(routine.id, selected.id))
                {
                    routine.isSuggestionSilenced = true;
                    replaceSavedRoutine(routine);
                    refreshPanel();
                    return;
                }
            }
        });
    }

    @Subscribe
    public void onGameStateChanged(net.runelite.api.events.GameStateChanged event)
    {
        recorder.observeSceneState(event.getGameState());
        guide.observeSceneState(event.getGameState());
        observeSuggestedActions(suggested -> suggested.observeSceneState(event.getGameState()));
        if (event.getGameState() != GameState.LOGGED_IN)
        {
            groundItemHighlights.clear();
            conditionEvents.clear();
            soundSelection = null;
            guide.pauseWait();
        }
    }

    @Subscribe
    public void onPluginMessage(net.runelite.client.events.PluginMessage message)
    {
        if (!"inventory-setups".equals(message.getNamespace())
            || !"active-setup-changed".equals(message.getName()))
        {
            return;
        }
        String setupName = activeSetupChanges.observe(message.getData().get("activeSetup"));
        if (setupName == null || !recorder.isRecording() || recorder.isPaused())
        {
            return;
        }
        recorder.recordInventorySetup(setupName);
        refreshPanel();
    }

    @Subscribe
    public void onGameTick(GameTick event)
    {
        long startTime = performanceDiagnostics.start();
        try
        {
            processGameTick(event);
        }
        finally
        {
            boolean isPickupAfterCombat = guide.getRoutine() != null
                && com.routineautopilot.interaction.ItemInteractionOutcomes.isPickupAfterCombat(
                    guide.getRoutine().steps, guide.getStepIndex());
            groundItemHighlights.update(client, recorder.isRecording() ? null : guide.getCurrentStep(), isPickupAfterCombat);
            performanceDiagnostics.finish("Game tick", startTime, 10);
        }
    }

    @Subscribe
    public void onItemSpawned(net.runelite.api.events.ItemSpawned event)
    {
        groundItemHighlights.onSpawn(event);
    }

    @Subscribe
    public void onItemDespawned(net.runelite.api.events.ItemDespawned event)
    {
        groundItemHighlights.onDespawn(event);
    }

    private void processGameTick(GameTick event)
    {
        int previewSize = recorder.isRecording() ? recorder.getPreviewSteps().size() : -1;
        if (previewSize != lastRecordingPreviewSize)
        {
            lastRecordingPreviewSize = previewSize;
            refreshPanel();
        }
        if (routineSuggestionPrompt != null && !routineSuggestionPrompt.isVisible())
        {
            suggestedActionProgress.clear();
        }
        checkRoutineSuggestions();
        recorder.observeWorld(client);
        recorder.resolveWalkDestination(client);
        recorder.observeDialogue(client);
        recorder.recordTransitionDestination(client);
        recorder.observeNpcTravel(client);
        recorder.observeInterfaces(client);

        if (client.getLocalPlayer() != null)
        {
            for (SuggestedActionProgress progress : suggestedActionProgress.values())
            {
                progress.updatePosition(client);
            }
            RoutineStep previousPreparedStep = guide.getCurrentStep();
            String previousConditionStatus = guide.getConditionStatus();
            boolean isReady = guide.prepareCurrentStep(client);
            if (previousPreparedStep != guide.getCurrentStep()
                || !java.util.Objects.equals(previousConditionStatus, guide.getConditionStatus()))
            {
                refreshPanel();
            }
            if (!isReady)
            {
                inventorySetupBridge.reset();
                return;
            }
            RoutineStep previousStep = guide.getCurrentStep();
            int previousSlayerRemaining = guide.getSlayerRemaining();
            guide.checkWalkingClick(client);
            guide.onPosition(client.getLocalPlayer().getWorldLocation());
            guide.checkSelection(client);
            guide.checkClosedInterface(client);
            RoutineStep current = guide.getCurrentStep();
            if (current != null && current.type == StepType.LOAD_SETUP)
            {
                if (inventorySetupBridge.check(current, client))
                {
                    guide.advanceAutomatically();
                }
            }
            else
            {
                inventorySetupBridge.reset();
            }
            if (previousStep != guide.getCurrentStep() || previousSlayerRemaining != guide.getSlayerRemaining())
            {
                refreshPanel();
            }
        }
    }

    @Subscribe
    public void onChatMessage(net.runelite.api.events.ChatMessage event)
    {
        if (client.getGameState() == GameState.LOGGED_IN && (event.getType() == net.runelite.api.ChatMessageType.GAMEMESSAGE
            || event.getType() == net.runelite.api.ChatMessageType.SPAM))
        {
            conditionEvents.recordGameMessage(event.getMessage());
        }
        recorder.onChatMessage(event);
        boolean wasWaiting = guide.isWaitingForAction();
        guide.onChatMessage(event);
        observeSuggestedActions(suggested -> suggested.onChatMessage(event));
        refreshAfterConfirmation(wasWaiting);
    }

    @Subscribe
    public void onHitsplatApplied(net.runelite.api.events.HitsplatApplied event)
    {
        recorder.onHitsplat(event);
        boolean wasWaiting = guide.isWaitingForAction();
        guide.onHitsplat(event);
        observeSuggestedActions(suggested -> suggested.onHitsplat(event));
        refreshAfterConfirmation(wasWaiting);
    }

    @Subscribe
    public void onActorDeath(net.runelite.api.events.ActorDeath event)
    {
        if (event.getActor() instanceof net.runelite.api.NPC)
        {
            groundItemHighlights.onNpcDeath(event.getActor().getWorldLocation());
        }
        boolean wasWaiting = guide.isWaitingForAction();
        int previousKillCount = guide.getKillCount();
        RoutineStep previousStep = guide.getCurrentStep();
        guide.onActorDeath(event);
        observeSuggestedActions(suggested -> suggested.onActorDeath(event));
        refreshAfterConfirmation(wasWaiting);
        if (previousKillCount != guide.getKillCount() || previousStep != guide.getCurrentStep())
        {
            refreshPanel();
        }
    }

    @Subscribe
    public void onWidgetClosed(net.runelite.api.events.WidgetClosed event)
    {
        recorder.recordInterfaceClosed(event);
        RoutineStep previousStep = guide.getCurrentStep();
        guide.onInterfaceClosed(event);
        observeSuggestedActions(suggested -> suggested.onInterfaceClosed(event));
        if (previousStep != guide.getCurrentStep())
        {
            refreshPanel();
        }
    }

    @Subscribe
    public void onWidgetLoaded(net.runelite.api.events.WidgetLoaded event)
    {
        recorder.recordInterfaceOpened(event);
        boolean wasWaiting = guide.isWaitingForAction();
        guide.onWidgetLoaded(event);
        observeSuggestedActions(suggested -> suggested.onWidgetLoaded(event));
        refreshAfterConfirmation(wasWaiting);
    }

    @Subscribe
    public void onGameObjectDespawned(net.runelite.api.events.GameObjectDespawned event)
    {
        boolean wasWaiting = guide.isWaitingForAction();
        guide.onObjectDespawned(event.getGameObject());
        observeSuggestedActions(suggested -> suggested.onObjectDespawned(event.getGameObject()));
        refreshAfterConfirmation(wasWaiting);
    }

    @Subscribe
    public void onWallObjectDespawned(net.runelite.api.events.WallObjectDespawned event)
    {
        boolean wasWaiting = guide.isWaitingForAction();
        guide.onObjectDespawned(event.getWallObject());
        observeSuggestedActions(suggested -> suggested.onObjectDespawned(event.getWallObject()));
        refreshAfterConfirmation(wasWaiting);
    }

    private void refreshAfterConfirmation(boolean wasWaiting)
    {
        if (wasWaiting && !guide.isWaitingForAction())
        {
            refreshPanel();
        }
    }

    @Subscribe
    public void onItemContainerChanged(ItemContainerChanged event)
    {
        if (event.getContainerId() == InventoryID.WORN)
        {
            boolean wasWaiting = guide.isWaitingForAction();
            guide.onEquipmentChanged(event.getItemContainer());
            observeSuggestedActions(suggested -> suggested.onEquipmentChanged(event.getItemContainer()));
            refreshAfterConfirmation(wasWaiting);
        }
        if (event.getContainerId() == InventoryID.INV)
        {
            recorder.onInventoryChanged(client, event.getItemContainer());
            boolean wasWaiting = guide.isWaitingForAction();
            guide.onInventoryChanged(event.getItemContainer());
            observeSuggestedActions(suggested -> suggested.onInventoryChanged(event.getItemContainer()));
            refreshAfterConfirmation(wasWaiting);
        }
    }

    @Subscribe
    public void onMenuOptionClicked(MenuOptionClicked event)
    {
        if (handleTileSelection(event) || handleNpcSelection(event) || handleObjectSelection(event))
        {
            return;
        }
        checkActionSuggestions(event);
        recorder.recordClick(client, event);
        RoutineStep previousStep = guide.getCurrentStep();
        boolean wasWaiting = guide.isWaitingForAction();
        if (guide.prepareCurrentStep(client))
        {
            guide.onClick(client, event);
        }
        if (previousStep != guide.getCurrentStep() || wasWaiting != guide.isWaitingForAction())
        {
            refreshPanel();
        }
    }

    private void refreshPanel()
    {
        if (!isPanelRefreshQueued.compareAndSet(false, true))
        {
            return;
        }
        SwingUtilities.invokeLater(() ->
        {
            // Allow changes arriving during this refresh to queue one more refresh.
            isPanelRefreshQueued.set(false);
            long loadStartTime = performanceDiagnostics.start();
            List<Routine> routines;
            try
            {
                routines = store.loadForDisplay();
            }
            finally
            {
                performanceDiagnostics.finish("Load saved routines", loadStartTime, 5);
            }
            suggestionRoutines = routines;
            long startTime = performanceDiagnostics.start();
            try
            {
                panel.refresh(recorder.isRecording(), guide, routines);
            }
            finally
            {
                performanceDiagnostics.finish("Sidebar refresh", startTime, 15);
            }
        });
    }

    private void showMessage(String message)
    {
        SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(panel, message));
    }
}
