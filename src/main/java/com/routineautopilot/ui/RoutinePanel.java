package com.routineautopilot.ui;

import com.routineautopilot.RoutineAutopilotPlugin;
import com.routineautopilot.conditions.RoutineSuggestionMatches;
import com.routineautopilot.interaction.KillTargetMatcher;
import com.routineautopilot.model.ConditionalBlocks;
import com.routineautopilot.model.LoopRangeEdits;
import com.routineautopilot.model.Routine;
import com.routineautopilot.model.RoutineCondition;
import com.routineautopilot.model.RoutineCategory;
import com.routineautopilot.model.RoutineStep;
import com.routineautopilot.model.SavedImport;
import com.routineautopilot.model.StepType;
import com.routineautopilot.playback.RoutineGuide;
import com.routineautopilot.sharing.RoutineShareDialog;
import com.routineautopilot.sharing.GitHubRoutineCatalog;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Point;
import java.util.List;
import java.util.Objects;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import net.runelite.client.ui.PluginPanel;

public class RoutinePanel extends PluginPanel
{
    private static final Color GOLD = new Color(240, 190, 80);
    private static final Color CURRENT_BACKGROUND = new Color(38, 66, 49);
    private static final Color CURRENT_ACCENT = new Color(145, 218, 159);
    private static final Color CARD_BACKGROUND = new Color(49, 47, 43);
    private static final Color CARD_BORDER = new Color(79, 70, 53);
    private static final Color BUTTON_BACKGROUND = new Color(66, 61, 51);
    private static final Color TEXT = new Color(231, 224, 207);
    private static final Color MUTED = new Color(173, 163, 143);
    private static final Color DANGER = new Color(238, 145, 125);
    private static final javax.swing.ImageIcon TITLE_COMPASS =
        new javax.swing.ImageIcon(RoutineNavigationIcon.create(24));
    private final RoutineAutopilotPlugin plugin;
    private final JScrollPane stepScroll = new JScrollPane();
    private final JScrollPane landingScroll = new JScrollPane();
    private final java.util.EnumSet<RoutineSection> expandedSections = java.util.EnumSet.noneOf(RoutineSection.class);
    private final java.util.Set<String> expandedCategories = new java.util.HashSet<>();
    private final java.util.Map<String, RoutineCategory> categoriesById = new java.util.HashMap<>();
    private static final String UNCATEGORISED = "";
    private enum LibraryPage
    {
        ROUTINES, SUBROUTINES, IMPORTS, MARKETPLACE
    }

    private LibraryPage libraryPage = LibraryPage.ROUTINES;
    private LibraryPage displayedLibraryPage;
    private boolean isSelectingRoutines;
    private final java.util.Set<String> selectedRoutineIds = new java.util.HashSet<>();
    private final java.util.Map<String, List<SidebarCard>> selectableRoutineCards = new java.util.HashMap<>();
    private SidebarButton deleteSelectedButton;
    private SidebarButton selectAllButton;
    private int selectableRoutineCount;
    private final java.util.Map<LibraryPage, Point> libraryScrollPositions = new java.util.EnumMap<>(LibraryPage.class);
    private final java.util.Map<LibraryPage, String> librarySearchQueries = new java.util.EnumMap<>(LibraryPage.class);
    private final java.util.Set<RoutineSection> searchCollapsedRoutineSections = java.util.EnumSet.noneOf(RoutineSection.class);
    private final java.util.Set<String> searchCollapsedImportSections = new java.util.HashSet<>();
    private final java.util.Map<String, Integer> visibleListLimits = new java.util.HashMap<>();
    private static final int LIBRARY_PAGE_SIZE = 50;
    private List<GitHubRoutineCatalog.MarketplaceEntry> marketplaceEntries = java.util.Collections.emptyList();
    private final java.util.Set<String> expandedMarketplaceEntries = new java.util.HashSet<>();
    private final java.util.Set<String> loadingMarketplacePreviews = new java.util.HashSet<>();
    private String marketplaceStatus = "Search public routine submissions.";
    private boolean isMarketplacePopular = true;
    private boolean hasLoadedMarketplace;
    private int marketplaceRequest;
    private final javax.swing.JTextField marketplaceSearchField = new javax.swing.JTextField();
    private javax.swing.Timer marketplaceSearchTimer;
    private JLabel marketplaceStatusLabel;
    private JPanel marketplaceResultsPanel;
    private final java.util.Set<String> loadedMarketplacePreviews = new java.util.HashSet<>();

    private enum RoutineSection
    {
        FAVOURITES("Favourites"),
        RECENT("Recent"),
        MOST_USED("Most Used"),
        RECORDED("Saved"),
        SUBROUTINE_FAVOURITES("Favourites"),
        SUBROUTINE_RECENT("Recent"),
        SUBROUTINE_MOST_USED("Most Used"),
        SUBROUTINE_RECORDED("Saved");

        final String title;

        RoutineSection(String title)
        {
            this.title = title;
        }
    }

    private String displayedRoutineId;
    private Routine recordingPreviewRoutine;
    private boolean wasRecordingPaused;
    private int displayedRecordingSize = -1;
    private int displayedStepIndex = -1;
    private boolean shouldPreserveScrollOnJump;
    private int refreshVersion;
    private String suggestionEditorRoutineId;
    private boolean isStagedSuggestionBlock;
    private RoutineStep conditionEditingStep;
    private InlineConditionEditor conditionEditor;
    private boolean isNewConditionStep;
    private Routine waitEditorRoutine;
    private RoutineStep waitEditorAnchor;
    private WaitStepEditor waitEditor;
    private Routine pickerRoutine;
    private RoutineStep pickerAnchor;
    private SubroutinePicker subroutinePicker;
    private Routine setupPickerRoutine;
    private RoutineStep setupPickerAnchor;
    private InventorySetupPicker inventorySetupPicker;
    private boolean isExtractingSubroutine;
    private Routine loopRangeRoutine;
    private int loopRangeStart = -1;
    private int loopRangeEnd = -1;
    private javax.swing.JSpinner loopRangePasses;
    private Routine extractionSource;
    private Routine extractionReturnRoutine;
    private int extractionReturnIndex;
    private int extractionStartIndex = -1;
    private int extractionEndIndex = -1;
    private int extractionSelectedIndex = -1;
    private boolean isChoosingExtractionEnd;
    private javax.swing.JComboBox<RoutineCategory> extractionCategory;
    private SidebarButton extractionSaveButton;
    private int selectedPlaybackIndex = -1;
    private int selectedImportPreviewIndex = -1;
    private Routine displayedImportPreviewRoutine;
    private final java.util.Map<Integer, SidebarCard> visibleStepCards = new java.util.HashMap<>();
    private final java.util.Map<Integer, java.awt.Component> playbackRowComponents = new java.util.HashMap<>();
    private java.util.List<RoutineStep> displayedPlaybackSteps = java.util.Collections.emptyList();
    private boolean canReusePlaybackRows;
    private Routine displayedPlaybackRoutine;
    private RoutineGuide lastGuide;
    private List<Routine> lastRoutines;

    public RoutinePanel(RoutineAutopilotPlugin plugin)
    {
        super(false);
        this.plugin = plugin;
        setLayout(new BorderLayout(0, 6));
        setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        stepScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        stepScroll.getVerticalScrollBar().setUnitIncrement(18);
        landingScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        landingScroll.setBorder(BorderFactory.createEmptyBorder());
        landingScroll.getVerticalScrollBar().setUnitIncrement(18);
    }

    public void refresh(boolean isRecording, RoutineGuide guide, List<Routine> routines)
    {
        isRecording = isRecording || plugin.isRecordingActive();
        lastGuide = guide;
        lastRoutines = routines;
        refreshVersion++;
        removeAll();
        if (!isRecording)
        {
            if (recordingPreviewRoutine != null && conditionEditingStep != null)
            {
                closeConditionEditor();
            }
            if (recordingPreviewRoutine != null && waitEditor != null)
            {
                closeWaitEditor();
            }
            recordingPreviewRoutine = null;
            wasRecordingPaused = false;
            displayedRecordingSize = -1;
        }
        if (isRecording)
        {
            showRecordingPage();
        }
        else if (isExtractingSubroutine)
        {
            showExtractionPage();
        }
        else if (guide.getRoutine() != null && plugin.isImportPreview())
        {
            showImportPlayback(guide);
        }
        else if (guide.getRoutine() != null)
        {
            showPlaybackPage(guide);
        }
        else
        {
            closeLoopRangeSelection();
            displayedRoutineId = null;
            displayedStepIndex = -1;
            showLandingPage(routines);
        }
        if (plugin.isSelectingNpc() || plugin.isSelectingTile() || plugin.isSelectingObject() || plugin.isSelectingSound())
        {
            showSelectionBanner();
        }
        addPersistentTitle();
        revalidate();
        repaint();
    }

    private void addPersistentTitle()
    {
        BorderLayout pageLayout = (BorderLayout) getLayout();
        JPanel page = new JPanel(new BorderLayout(0, 6));
        page.setOpaque(false);
        for (java.awt.Component component : getComponents())
        {
            Object position = pageLayout.getConstraints(component);
            remove(component);
            page.add(component, position);
        }

        JPanel title = new JPanel(new BorderLayout(4, 0));
        title.setOpaque(false);
        title.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, CARD_BORDER),
            BorderFactory.createEmptyBorder(2, 0, 6, 0)));
        title.add(new JLabel(TITLE_COMPASS), BorderLayout.WEST);
        title.add(new JLabel(TITLE_COMPASS), BorderLayout.EAST);
        JLabel name = new JLabel("Routine Autopilot", JLabel.CENTER);
        name.setForeground(TEXT);
        java.awt.Font font = name.getFont().deriveFont(java.awt.Font.BOLD, 22f);
        int availableWidth = PluginPanel.PANEL_WIDTH - 12 - 48 - 8;
        while (name.getFontMetrics(font).stringWidth(name.getText()) > availableWidth && font.getSize() > 14)
        {
            font = font.deriveFont(font.getSize2D() - 1);
        }
        name.setFont(font);
        title.add(name, BorderLayout.CENTER);
        JPanel heading = createVerticalPanel();
        heading.add(title);
        heading.add(createSharingToolbar());
        heading.add(createLibraryNavigation());
        add(heading, BorderLayout.NORTH);
        add(page, BorderLayout.CENTER);
    }

    private JPanel createSharingToolbar()
    {
        JPanel toolbar = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.CENTER, 4, 0));
        toolbar.setOpaque(false);
        toolbar.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createEmptyBorder(0, 0, 6, 0),
            BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, CARD_BORDER),
                BorderFactory.createEmptyBorder(6, 0, 6, 0))));
        boolean canUseLibraryActions = !plugin.isRecordingActive() && !isExtractingSubroutine
            && (lastGuide == null || lastGuide.getRoutine() == null);
        SidebarButton importButton = createToolbarAction(SidebarIcon.Symbol.IMPORT, "Import routines or subroutines", TEXT, () ->
        {
            String share = RoutineShareDialog.promptImport(this);
            if (share != null && !share.isEmpty())
            {
                plugin.importRoutine(share);
            }
        });
        importButton.setEnabled(canUseLibraryActions);
        toolbar.add(importButton);
        SidebarButton exportButton = createToolbarAction(SidebarIcon.Symbol.EXPORT, "Export routines or subroutines", TEXT, () ->
        {
            if (lastRoutines == null || lastRoutines.isEmpty())
            {
                return;
            }
            List<Routine> selected = RoutineShareDialog.chooseRoutines(this, RoutineCollections.recorded(lastRoutines));
            exportCollection(selected);
        });
        exportButton.setEnabled(canUseLibraryActions);
        toolbar.add(exportButton);
        SidebarButton deleteButton = createToolbarAction(SidebarIcon.Symbol.TRASH, "Select multiple entries to delete", DANGER, () ->
        {
            isSelectingRoutines = true;
            refresh(false, lastGuide, lastRoutines);
        });
        deleteButton.setEnabled(canUseLibraryActions
            && (libraryPage == LibraryPage.ROUTINES || libraryPage == LibraryPage.SUBROUTINES));
        toolbar.add(deleteButton);
        return toolbar;
    }

    private SidebarButton createToolbarAction(SidebarIcon.Symbol icon, String tooltip, Color color, Runnable action)
    {
        SidebarButton button = styledButton("", icon, BUTTON_BACKGROUND, color, action);
        button.setBorder(BorderFactory.createEmptyBorder(3, 5, 3, 5));
        button.setToolTipText(tooltip);
        button.getAccessibleContext().setAccessibleName(tooltip);
        return button;
    }

    private JPanel createLibraryNavigation()
    {
        JPanel navigation = new JPanel(new GridLayout(2, 2, 3, 3));
        navigation.setOpaque(false);
        navigation.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createEmptyBorder(0, 0, 6, 0),
            BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, CARD_BORDER),
                BorderFactory.createEmptyBorder(0, 0, 6, 0))));
        addLibraryNavigationButton(navigation, "Routines", SidebarIcon.Symbol.INVENTORY, LibraryPage.ROUTINES);
        addLibraryNavigationButton(navigation, "Subroutines", SidebarIcon.Symbol.SUBROUTINE, LibraryPage.SUBROUTINES);
        addLibraryNavigationButton(navigation, "Imports", SidebarIcon.Symbol.IMPORT, LibraryPage.IMPORTS);
        addLibraryNavigationButton(navigation, "Marketplace", SidebarIcon.Symbol.FOLDER, LibraryPage.MARKETPLACE);
        return navigation;
    }

    private void addLibraryNavigationButton(JPanel navigation, String name, SidebarIcon.Symbol icon, LibraryPage page)
    {
        boolean isCurrentPage = libraryPage == page;
        SidebarButton button = new SidebarButton(name, icon, isCurrentPage ? GOLD : BUTTON_BACKGROUND,
            isCurrentPage ? Color.BLACK : TEXT);
        button.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        button.setEnabled(!plugin.isRecordingActive() && !isExtractingSubroutine);
        button.addActionListener(event ->
        {
            if (isCurrentPage && (lastGuide == null || lastGuide.getRoutine() == null))
            {
                return;
            }
            if (page == LibraryPage.MARKETPLACE && !plugin.ensureMarketplaceConsent(this))
            {
                return;
            }
            openLibraryPage(page);
            if (page == LibraryPage.MARKETPLACE && !hasLoadedMarketplace)
            {
                searchMarketplace(false);
            }
            if (lastGuide != null && lastGuide.getRoutine() != null)
            {
                plugin.stopGuide();
            }
        });
        navigation.add(button);
    }

    private void showSelectionBanner()
    {
        BorderLayout layout = (BorderLayout) getLayout();
        java.awt.Component header = layout.getLayoutComponent(BorderLayout.NORTH);
        if (header != null)
        {
            remove(header);
        }
        JPanel top = createVerticalPanel();
        if (plugin.isSelectingSound())
        {
            top.add(subheading("Waiting for the next game sound"));
            addButton(top, "Cancel capture", plugin::cancelSoundSelection);
        }
        else if (plugin.isSelectingTile())
        {
            top.add(subheading("Click a tile in the game to select it"));
            addButton(top, "Cancel selection", plugin::cancelTileSelection);
        }
        else if (plugin.isSelectingObject())
        {
            top.add(subheading("Click an object in the game to select it"));
            addButton(top, "Cancel selection", plugin::cancelObjectSelection);
        }
        else
        {
            top.add(subheading("Click an NPC in the game to select it"));
            addButton(top, "Cancel selection", plugin::cancelNpcSelection);
        }
        if (header != null)
        {
            top.add(header);
        }
        add(top, BorderLayout.NORTH);
    }

    private void showLandingPage(List<Routine> routines)
    {
        Point previousPosition = displayedLibraryPage == libraryPage ? landingScroll.getViewport().getViewPosition()
            : libraryScrollPositions.getOrDefault(libraryPage, new Point());
        JPanel sections = createVerticalPanel();
        if (libraryPage == LibraryPage.MARKETPLACE)
        {
            addMarketplacePage(sections);
        }
        else if (libraryPage == LibraryPage.IMPORTS)
        {
            addSectionTitle(sections, "Imports", SidebarIcon.Symbol.IMPORT);
            addImportLibrary(sections, plugin.getSavedImports());
        }
        else
        {
            addRoutineLibrary(sections, routines, libraryPage == LibraryPage.SUBROUTINES);
        }
        landingScroll.setViewportView(sections);
        displayedLibraryPage = libraryPage;
        add(landingScroll, BorderLayout.CENTER);
        LibraryPage displayedPage = libraryPage;
        SwingUtilities.invokeLater(() ->
        {
            if (libraryPage == displayedPage)
            {
                landingScroll.getViewport().setViewPosition(previousPosition);
            }
        });
    }

    private void openLibraryPage(LibraryPage page)
    {
        libraryScrollPositions.put(libraryPage, landingScroll.getViewport().getViewPosition());
        if (libraryPage != page)
        {
            isSelectingRoutines = false;
            selectedRoutineIds.clear();
            selectableRoutineCards.clear();
        }
        libraryPage = page;
        refresh(false, lastGuide, lastRoutines);
    }

    private void addRoutineLibrary(JPanel sections, List<Routine> routines, boolean isSubroutine)
    {
        categoriesById.clear();
        for (RoutineCategory category : plugin.getCategories())
        {
            categoriesById.put(category.id, category);
        }
        List<Routine> entries = routines.stream().filter(routine -> routine.isSubroutine == isSubroutine)
            .collect(java.util.stream.Collectors.toList());
        selectableRoutineCount = entries.size();
        selectableRoutineCards.clear();
        selectedRoutineIds.retainAll(entries.stream().map(routine -> routine.id).collect(java.util.stream.Collectors.toSet()));
        addSectionTitle(sections, isSubroutine ? "Subroutines" : "Routines",
            isSubroutine ? SidebarIcon.Symbol.SUBROUTINE : SidebarIcon.Symbol.INVENTORY);
        LibraryPage page = isSubroutine ? LibraryPage.SUBROUTINES : LibraryPage.ROUTINES;
        JPanel results = createVerticalPanel();
        addRoutineSelectionControls(sections, entries);
        addRecordButton(sections, "Record New", isSubroutine);
        if (isSubroutine)
        {
            addSectionButton(sections, styledButton("Extract Subroutine from Routine", SidebarIcon.Symbol.EXTRACT,
                new Color(94, 79, 48), new Color(237, 216, 166), () -> extractSubroutine(routines)));
        }
        addLibrarySearch(sections, page, query -> renderRoutineSearchResults(results, entries, isSubroutine, query));
        renderRoutineSearchResults(results, entries, isSubroutine, librarySearchQueries.getOrDefault(page, ""));
        sections.add(results);
    }

    private void renderRoutineSearchResults(JPanel results, List<Routine> routines, boolean isSubroutine, String query)
    {
        results.removeAll();
        selectableRoutineCards.clear();
        List<Routine> matches = routines.stream().filter(routine ->
        {
            RoutineCategory category = categoriesById.get(routine.categoryId);
            String searchableText = routine.name + " " + (category == null ? "" : category.displayName());
            return LibrarySearch.matches(searchableText, query);
        }).collect(java.util.stream.Collectors.toList());
        if (matches.isEmpty() && !LibrarySearch.normalize(query).isEmpty())
        {
            results.add(subheading("No matching entries."));
        }
        if (LibrarySearch.normalize(query).isEmpty())
        {
            addRoutineSection(results, isSubroutine ? RoutineSection.SUBROUTINE_FAVOURITES : RoutineSection.FAVOURITES,
                RoutineCollections.favourites(matches));
            addRoutineSection(results, isSubroutine ? RoutineSection.SUBROUTINE_RECENT : RoutineSection.RECENT,
                RoutineCollections.recent(matches));
            addRoutineSection(results, isSubroutine ? RoutineSection.SUBROUTINE_MOST_USED : RoutineSection.MOST_USED,
                RoutineCollections.mostUsed(matches));
        }
        addRoutineSection(results, isSubroutine ? RoutineSection.SUBROUTINE_RECORDED : RoutineSection.RECORDED,
            RoutineCollections.recorded(matches));
        results.revalidate();
        results.repaint();
    }

    private void addImportLibrary(JPanel sections, List<SavedImport> imports)
    {
        java.util.Map<String, String> searchableImports = new java.util.HashMap<>();
        for (SavedImport saved : imports)
        {
            StringBuilder searchableText = new StringBuilder(saved.name == null ? "" : saved.name);
            for (Routine routine : saved.routines)
            {
                searchableText.append(' ').append(routine.name);
            }
            for (RoutineCategory category : saved.categories)
            {
                searchableText.append(' ').append(category.displayName());
            }
            searchableImports.put(saved.id, searchableText.toString());
        }
        JPanel results = createVerticalPanel();
        java.util.function.Consumer<String> renderResults = query ->
        {
            results.removeAll();
            List<SavedImport> matches = imports.stream()
                .filter(saved -> LibrarySearch.matches(searchableImports.get(saved.id), query))
                .collect(java.util.stream.Collectors.toList());
            if (matches.isEmpty() && !LibrarySearch.normalize(query).isEmpty())
            {
                results.add(subheading("No matching imports."));
            }
            addImportSections(results, matches);
            results.revalidate();
            results.repaint();
        };
        addLibrarySearch(sections, LibraryPage.IMPORTS, renderResults);
        renderResults.accept(librarySearchQueries.getOrDefault(LibraryPage.IMPORTS, ""));
        sections.add(results);
    }

    private void addLibrarySearch(JPanel sections, LibraryPage page, java.util.function.Consumer<String> renderResults)
    {
        javax.swing.JTextField search = new javax.swing.JTextField(librarySearchQueries.getOrDefault(page, ""));
        search.setFont(search.getFont().deriveFont(16f));
        search.setForeground(TEXT);
        search.setBackground(CARD_BACKGROUND);
        search.setCaretColor(GOLD);
        search.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(CARD_BORDER),
            BorderFactory.createEmptyBorder(5, 7, 5, 7)));
        search.setToolTipText("Search saved " + page.name().toLowerCase(java.util.Locale.ROOT));
        search.getAccessibleContext().setAccessibleName(search.getToolTipText());
        search.setAlignmentX(LEFT_ALIGNMENT);
        search.setMaximumSize(new Dimension(Integer.MAX_VALUE, search.getPreferredSize().height));
        javax.swing.Timer debounce = new javax.swing.Timer(250, event ->
        {
            if (libraryPage == page && SwingUtilities.isDescendingFrom(search, this))
            {
                renderResults.accept(search.getText());
            }
        });
        debounce.setRepeats(false);
        search.getDocument().addDocumentListener(new javax.swing.event.DocumentListener()
        {
            private void searchChanged()
            {
                librarySearchQueries.put(page, search.getText());
                searchCollapsedRoutineSections.clear();
                searchCollapsedImportSections.clear();
                visibleListLimits.clear();
                debounce.restart();
            }

            @Override
            public void insertUpdate(javax.swing.event.DocumentEvent event)
            {
                searchChanged();
            }

            @Override
            public void removeUpdate(javax.swing.event.DocumentEvent event)
            {
                searchChanged();
            }

            @Override
            public void changedUpdate(javax.swing.event.DocumentEvent event)
            {
                searchChanged();
            }
        });
        sections.add(subheading("Search " + page.name().toLowerCase(java.util.Locale.ROOT)));
        sections.add(search);
        sections.add(Box.createVerticalStrut(8));
    }

    private boolean isLibrarySearchActive()
    {
        return !LibrarySearch.normalize(librarySearchQueries.get(libraryPage)).isEmpty();
    }

    private void addRoutineSelectionControls(JPanel sections, List<Routine> routines)
    {
        if (!isSelectingRoutines)
        {
            return;
        }

        sections.add(subheading("Select cards to delete."));
        selectAllButton = styledButton("Select all", SidebarIcon.Symbol.MULTI_SELECT, BUTTON_BACKGROUND, TEXT, () ->
        {
            if (selectedRoutineIds.size() == routines.size())
            {
                selectedRoutineIds.clear();
            }
            else
            {
                routines.forEach(routine -> selectedRoutineIds.add(routine.id));
            }
            updateRoutineSelectionCards();
        });
        selectAllButton.setEnabled(!routines.isEmpty());
        addSectionButton(sections, selectAllButton);
        JPanel controls = new JPanel(new GridLayout(1, 2, 3, 0));
        controls.setOpaque(false);
        deleteSelectedButton = styledButton("Delete (0)", SidebarIcon.Symbol.TRASH, BUTTON_BACKGROUND, DANGER, () ->
        {
            if (selectedRoutineIds.isEmpty())
            {
                return;
            }
            if (JOptionPane.showConfirmDialog(this, "Delete " + selectedRoutineIds.size() + " selected entries?",
                "Delete selected entries", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION)
            {
                plugin.deleteRoutines(selectedRoutineIds);
            }
        });
        controls.add(deleteSelectedButton);
        controls.add(styledButton("Cancel", SidebarIcon.Symbol.DELETE, BUTTON_BACKGROUND, TEXT, () ->
        {
            isSelectingRoutines = false;
            selectedRoutineIds.clear();
            refresh(false, lastGuide, lastRoutines);
        }));
        sections.add(controls);
        sections.add(Box.createVerticalStrut(5));
        updateRoutineSelectionCount();
    }

    private void updateRoutineSelectionCards()
    {
        selectableRoutineCards.forEach((id, cards) ->
        {
            cards.removeIf(card -> !SwingUtilities.isDescendingFrom(card, landingScroll));
            cards.forEach(card -> card.setSelected(selectedRoutineIds.contains(id), DANGER));
        });
        updateRoutineSelectionCount();
    }

    private void updateRoutineSelectionCount()
    {
        if (selectAllButton != null)
        {
            selectAllButton.setText(selectableRoutineCount > 0 && selectedRoutineIds.size() == selectableRoutineCount
                ? "Deselect all" : "Select all");
        }
        if (deleteSelectedButton != null)
        {
            deleteSelectedButton.setText("Delete (" + selectedRoutineIds.size() + ")");
            deleteSelectedButton.setEnabled(!selectedRoutineIds.isEmpty());
        }
    }

    private void addMarketplacePage(JPanel sections)
    {
        addSectionTitle(sections, "Marketplace", SidebarIcon.Symbol.FOLDER);
        sections.add(subheading("<html>Browse collections shared on<br>this plugin's GitHub repository.</html>"));
        sections.add(Box.createVerticalStrut(6));
        JPanel controls = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.CENTER, 5, 0));
        controls.setOpaque(false);
        controls.add(marketplaceAction(SidebarIcon.Symbol.SORT, "Switch between popular and recent", TEXT, () ->
            {
                isMarketplacePopular = !isMarketplacePopular;
                searchMarketplace(false);
            }));
        controls.add(marketplaceAction(SidebarIcon.Symbol.REFRESH, "Refresh from GitHub", TEXT, () -> searchMarketplace(true)));
        sections.add(controls);
        sections.add(Box.createVerticalStrut(6));
        addMarketplaceField(sections, "Search", marketplaceSearchField, "Search issue titles and text, including activities and requirements");
        marketplaceStatusLabel = subheading(marketplaceStatus);
        sections.add(marketplaceStatusLabel);
        sections.add(Box.createVerticalStrut(6));
        marketplaceResultsPanel = createVerticalPanel();
        renderMarketplaceResults();
        sections.add(marketplaceResultsPanel);
    }

    private void renderMarketplaceResults()
    {
        if (marketplaceResultsPanel == null || marketplaceStatusLabel == null)
        {
            return;
        }
        marketplaceStatusLabel.setText(marketplaceStatus);
        marketplaceResultsPanel.removeAll();
        for (GitHubRoutineCatalog.MarketplaceEntry entry : marketplaceEntries)
        {
            addMarketplaceEntry(marketplaceResultsPanel, entry);
        }
        marketplaceResultsPanel.revalidate();
        marketplaceResultsPanel.repaint();
    }

    private void addMarketplaceField(JPanel sections, String label, javax.swing.JTextField field, String description)
    {
        sections.add(subheading(label));
        field.setFont(field.getFont().deriveFont(16f));
        field.setForeground(TEXT);
        field.setBackground(CARD_BACKGROUND);
        field.setCaretColor(GOLD);
        field.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(CARD_BORDER),
            BorderFactory.createEmptyBorder(5, 7, 5, 7)));
        field.setToolTipText(description);
        field.getAccessibleContext().setAccessibleName(description);
        if (field.getClientProperty("marketplaceSearchListener") == null)
        {
            field.getDocument().addDocumentListener(new javax.swing.event.DocumentListener()
            {
                public void insertUpdate(javax.swing.event.DocumentEvent event) { scheduleMarketplaceSearch(); }
                public void removeUpdate(javax.swing.event.DocumentEvent event) { scheduleMarketplaceSearch(); }
                public void changedUpdate(javax.swing.event.DocumentEvent event) { scheduleMarketplaceSearch(); }
            });
            field.putClientProperty("marketplaceSearchListener", true);
        }
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, field.getPreferredSize().height));
        field.setAlignmentX(LEFT_ALIGNMENT);
        for (java.awt.event.ActionListener listener : field.getActionListeners())
        {
            field.removeActionListener(listener);
        }
        field.addActionListener(event -> searchMarketplace(false));
        sections.add(field);
        sections.add(Box.createVerticalStrut(4));
    }

    private void scheduleMarketplaceSearch()
    {
        if (marketplaceSearchTimer == null)
        {
            marketplaceSearchTimer = new javax.swing.Timer(450, event ->
            {
                if (libraryPage == LibraryPage.MARKETPLACE && (lastGuide == null || lastGuide.getRoutine() == null))
                {
                    searchMarketplace(false);
                }
            });
            marketplaceSearchTimer.setRepeats(false);
        }
        marketplaceSearchTimer.restart();
    }

    private SidebarButton marketplaceAction(SidebarIcon.Symbol symbol, String description, Color color, Runnable action)
    {
        SidebarButton button = createToolbarAction(symbol, description, color, action);
        setMarketplaceTooltip(button, description);
        return button;
    }

    private void setMarketplaceTooltip(javax.swing.JComponent component, String description)
    {
        component.setToolTipText(description);
        component.getAccessibleContext().setAccessibleName(description);
    }

    private void searchMarketplace(boolean forceRefresh)
    {
        if (marketplaceSearchTimer != null)
        {
            marketplaceSearchTimer.stop();
        }
        int request = ++marketplaceRequest;
        marketplaceStatus = "Loading GitHub submissions…";
        marketplaceEntries = java.util.Collections.emptyList();
        hasLoadedMarketplace = true;
        renderMarketplaceResults();
        plugin.getMarketplaceCatalog().searchCollections(marketplaceSearchField.getText(), "", "",
            isMarketplacePopular, forceRefresh, (entries, error) ->
                SwingUtilities.invokeLater(() ->
                {
                    if (request != marketplaceRequest)
                    {
                        return;
                    }
                    marketplaceEntries = entries;
                    loadedMarketplacePreviews.clear();
                    loadingMarketplacePreviews.clear();
                    expandedMarketplaceEntries.clear();
                    marketplaceStatus = error != null ? error
                        : (isMarketplacePopular ? "Sorted by upvotes" : "Sorted by newest") + " · "
                            + entries.size() + (entries.size() == 1 ? " collection found" : " collections found");
                    if (libraryPage == LibraryPage.MARKETPLACE && (lastGuide == null || lastGuide.getRoutine() == null))
                    {
                        renderMarketplaceResults();
                    }
                }));
    }

    private void addMarketplaceEntry(JPanel sections, GitHubRoutineCatalog.MarketplaceEntry entry)
    {
        JPanel entryView = createVerticalPanel();
        renderMarketplaceEntry(entryView, entry);
        sections.add(entryView);
    }

    private void renderMarketplaceEntry(JPanel sections, GitHubRoutineCatalog.MarketplaceEntry entry)
    {
        Runnable refreshView = () ->
        {
            sections.removeAll();
            renderMarketplaceEntry(sections, entry);
            sections.revalidate();
            sections.repaint();
        };
        String key = entry.preview.id;
        JPanel card = createExpandableImportCard();
        JPanel contents = createVerticalPanel();
        card.add(contents, BorderLayout.NORTH);
        SidebarButton title = new SidebarButton(entry.preview.name,
            expandedMarketplaceEntries.contains(key) ? SidebarIcon.Symbol.COLLAPSE : SidebarIcon.Symbol.EXPAND,
            BUTTON_BACKGROUND, TEXT);
        title.setHorizontalAlignment(JButton.LEFT);
        title.setFont(title.getFont().deriveFont(java.awt.Font.BOLD, 16f));
        setMarketplaceTooltip(title, entry.preview.name);
        title.addActionListener(event ->
        {
            if (expandedMarketplaceEntries.remove(key))
            {
                refreshView.run();
                return;
            }
            expandedMarketplaceEntries.add(key);
            if (!loadedMarketplacePreviews.contains(key) && loadingMarketplacePreviews.add(key))
            {
                int request = marketplaceRequest;
                plugin.getMarketplaceCatalog().loadPreview(entry, error -> SwingUtilities.invokeLater(() ->
                {
                    if (request != marketplaceRequest)
                    {
                        return;
                    }
                    loadingMarketplacePreviews.remove(key);
                    if (error == null)
                    {
                        loadedMarketplacePreviews.add(key);
                    }
                    else
                    {
                        expandedMarketplaceEntries.remove(key);
                        marketplaceStatus = "Could not preview collection. " + error;
                    }
                    if (libraryPage == LibraryPage.MARKETPLACE && (lastGuide == null || lastGuide.getRoutine() == null))
                    {
                        if (sections.isShowing())
                        {
                            refreshView.run();
                        }
                        else
                        {
                            refresh(false, lastGuide, lastRoutines);
                        }
                    }
                }));
            }
            refreshView.run();
        });
        contents.add(title);
        contents.add(subheading(entry.votes + " upvotes · Issue #" + entry.issueNumber));
        if (expandedMarketplaceEntries.contains(key))
        {
            JPanel actions = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.CENTER, 5, 0));
            actions.setOpaque(false);
            actions.add(marketplaceAction(SidebarIcon.Symbol.IMPORT, "Save to Imports", GOLD, () -> plugin.importRoutine(entry.code)));
            actions.add(marketplaceAction(SidebarIcon.Symbol.EXTERNAL, "View issue on GitHub", TEXT, () ->
                net.runelite.client.util.LinkBrowser.browse("https://github.com/" + GitHubRoutineCatalog.REPOSITORY
                    + "/issues/" + entry.issueNumber)));
            contents.add(Box.createVerticalStrut(5));
            contents.add(actions);
            if (loadedMarketplacePreviews.contains(key))
            {
                JPanel folders = createVerticalPanel();
                folders.setBorder(BorderFactory.createEmptyBorder(6, 6, 0, 6));
                addImportedFolder(folders, entry.preview, false, true, refreshView);
                addImportedFolder(folders, entry.preview, true, true, refreshView);
                contents.add(folders);
            }
            else
            {
                contents.add(subheading("Loading preview…"));
            }
        }
        sections.add(card);
        sections.add(Box.createVerticalStrut(5));
    }

    private void addImportSections(JPanel sections, List<SavedImport> imports)
    {
        if (isLibrarySearchActive())
        {
            addImportSection(sections, "Saved", imports);
            return;
        }
        List<SavedImport> favourites = imports.stream().filter(saved -> saved.isFavourite)
            .collect(java.util.stream.Collectors.toList());
        List<SavedImport> recent = imports.stream().filter(saved -> Math.max(saved.createdAt, saved.lastUsedAt) > 0)
            .sorted(java.util.Comparator.comparingLong((SavedImport saved) -> Math.max(saved.createdAt, saved.lastUsedAt)).reversed())
            .limit(5).collect(java.util.stream.Collectors.toList());
        List<SavedImport> mostUsed = imports.stream().filter(saved -> saved.usageCount > 0)
            .sorted(java.util.Comparator.comparingInt((SavedImport saved) -> saved.usageCount).reversed())
            .limit(5).collect(java.util.stream.Collectors.toList());
        addImportSection(sections, "Favourites", favourites);
        addImportSection(sections, "Recent", recent);
        addImportSection(sections, "Most Used", mostUsed);
        addImportSection(sections, "Saved", imports);
    }

    private final java.util.Set<String> expandedImportSections = new java.util.HashSet<>();
    private final java.util.Set<String> expandedImportItems = new java.util.HashSet<>();

    private void addImportSection(JPanel sections, String title, List<SavedImport> imports)
    {
        JPanel sectionView = createVerticalPanel();
        renderImportSection(sectionView, title, imports);
        sections.add(sectionView);
    }

    private void renderImportSection(JPanel sections, String title, List<SavedImport> imports)
    {
        Runnable refreshView = () ->
        {
            sections.removeAll();
            renderImportSection(sections, title, imports);
            sections.revalidate();
            sections.repaint();
        };
        boolean isSearching = isLibrarySearchActive();
        boolean isExpanded = isSearching ? !searchCollapsedImportSections.contains(title) : expandedImportSections.contains(title);
        SidebarButton heading = new SidebarButton(title + " (" + imports.size() + ")",
            isExpanded ? SidebarIcon.Symbol.COLLAPSE : SidebarIcon.Symbol.EXPAND, BUTTON_BACKGROUND, TEXT);
        heading.setHorizontalAlignment(JButton.LEFT);
        heading.setFont(heading.getFont().deriveFont(java.awt.Font.BOLD, 16f));
        heading.setAlignmentX(LEFT_ALIGNMENT);
        heading.setMaximumSize(new Dimension(Integer.MAX_VALUE, heading.getPreferredSize().height));
        heading.addActionListener(event ->
        {
            if (isSearching)
            {
                if (isExpanded)
                {
                    searchCollapsedImportSections.add(title);
                }
                else
                {
                    searchCollapsedImportSections.remove(title);
                }
            }
            else if (isExpanded)
            {
                expandedImportSections.remove(title);
            }
            else
            {
                expandedImportSections.add(title);
            }
            refreshView.run();
        });
        sections.add(heading);
        sections.add(Box.createVerticalStrut(5));
        if (!isExpanded)
        {
            return;
        }
        String limitKey = "imports:" + title;
        int limit = visibleListLimits.getOrDefault(limitKey, LIBRARY_PAGE_SIZE);
        for (SavedImport saved : imports.subList(0, Math.min(limit, imports.size())))
        {
            JPanel card = createExpandableImportCard();
            JPanel cardContents = createVerticalPanel();
            String importKey = "import:" + saved.id;
            addImportBrowserToggle(cardContents, importKey, saved.name, () ->
                plugin.updateImport(saved.id, saved.isFavourite, true, false), refreshView);
            card.add(cardContents, BorderLayout.NORTH);
            if (!expandedImportItems.contains(importKey))
            {
                sections.add(card);
                sections.add(Box.createVerticalStrut(5));
                continue;
            }
            JPanel actions = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 4, 0));
            actions.setOpaque(false);
            addIconButton(actions, SidebarIcon.Symbol.IMPORT, "Add to library", GOLD, () -> plugin.consumeImport(saved.id));
            addIconButton(actions, saved.isFavourite ? SidebarIcon.Symbol.STAR_FILLED : SidebarIcon.Symbol.STAR,
                saved.isFavourite ? "Remove from favourites" : "Add to favourites", GOLD,
                () -> plugin.updateImport(saved.id, !saved.isFavourite, false, false));
            addIconButton(actions, SidebarIcon.Symbol.DELETE, "Delete import", DANGER,
                () ->
                {
                    if (JOptionPane.showConfirmDialog(this, "Delete this saved import?", "Delete import",
                        JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION)
                    {
                        plugin.updateImport(saved.id, false, false, true);
                    }
                });
            cardContents.add(actions);
            JPanel contents = createVerticalPanel();
            contents.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 0));
            addImportedFolder(contents, saved, false, false, refreshView);
            addImportedFolder(contents, saved, true, false, refreshView);
            cardContents.add(Box.createVerticalStrut(6));
            cardContents.add(contents);
            sections.add(card);
            sections.add(Box.createVerticalStrut(5));
        }
        if (limit < imports.size())
        {
            addSectionButton(sections, styledButton("Show more", SidebarIcon.Symbol.EXPAND, BUTTON_BACKGROUND, TEXT, () ->
            {
                visibleListLimits.put(limitKey, limit + LIBRARY_PAGE_SIZE);
                refreshView.run();
            }));
        }
    }

    private void addImportBrowserToggle(JPanel parent, String key, String name, Runnable onExpand, Runnable refreshView)
    {
        boolean isExpanded = expandedImportItems.contains(key);
        SidebarButton button = new SidebarButton(name, isExpanded ? SidebarIcon.Symbol.COLLAPSE : SidebarIcon.Symbol.EXPAND,
            CARD_BACKGROUND, TEXT);
        button.setToolTipText(isExpanded ? "Collapse " + name : "Expand " + name);
        button.setHorizontalAlignment(JButton.LEFT);
        button.setFont(button.getFont().deriveFont(java.awt.Font.BOLD, 16f));
        button.setBorder(BorderFactory.createEmptyBorder(4, 5, 4, 5));
        button.setAlignmentX(LEFT_ALIGNMENT);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, button.getPreferredSize().height));
        button.addActionListener(event ->
        {
            if (isExpanded)
            {
                expandedImportItems.remove(key);
            }
            else
            {
                expandedImportItems.add(key);
                onExpand.run();
            }
            refreshView.run();
        });
        parent.add(button);
        parent.add(Box.createVerticalStrut(4));
    }

    private JPanel createExpandableImportCard()
    {
        return new SidebarCard(new BorderLayout(3, 5), CARD_BACKGROUND, CARD_BORDER)
        {
            @Override
            public Dimension getMaximumSize()
            {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }
        };
    }

    private void addImportedFolder(JPanel parent, SavedImport saved, boolean isSubroutine, boolean isReadOnly, Runnable refreshView)
    {
        List<Routine> routines = saved.routines.stream().filter(routine -> routine.isSubroutine == isSubroutine)
            .collect(java.util.stream.Collectors.toList());
        String folderKey = saved.id + ":folder:" + isSubroutine;
        addImportBrowserToggle(parent, folderKey, (isSubroutine ? "Subroutines" : "Routines") + " (" + routines.size() + ")",
            () -> {}, refreshView);
        if (!expandedImportItems.contains(folderKey))
        {
            return;
        }
        JPanel entries = createVerticalPanel();
        entries.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 0));
        for (Routine routine : routines)
        {
            String routineKey = saved.id + ":routine:" + routine.id;
            JPanel routineCard = createExpandableImportCard();
            renderImportedRoutineCard(routineCard, saved, routine, routineKey, isReadOnly);
            entries.add(routineCard);
            entries.add(Box.createVerticalStrut(5));
        }
        parent.add(entries);
    }

    private void renderImportedRoutineCard(JPanel card, SavedImport saved, Routine routine,
        String routineKey, boolean isReadOnly)
    {
        Runnable refreshCard = () ->
        {
            card.removeAll();
            renderImportedRoutineCard(card, saved, routine, routineKey, isReadOnly);
            card.revalidate();
            card.repaint();
        };
        JPanel contents = createVerticalPanel();
        contents.add(createImportedRoutineTitle(routine, routineKey, refreshCard));
        card.add(contents, BorderLayout.NORTH);
        if (!expandedImportItems.contains(routineKey))
        {
            return;
        }

        JPanel details = createVerticalPanel();
        details.add(Box.createVerticalStrut(6));
        if (!isReadOnly)
        {
            JPanel actions = new JPanel(new GridLayout(1, 2, 2, 0));
            actions.setOpaque(false);
            addIconButton(actions, SidebarIcon.Symbol.PLAY, "Play imported routine", GOLD,
                () -> plugin.startImportPreview(saved, routine));
            addIconButton(actions, SidebarIcon.Symbol.DELETE, "Delete imported routine", DANGER, () ->
            {
                if (JOptionPane.showConfirmDialog(this, "Remove this entry from the import?", "Delete entry",
                    JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION)
                {
                    plugin.deleteImportedRoutine(saved.id, routine.id);
                }
            });
            details.add(actions);
            details.add(Box.createVerticalStrut(6));
        }
        JPanel steps = createVerticalPanel();
        steps.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 6));
        for (int index = 0; index < routine.steps.size(); index++)
        {
            steps.add(createStepCard(routine.steps.get(index), index, false));
            steps.add(Box.createVerticalStrut(3));
        }
        details.add(steps);
        contents.add(details);
    }

    private JPanel createImportedRoutineTitle(Routine routine, String routineKey, Runnable refreshView)
    {
        boolean isExpanded = expandedImportItems.contains(routineKey);
        SidebarButton toggle = new SidebarButton("", null, BUTTON_BACKGROUND, TEXT);
        toggle.setLayout(new BorderLayout(5, 0));
        toggle.setBorder(BorderFactory.createEmptyBorder(6, 7, 6, 7));
        JLabel expandIcon = new JLabel(new SidebarIcon(
            isExpanded ? SidebarIcon.Symbol.COLLAPSE : SidebarIcon.Symbol.EXPAND, TEXT));
        toggle.add(expandIcon, BorderLayout.WEST);
        JLabel title = heading(routine.name);
        title.setFont(title.getFont().deriveFont(java.awt.Font.BOLD, 20f));
        title.setHorizontalAlignment(JLabel.CENTER);
        toggle.add(title, BorderLayout.CENTER);
        toggle.setToolTipText((isExpanded ? "Collapse " : "Expand ") + routine.name);
        toggle.addActionListener(event ->
        {
            if (isExpanded)
            {
                expandedImportItems.remove(routineKey);
            }
            else
            {
                expandedImportItems.add(routineKey);
            }
            refreshView.run();
        });
        JLabel count = subheading(routine.steps.size() + (routine.steps.size() == 1 ? " step" : " steps"));
        count.setFont(count.getFont().deriveFont(java.awt.Font.BOLD, 16f));
        count.setForeground(TEXT);
        toggle.add(count, BorderLayout.EAST);
        toggle.setMaximumSize(new Dimension(Integer.MAX_VALUE, toggle.getPreferredSize().height));
        JPanel titleRow = new JPanel(new BorderLayout());
        titleRow.setOpaque(false);
        titleRow.add(toggle, BorderLayout.CENTER);
        titleRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, toggle.getPreferredSize().height));
        return titleRow;
    }

    private void showImportPlayback(RoutineGuide guide)
    {
        Routine routine = guide.getRoutine();
        if (displayedImportPreviewRoutine != routine)
        {
            displayedImportPreviewRoutine = routine;
            selectedImportPreviewIndex = -1;
        }
        JPanel header = createVerticalPanel();
        JLabel title = heading(routine.name);
        title.setFont(title.getFont().deriveFont(java.awt.Font.BOLD, 20f));
        title.setIcon(new SidebarIcon(routine.isSubroutine ? SidebarIcon.Symbol.SUBROUTINE : SidebarIcon.Symbol.INVENTORY, GOLD));
        header.add(title);
        header.add(subheading("Import preview · Read only"));
        header.add(Box.createVerticalStrut(6));
        JPanel controls = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 4, 0));
        controls.setOpaque(false);
        addIconButton(controls, SidebarIcon.Symbol.PREVIOUS, "Previous step", TEXT, () -> plugin.changeStep(false));
        addIconButton(controls, SidebarIcon.Symbol.NEXT, "Next step", TEXT, () -> plugin.changeStep(true));
        addIconButton(controls, SidebarIcon.Symbol.STOP, "Stop preview", DANGER, plugin::stopGuide);
        header.add(controls);
        header.add(Box.createVerticalStrut(6));
        add(header, BorderLayout.NORTH);

        JPanel steps = createVerticalPanel();
        List<SidebarCard> previewRows = new java.util.ArrayList<>();
        JPanel currentRow = null;
        for (int index = 0; index < routine.steps.size(); index++)
        {
            boolean isCurrent = index == guide.getStepIndex();
            SidebarCard row = (SidebarCard) createStepCard(routine.steps.get(index), index, isCurrent);
            previewRows.add(row);
            row.setSelected(index == selectedImportPreviewIndex, isCurrent ? CURRENT_ACCENT : GOLD);
            int stepIndex = index;
            java.awt.event.MouseAdapter jump = new java.awt.event.MouseAdapter()
            {
                @Override
                public void mouseClicked(java.awt.event.MouseEvent event)
                {
                    if (!javax.swing.SwingUtilities.isLeftMouseButton(event))
                    {
                        return;
                    }
                    selectedImportPreviewIndex = stepIndex;
                    for (int rowIndex = 0; rowIndex < previewRows.size(); rowIndex++)
                    {
                        SidebarCard previewRow = previewRows.get(rowIndex);
                        previewRow.setSelected(rowIndex == stepIndex,
                            rowIndex == guide.getStepIndex() ? CURRENT_ACCENT : GOLD);
                        previewRow.repaint();
                    }
                    if (event.getClickCount() == 2)
                    {
                        plugin.jumpToStep(routine, stepIndex);
                    }
                }
            };
            row.addMouseListener(jump);
            for (java.awt.Component child : row.getComponents())
            {
                child.addMouseListener(jump);
            }
            steps.add(row);
            steps.add(Box.createVerticalStrut(4));
            if (isCurrent)
            {
                currentRow = row;
            }
        }
        stepScroll.setViewportView(steps);
        add(stepScroll, BorderLayout.CENTER);
        JPanel selected = currentRow;
        if (selected != null)
        {
            SwingUtilities.invokeLater(() -> selected.scrollRectToVisible(
                new java.awt.Rectangle(0, 0, selected.getWidth(), selected.getHeight())));
        }
    }

    private void addSectionTitle(JPanel sections, String title, SidebarIcon.Symbol symbol)
    {
        JLabel label = heading(title);
        label.setFont(label.getFont().deriveFont(java.awt.Font.BOLD, 20f));
        label.setIcon(new SidebarIcon(symbol, GOLD));
        label.setIconTextGap(6);
        sections.add(label);
        sections.add(Box.createVerticalStrut(5));
    }

    private void addRecordButton(JPanel sections, String label, boolean isSubroutine)
    {
        SidebarButton button = styledButton(label, SidebarIcon.Symbol.RECORD, new Color(175, 54, 49), Color.WHITE,
            () -> plugin.startRecording(isSubroutine));
        addSectionButton(sections, button);
    }

    private void addSectionButton(JPanel sections, SidebarButton button)
    {
        button.setBorder(BorderFactory.createEmptyBorder(6, 7, 6, 7));
        button.setHorizontalAlignment(JButton.LEFT);
        button.setAlignmentX(LEFT_ALIGNMENT);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, button.getPreferredSize().height));
        sections.add(button);
        sections.add(Box.createVerticalStrut(5));
    }

    private void createCategory(boolean isSubroutine)
    {
        RoutineCategory category = new RoutineCategory();
        if (CategoryEditor.edit(this, category, plugin.getItemManager()))
        {
            plugin.saveCategory(null, category.name, category.selectedIcon(), category.itemIconId, isSubroutine);
        }
    }

    private void extractSubroutine(List<Routine> routines)
    {
        List<Routine> sources = RoutineCollections.recorded(routines.stream()
            .filter(routine -> routine.steps != null && !routine.steps.isEmpty())
            .collect(java.util.stream.Collectors.toList()));
        if (sources.isEmpty())
        {
            JOptionPane.showMessageDialog(this, "Save a routine with steps first.");
            return;
        }
        extractionReturnRoutine = null;
        beginExtraction(sources.get(0));
    }

    private void extractSubroutineFromPlayback(Routine routine, int currentIndex)
    {
        if (routine.steps == null || routine.steps.isEmpty())
        {
            return;
        }
        extractionReturnRoutine = routine;
        extractionReturnIndex = currentIndex;
        beginExtraction(routine);
        plugin.stopGuide();
    }

    private void copyRoutineToSubroutines(Routine routine)
    {
        if (routine.steps == null || routine.steps.isEmpty())
        {
            return;
        }
        plugin.extractSubroutine(routine, 0, routine.steps.size() - 1, routine.name, null, copy ->
        {
            expandedSections.add(RoutineSection.SUBROUTINE_RECORDED);
            refresh(false, lastGuide, lastRoutines);
        });
    }

    private void beginExtraction(Routine source)
    {
        extractionSource = source;
        resetExtractionRange();
        extractionCategory = new javax.swing.JComboBox<>();
        extractionCategory.setFont(extractionCategory.getFont().deriveFont(16f));
        extractionCategory.setBackground(BUTTON_BACKGROUND);
        extractionCategory.setForeground(TEXT);
        extractionCategory.addItem(null);
        for (RoutineCategory category : plugin.getCategories())
        {
            if (category.isAvailableFor(true))
            {
                extractionCategory.addItem(category);
            }
        }
        extractionCategory.setRenderer((items, category, index, isSelected, hasFocus) ->
        {
            JLabel label = (JLabel) new javax.swing.DefaultListCellRenderer().getListCellRendererComponent(items,
                category == null ? "Uncategorised" : category.hasName() ? category.name : "", index, isSelected, hasFocus);
            if (category != null)
            {
                applyCategoryIcon(label, category);
            }
            label.setFont(extractionCategory.getFont());
            return label;
        });
        isExtractingSubroutine = true;
        displayedRoutineId = null;
        refresh(false, lastGuide, lastRoutines);
    }

    private void resetExtractionRange()
    {
        extractionStartIndex = -1;
        extractionEndIndex = -1;
        extractionSelectedIndex = -1;
        isChoosingExtractionEnd = false;
    }

    private void showExtractionPage()
    {
        SidebarCard form = new SidebarCard(new BorderLayout(), CARD_BACKGROUND, CARD_BORDER);
        JPanel header = createVerticalPanel();
        header.setOpaque(false);
        JLabel title = new JLabel("Extract Subroutine",
            new SidebarIcon(SidebarIcon.Symbol.EXTRACT, GOLD), JLabel.LEFT);
        title.setFont(title.getFont().deriveFont(java.awt.Font.BOLD, 20f));
        title.setForeground(TEXT);
        header.add(title);
        JLabel help = new JLabel("Select the first and last steps to copy.");
        help.setFont(help.getFont().deriveFont(16f));
        help.setForeground(MUTED);
        header.add(help);
        header.add(Box.createVerticalStrut(8));

        List<Routine> sources = RoutineCollections.recorded(lastRoutines.stream()
            .filter(routine -> routine.steps != null && !routine.steps.isEmpty())
            .collect(java.util.stream.Collectors.toList()));
        javax.swing.JComboBox<Routine> source = new javax.swing.JComboBox<>(sources.toArray(new Routine[0]));
        source.setFont(source.getFont().deriveFont(16f));
        source.setRenderer((items, routine, index, isSelected, hasFocus) ->
        {
            java.awt.Component label = new javax.swing.DefaultListCellRenderer().getListCellRendererComponent(items,
                routine == null ? "" : routine.name, index, isSelected, hasFocus);
            label.setFont(source.getFont());
            return label;
        });
        source.setSelectedItem(extractionSource);
        source.addActionListener(event ->
        {
            Routine selected = (Routine) source.getSelectedItem();
            if (selected == null || Objects.equals(selected.id, extractionSource.id))
            {
                return;
            }
            extractionSource = selected;
            resetExtractionRange();
            displayedRoutineId = null;
            refresh(false, lastGuide, lastRoutines);
        });
        header.add(extractionFieldLabel("Source routine"));
        header.add(source);
        header.add(extractionFieldLabel("Category"));
        header.add(extractionCategory);
        header.add(Box.createVerticalStrut(9));

        JLabel range = new JLabel(extractionStartIndex < 0 ? "No steps selected"
            : isChoosingExtractionEnd ? "Select the last step, or save one step"
            : "Steps " + (extractionStartIndex + 1) + " to " + (extractionEndIndex + 1)
                + " (" + (extractionEndIndex - extractionStartIndex + 1) + " selected)");
        range.setForeground(CURRENT_ACCENT);
        range.setFont(range.getFont().deriveFont(java.awt.Font.BOLD, 15f));
        header.add(range);
        header.add(Box.createVerticalStrut(5));

        JPanel actions = new JPanel(new GridLayout(1, 2, 3, 0));
        actions.setOpaque(false);
        extractionSaveButton = styledButton("Extract", SidebarIcon.Symbol.EXTRACT,
            BUTTON_BACKGROUND, GOLD, this::saveExtractedSubroutine);
        actions.add(extractionSaveButton);
        actions.add(styledButton("Cancel", SidebarIcon.Symbol.DELETE, BUTTON_BACKGROUND, TEXT, () ->
        {
            isExtractingSubroutine = false;
            extractionSaveButton = null;
            displayedRoutineId = null;
            if (extractionReturnRoutine != null)
            {
                Routine routine = extractionReturnRoutine;
                extractionReturnRoutine = null;
                plugin.startGuideFrom(routine, extractionReturnIndex);
            }
            else
            {
                refresh(false, lastGuide, lastRoutines);
            }
        }));
        updateExtractionSaveButton();
        header.add(actions);
        form.add(header, BorderLayout.CENTER);
        add(form, BorderLayout.NORTH);
        addStepList(extractionSource, extractionSelectedIndex, false);
        add(stepScroll, BorderLayout.CENTER);
    }

    private JLabel extractionFieldLabel(String text)
    {
        JLabel label = new JLabel(text);
        label.setForeground(TEXT);
        label.setFont(label.getFont().deriveFont(java.awt.Font.BOLD, 16f));
        label.setBorder(BorderFactory.createEmptyBorder(7, 0, 3, 0));
        return label;
    }

    private void selectExtractionStep(int index)
    {
        extractionSelectedIndex = index;
        if (!isChoosingExtractionEnd)
        {
            extractionStartIndex = index;
            extractionEndIndex = index;
            isChoosingExtractionEnd = true;
        }
        else
        {
            int firstIndex = extractionStartIndex;
            extractionStartIndex = Math.min(firstIndex, index);
            extractionEndIndex = Math.max(firstIndex, index);
            isChoosingExtractionEnd = false;
        }
        shouldPreserveScrollOnJump = true;
        refresh(false, lastGuide, lastRoutines);
    }

    private void updateExtractionSaveButton()
    {
        if (extractionSaveButton != null)
        {
            boolean isCompleteRange = extractionStartIndex >= 0 && ConditionalBlocks.isBalanced(
                extractionSource.steps.subList(extractionStartIndex, extractionEndIndex + 1));
            extractionSaveButton.setEnabled(isCompleteRange);
            extractionSaveButton.setToolTipText(isCompleteRange || extractionStartIndex < 0
                ? null : "Include both IF and End IF in the range");
        }
    }

    private void saveExtractedSubroutine()
    {
        if (extractionStartIndex < 0)
        {
            return;
        }
        String name = (String) JOptionPane.showInputDialog(this, "Name:", "Extract Subroutine",
            JOptionPane.PLAIN_MESSAGE, null, null, null);
        if (name == null || name.trim().isEmpty())
        {
            return;
        }
        RoutineCategory category = (RoutineCategory) extractionCategory.getSelectedItem();
        plugin.extractSubroutine(extractionSource, extractionStartIndex, extractionEndIndex,
            name.trim(), category == null ? null : category.id, routine ->
            {
                isExtractingSubroutine = false;
                extractionReturnRoutine = null;
                extractionSaveButton = null;
                expandedSections.add(RoutineSection.SUBROUTINE_RECORDED);
                plugin.startGuideFrom(routine, 0);
            });
    }

    private void addRoutineSection(JPanel sections, RoutineSection section, List<Routine> routines)
    {
        JPanel sectionView = createVerticalPanel();
        renderRoutineSection(sectionView, section, routines);
        sections.add(sectionView);
    }

    private void renderRoutineSection(JPanel sections, RoutineSection section, List<Routine> routines)
    {
        boolean isSearching = isLibrarySearchActive();
        boolean isExpanded = isSearching ? !searchCollapsedRoutineSections.contains(section) : expandedSections.contains(section);
        Runnable refreshView = () ->
        {
            sections.removeAll();
            renderRoutineSection(sections, section, routines);
            sections.revalidate();
            sections.repaint();
        };
        SidebarButton heading = new SidebarButton(section.title + " (" + routines.size() + ")",
            isExpanded ? SidebarIcon.Symbol.COLLAPSE : SidebarIcon.Symbol.EXPAND, BUTTON_BACKGROUND, TEXT);
        heading.setHorizontalAlignment(JButton.LEFT);
        heading.setFont(heading.getFont().deriveFont(java.awt.Font.BOLD, 16f));
        heading.setToolTipText((isExpanded ? "Collapse " : "Expand ") + section.title + " (" + routines.size() + ")");
        heading.setAlignmentX(LEFT_ALIGNMENT);
        heading.setMaximumSize(new Dimension(Integer.MAX_VALUE, heading.getPreferredSize().height));
        heading.addActionListener(event ->
        {
            if (isSearching)
            {
                if (isExpanded)
                {
                    searchCollapsedRoutineSections.add(section);
                }
                else
                {
                    searchCollapsedRoutineSections.remove(section);
                }
            }
            else if (isExpanded)
            {
                expandedSections.remove(section);
            }
            else
            {
                expandedSections.add(section);
            }
            refreshView.run();
        });
        sections.add(heading);
        sections.add(Box.createVerticalStrut(5));
        if (!isExpanded)
        {
            return;
        }
        if (!isSearching && (section == RoutineSection.RECORDED || section == RoutineSection.SUBROUTINE_RECORDED))
        {
            boolean isSubroutine = section == RoutineSection.SUBROUTINE_RECORDED;
            addSectionButton(sections, styledButton("New Category", SidebarIcon.Symbol.FOLDER_ADD,
                BUTTON_BACKGROUND, TEXT, () -> createCategory(isSubroutine)));
            addRecordedCategories(sections, routines, section);
            return;
        }
        String limitKey = section.name();
        int limit = visibleListLimits.getOrDefault(limitKey, LIBRARY_PAGE_SIZE);
        for (Routine routine : routines.subList(0, Math.min(limit, routines.size())))
        {
            sections.add(createRoutineCard(routine));
            sections.add(Box.createVerticalStrut(5));
        }
        if (limit < routines.size())
        {
            addSectionButton(sections, styledButton("Show more", SidebarIcon.Symbol.EXPAND, BUTTON_BACKGROUND, TEXT, () ->
            {
                visibleListLimits.put(limitKey, limit + LIBRARY_PAGE_SIZE);
                refreshView.run();
            }));
        }
    }

    private void addRecordedCategories(JPanel sections, List<Routine> routines, RoutineSection section)
    {
        for (RoutineCategory category : plugin.getCategories())
        {
            if (!category.isAvailableFor(section == RoutineSection.SUBROUTINE_RECORDED))
            {
                continue;
            }
            addCategorySection(sections, routines, category.id, category.displayName(), section);
        }
        addCategorySection(sections, routines, null, "Uncategorised", section);
    }

    private void addCategorySection(JPanel sections, List<Routine> routines, String categoryId, String name, RoutineSection section)
    {
        JPanel categoryView = createVerticalPanel();
        renderCategorySection(categoryView, routines, categoryId, name, section);
        sections.add(categoryView);
    }

    private void renderCategorySection(JPanel sections, List<Routine> routines, String categoryId, String name, RoutineSection section)
    {
        String expansionKey = section.name() + ":" + (categoryId == null ? UNCATEGORISED : categoryId);
        boolean isExpanded = expandedCategories.contains(expansionKey);
        List<Routine> categoryRoutines = RoutineCollections.inCategory(routines, categoryId);
        JPanel header = new JPanel(new BorderLayout(3, 0));
        header.setOpaque(false);
        RoutineCategory displayedCategory = categoriesById.get(categoryId);
        String categoryLabel = plugin.shouldShowCategoryNames() && (displayedCategory == null || displayedCategory.hasName())
            ? name + " (" + categoryRoutines.size() + ")" : String.valueOf(categoryRoutines.size());
        SidebarButton toggle = new SidebarButton(categoryLabel,
            isExpanded ? SidebarIcon.Symbol.COLLAPSE : SidebarIcon.Symbol.EXPAND, CARD_BACKGROUND, TEXT);
        toggle.setHorizontalAlignment(JButton.LEFT);
        toggle.setToolTipText(name + " — expand or collapse. Drop a routine here to move it into this category.");
        toggle.getAccessibleContext().setAccessibleName(name + " category");
        header.add(createCategoryIcon(displayedCategory, name), BorderLayout.WEST);
        toggle.addActionListener(event ->
        {
            if (isExpanded)
            {
                expandedCategories.remove(expansionKey);
            }
            else
            {
                expandedCategories.add(expansionKey);
            }
            sections.removeAll();
            renderCategorySection(sections, routines, categoryId, name, section);
            sections.revalidate();
            sections.repaint();
        });
        new RoutineDragHandler(plugin, null, categoryId, null, toggle,
            section == RoutineSection.SUBROUTINE_RECORDED).attach(toggle, false);
        header.add(toggle, BorderLayout.CENTER);
        if (categoryId != null)
        {
            SidebarButton manage = new SidebarButton("", SidebarIcon.Symbol.MORE, BUTTON_BACKGROUND, TEXT);
            manage.setToolTipText("Manage category");
            manage.getAccessibleContext().setAccessibleName("Manage " + name);
            manage.setBorder(BorderFactory.createEmptyBorder(3, 4, 3, 4));
            manage.addActionListener(event ->
            {
                javax.swing.JPopupMenu menu = new javax.swing.JPopupMenu();
                javax.swing.JMenuItem edit = new javax.swing.JMenuItem("Edit category");
                edit.addActionListener(action ->
                {
                    RoutineCategory category = categoriesById.get(categoryId);
                    if (category != null && CategoryEditor.edit(this, category, plugin.getItemManager()))
                    {
                        plugin.saveCategory(categoryId, category.name, category.selectedIcon(), category.itemIconId);
                    }
                });
                javax.swing.JMenuItem delete = new javax.swing.JMenuItem("Delete category");
                delete.addActionListener(action ->
                {
                    if (JOptionPane.showConfirmDialog(this, "Delete this category? Its routines will become uncategorised.",
                        "Delete category", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION)
                    {
                        expandedCategories.remove(expansionKey);
                        plugin.deleteCategory(categoryId);
                    }
                });
                javax.swing.JMenuItem export = new javax.swing.JMenuItem("Export category");
                export.setEnabled(!categoryRoutines.isEmpty());
                export.addActionListener(action -> exportCollection(categoryRoutines));
                menu.add(edit);
                menu.add(export);
                menu.add(delete);
                menu.show(manage, 0, manage.getHeight());
            });
            header.add(manage, BorderLayout.EAST);
        }
        header.setMaximumSize(new Dimension(Integer.MAX_VALUE, header.getPreferredSize().height));
        sections.add(header);
        sections.add(Box.createVerticalStrut(4));
        if (!isExpanded)
        {
            return;
        }
        if (categoryRoutines.isEmpty())
        {
            sections.add(subheading("Drop a routine here."));
        }
        String limitKey = "category:" + expansionKey;
        int limit = visibleListLimits.getOrDefault(limitKey, LIBRARY_PAGE_SIZE);
        for (Routine routine : categoryRoutines.subList(0, Math.min(limit, categoryRoutines.size())))
        {
            JPanel card = createRoutineCard(routine);
            if (!isSelectingRoutines)
            {
                installRoutineDrag(card, routine, categoryId);
            }
            sections.add(card);
            sections.add(Box.createVerticalStrut(5));
        }
        if (limit < categoryRoutines.size())
        {
            addSectionButton(sections, styledButton("Show more", SidebarIcon.Symbol.EXPAND, BUTTON_BACKGROUND, TEXT, () ->
            {
                visibleListLimits.put(limitKey, limit + LIBRARY_PAGE_SIZE);
                sections.removeAll();
                renderCategorySection(sections, routines, categoryId, name, section);
                sections.revalidate();
                sections.repaint();
            }));
        }
    }

    private void exportCollection(List<Routine> routines)
    {
        if (routines.isEmpty())
        {
            return;
        }
        try
        {
            RoutineShareDialog.showExport(this, plugin.exportCollection(routines, plugin.getCategories()));
        }
        catch (IllegalArgumentException exception)
        {
            JOptionPane.showMessageDialog(this, exception.getMessage());
        }
    }

    private void installRoutineDrag(JPanel card, Routine routine, String categoryId)
    {
        RoutineDragHandler drag = new RoutineDragHandler(plugin, routine.id, categoryId, routine.id, card, routine.isSubroutine);
        drag.attach(card, true);
        JPanel title = (JPanel) ((BorderLayout) card.getLayout()).getLayoutComponent(BorderLayout.CENTER);
        attachTitleDrag(drag, title);
        card.setToolTipText("Drag to reorder or move to a category");
    }

    private void attachTitleDrag(RoutineDragHandler drag, javax.swing.JComponent component)
    {
        drag.attach(component, true);
        for (java.awt.Component child : component.getComponents())
        {
            if (child instanceof javax.swing.JComponent)
            {
                attachTitleDrag(drag, (javax.swing.JComponent) child);
            }
        }
    }

    private JLabel createCategoryIcon(RoutineCategory category, String name)
    {
        JLabel icon = new JLabel();
        if (category == null)
        {
            icon.setIcon(new SidebarIcon(SidebarIcon.Symbol.FOLDER, GOLD));
        }
        else
        {
            applyCategoryIcon(icon, category);
        }
        icon.setToolTipText(name);
        return icon;
    }

    private void applyCategoryIcon(JLabel label, RoutineCategory category)
    {
        if (category.itemIconId > 0)
        {
            net.runelite.client.util.AsyncBufferedImage image = plugin.getItemManager().getImage(category.itemIconId);
            if (image != null)
            {
                image.addTo(label);
            }
            return;
        }
        if (category.selectedIcon() != null)
        {
            label.setIcon(new SidebarIcon(category.selectedIcon(), GOLD));
        }
    }

    private JPanel createRoutineCard(Routine routine)
    {
        SidebarCard row = new SidebarCard(new BorderLayout(3, 5), CARD_BACKGROUND, CARD_BORDER);
        JPanel title = createVerticalPanel();
        title.setOpaque(false);
        RoutineCategory category = categoriesById.get(routine.categoryId);
        if (category != null)
        {
            JPanel nameRow = new JPanel(new BorderLayout(4, 0));
            nameRow.setOpaque(false);
            JLabel categoryIcon = createCategoryIcon(category, category.displayName());
            nameRow.add(categoryIcon, BorderLayout.WEST);
            nameRow.add(heading(routine.name), BorderLayout.CENTER);
            title.add(nameRow);
        }
        else
        {
            title.add(heading(routine.name));
        }
        title.add(subheading(routine.steps.size() + (routine.steps.size() == 1 ? " step" : " steps")));
        row.add(title, BorderLayout.CENTER);
        if (isSelectingRoutines)
        {
            selectableRoutineCards.computeIfAbsent(routine.id, id -> new java.util.ArrayList<>()).add(row);
            row.setSelected(selectedRoutineIds.contains(routine.id), DANGER);
            java.awt.event.MouseAdapter selection = new java.awt.event.MouseAdapter()
            {
                @Override
                public void mouseClicked(java.awt.event.MouseEvent event)
                {
                    if (!SwingUtilities.isLeftMouseButton(event))
                    {
                        return;
                    }
                    if (!selectedRoutineIds.remove(routine.id))
                    {
                        selectedRoutineIds.add(routine.id);
                    }
                    updateRoutineSelectionCards();
                }
            };
            attachRoutineSelectionListener(row, selection);
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
            return row;
        }
        JPanel actions = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 4, 0));
        actions.setOpaque(false);
        addIconButton(actions, SidebarIcon.Symbol.PLAY, "Play routine", GOLD, () -> plugin.startGuide(routine));
        addIconButton(actions, SidebarIcon.Symbol.LOOP, routine.isLooping ? "Turn routine loop off" : "Turn routine loop on",
            routine.isLooping ? GOLD : MUTED, () -> plugin.toggleRoutineLoop(routine));
        addIconButton(actions, routine.isFavourite ? SidebarIcon.Symbol.STAR_FILLED : SidebarIcon.Symbol.STAR,
            routine.isFavourite ? "Remove from favourites" : "Add to favourites", GOLD, () -> plugin.toggleFavourite(routine));
        addIconButton(actions, SidebarIcon.Symbol.EXPORT, "Export routine", TEXT,
            () -> exportCollection(java.util.Collections.singletonList(routine)));
        addIconButton(actions, SidebarIcon.Symbol.DELETE, "Delete routine", DANGER, () ->
        {
            if (JOptionPane.showConfirmDialog(this, "Delete this routine?", "Delete routine",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION)
            {
                plugin.deleteRoutine(routine);
            }
        });
        row.add(actions, BorderLayout.SOUTH);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
        return row;
    }

    private void attachRoutineSelectionListener(java.awt.Component component, java.awt.event.MouseListener listener)
    {
        component.addMouseListener(listener);
        component.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        if (!(component instanceof java.awt.Container))
        {
            return;
        }
        for (java.awt.Component child : ((java.awt.Container) component).getComponents())
        {
            attachRoutineSelectionListener(child, listener);
        }
    }

    private void showRecordingPage()
    {
        Routine draft = plugin.getRecordingPreview();
        if (draft == null)
        {
            return;
        }
        recordingPreviewRoutine = draft;
        boolean isPaused = plugin.isRecordingPaused();
        if (isPaused && !wasRecordingPaused)
        {
            selectedPlaybackIndex = Math.max(0, draft.steps.size() - 1);
            displayedRoutineId = draft.id;
            displayedStepIndex = -1;
        }
        wasRecordingPaused = isPaused;
        JPanel content = createVerticalPanel();
        content.add(heading(isPaused ? "Recording paused" : "Recording"));
        content.add(subheading(isPaused ? "Edit steps, then resume recording."
            : plugin.isRecordingInsertedSteps() ? "Recording steps to insert"
            : plugin.isReplacingRemainder() ? "Recording replacement steps"
            : plugin.isRecordingSubroutine() ? "Recording subroutine" : "Recording routine"));
        content.add(Box.createVerticalStrut(8));
        addButton(content, isPaused ? "Resume recording" : "Pause recording", () ->
        {
            if (conditionEditingStep != null)
            {
                return;
            }
            if (waitEditor != null && !waitEditor.finishConditionIfValid())
            {
                return;
            }
            if (isPaused && loopRangeRoutine == draft && !saveLoopRange(draft))
            {
                return;
            }
            closeWaitEditor();
            closeLoopRangeSelection();
            plugin.toggleRecordingPause();
        });
        addButton(content, "Save recording", () ->
        {
            if (conditionEditingStep != null || (waitEditor != null && !waitEditor.finishConditionIfValid()))
            {
                return;
            }
            if (plugin.isReplacingRemainder() || plugin.isRecordingInsertedSteps())
            {
                if (isPaused && loopRangeRoutine == draft && !saveLoopRange(draft))
                {
                    return;
                }
                plugin.finishRecording("");
                return;
            }
            String title = plugin.isRecordingSubroutine() ? "New Subroutine Recording" : "New Routine Recording";
            String name = (String) JOptionPane.showInputDialog(this, "Name:", title,
                JOptionPane.PLAIN_MESSAGE, null, null, null);
            if (name != null && !name.trim().isEmpty())
            {
                if (isPaused && loopRangeRoutine == draft && !saveLoopRange(draft))
                {
                    return;
                }
                plugin.finishRecording(name.trim());
            }
        });
        addButton(content, "Discard recording", plugin::discardRecording);
        if (isPaused)
        {
            addTimerMenuButton(content, draft);
        }
        if (isPaused && loopRangeRoutine == draft)
        {
            content.add(createLoopRangeControls(draft));
        }
        add(content, BorderLayout.NORTH);
        if (isPaused && draft.steps.isEmpty())
        {
            addButton(content, "Record first step", () -> plugin.recordInsertedStepsInPlayback(draft, 0));
            addButton(content, "Wait for", () -> addWaitAfter(draft, null));
            addButton(content, "World hop", () -> addWorldHopAfter(draft, null));
            addButton(content, "Add condition / IF block", () ->
            {
                RoutineStep condition = new RoutineStep();
                condition.type = StepType.IF_CONDITION;
                selectedPlaybackIndex = 0;
                plugin.insertConditionalBlockAfter(draft, -1, condition,
                    () -> openConditionEditor(draft, condition, true));
            });
            addButton(content, "Insert subroutine", () -> openSubroutinePicker(draft, null));
        }
        visibleStepCards.clear();
        addStepList(draft, -1, isPaused);
        add(stepScroll, BorderLayout.CENTER);
        if (!isPaused && draft.steps.size() > displayedRecordingSize)
        {
            SwingUtilities.invokeLater(() -> stepScroll.getVerticalScrollBar().setValue(
                stepScroll.getVerticalScrollBar().getMaximum()));
        }
        displayedRecordingSize = draft.steps.size();
    }

    private void showPlaybackPage(RoutineGuide guide)
    {
        long startTime = plugin.getPerformanceDiagnostics().start();
        Routine routine = guide.getRoutine();
        int currentIndex = isEditingLeadingSuggestion(routine) ? 0 : guide.getStepIndex();
        if (!Objects.equals(routine.id, displayedRoutineId) || selectedPlaybackIndex == displayedStepIndex
            || selectedPlaybackIndex < 0)
        {
            selectedPlaybackIndex = currentIndex;
        }
        JPanel header = createVerticalPanel();
        JPanel titleRow = new JPanel(new BorderLayout(5, 0));
        titleRow.setOpaque(false);
        titleRow.add(centeredHeading(routine.name), BorderLayout.CENTER);
        JLabel progress = subheading(guide.getCurrentStep() == null ? "Complete"
            : (currentIndex + 1) + "/" + routine.steps.size());
        progress.setFont(progress.getFont().deriveFont(java.awt.Font.BOLD, 16f));
        progress.setForeground(TEXT);
        titleRow.add(progress, BorderLayout.EAST);
        titleRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, titleRow.getPreferredSize().height));
        header.add(titleRow);
        header.add(Box.createVerticalStrut(6));
        JPanel controls = new JPanel(new GridLayout(1, 4, 2, 0));
        controls.setOpaque(false);
        addIconButton(controls, SidebarIcon.Symbol.PREVIOUS, "Previous step", TEXT, () -> changePlaybackStep(false));
        addIconButton(controls, SidebarIcon.Symbol.NEXT, guide.isManualStep() ? "Resolve step manually" : "Next step", TEXT, () -> changePlaybackStep(true));
        addIconButton(controls, SidebarIcon.Symbol.LOOP, routine.isLooping ? "Turn routine loop off" : "Turn routine loop on",
            routine.isLooping ? GOLD : MUTED, () -> plugin.toggleRoutineLoop(routine));
        addIconButton(controls, SidebarIcon.Symbol.STOP, "Stop routine", DANGER, () ->
        {
            if (waitEditor != null)
            {
                closeWaitEditor();
            }
            if (conditionEditingStep != null)
            {
                cancelConditionEditor(routine);
            }
            plugin.stopGuide();
        });
        header.add(controls);
        header.add(Box.createVerticalStrut(2));
        JPanel routineOptions = new JPanel(new GridLayout(1, 2, 2, 0));
        routineOptions.setOpaque(false);
        if (!routine.isSubroutine)
        {
            addIconButton(routineOptions, SidebarIcon.Symbol.SUBROUTINE, "Copy to subroutines", TEXT,
                () -> copyRoutineToSubroutines(routine));
        }
        addIconButton(routineOptions, SidebarIcon.Symbol.EXTRACT, "Extract steps as a subroutine", TEXT,
            () -> extractSubroutineFromPlayback(routine, currentIndex));
        header.add(routineOptions);
        addTimerMenuButton(header, routine);
        if (routine.isLooping)
        {
            JLabel routineLoopStatus = subheading("Routine loop · pass " + guide.getRoutinePass());
            routineLoopStatus.setForeground(GOLD);
            header.add(routineLoopStatus);
        }
        for (com.routineautopilot.playback.LoopProgress loop : guide.getActiveLoopProgress())
        {
            JLabel loopStatus = subheading("Loop " + loop.currentPass + "/"
                + (loop.totalPasses == 0 ? "∞" : loop.totalPasses));
            loopStatus.setForeground(GOLD);
            loopStatus.setToolTipText("Loop from step " + (loop.startIndex + 1) + " to " + (loop.endIndex + 1));
            header.add(loopStatus);
        }
        if (loopRangeRoutine == routine)
        {
            header.add(createLoopRangeControls(routine));
        }
        header.add(Box.createVerticalStrut(8));
        header.add(createSuggestionRuleControls(routine));
        header.add(Box.createVerticalStrut(8));
        if (guide.getCurrentStep() != null && guide.getCurrentStep().type == StepType.SUBROUTINE_LINK
            && guide.getConditionStatus() != null)
        {
            header.add(subheading(guide.getConditionStatus()));
        }
        if (routine.steps.isEmpty())
        {
            addButton(header, "Record first step", () -> plugin.recordInsertedStepsInPlayback(routine, 0));
            addButton(header, "Wait for", () -> addWaitAfter(routine, null));
            addTimerActionButton(header, routine, step -> plugin.insertStepAfter(routine, -1, step));
            addButton(header, "World hop", () -> addWorldHopAfter(routine, null));
            addButton(header, "Add condition / IF block", () ->
            {
                RoutineStep condition = new RoutineStep();
                condition.type = StepType.IF_CONDITION;
                selectedPlaybackIndex = 0;
                plugin.insertConditionalBlockAfter(routine, -1, condition,
                    () -> openConditionEditor(routine, condition, true));
            });
            addButton(header, "Insert subroutine", () ->
            {
                openSubroutinePicker(routine, null);
            });
        }
        if (pickerRoutine == routine && pickerAnchor == null && subroutinePicker != null)
        {
            header.add(subroutinePicker);
        }
        if (guide.getCurrentStep() != null && guide.getCurrentStep().type == StepType.LOAD_SETUP)
        {
            JLabel status = subheading("Withdraw required setup items");
            status.setToolTipText("Enable Inventory Setups and allow its bank filtering.");
            header.add(status);
        }
        else if (guide.isDynamicSlayerStep())
        {
            header.add(subheading(guide.getSlayerRemaining() > 0
                ? "Slayer task: " + guide.getSlayerRemaining() + " left" : "Waiting for task completion"));
        }
        add(header, BorderLayout.NORTH);
        plugin.getPerformanceDiagnostics().finish("Build playback header", startTime, 5);
        addStepList(routine, currentIndex, true);
        add(stepScroll, BorderLayout.CENTER);
    }

    private JPanel createSuggestionRuleControls(Routine routine)
    {
        JPanel section = createVerticalPanel();
        if (routine.isSubroutine || routine.steps == null || routine.steps.isEmpty())
        {
            section.setOpaque(false);
            return section;
        }

        SidebarCard card = new SidebarCard(new BorderLayout(), CARD_BACKGROUND, CARD_BORDER)
        {
            @Override
            public Dimension getMaximumSize()
            {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }
        };
        section.setOpaque(false);
        section.setBorder(BorderFactory.createEmptyBorder(2, 2, 2, 2));
        card.add(section, BorderLayout.CENTER);
        JLabel heading = new JLabel("Auto-trigger", new SidebarIcon(SidebarIcon.Symbol.BRANCH, GOLD), JLabel.LEFT);
        heading.setForeground(GOLD);
        heading.setFont(heading.getFont().deriveFont(java.awt.Font.BOLD, 18f));
        section.add(heading);
        section.add(Box.createVerticalStrut(8));

        Routine.SuggestionTrigger trigger = RoutineSuggestionMatches.suggestionTrigger(routine);
        boolean isEditingCondition = Objects.equals(suggestionEditorRoutineId, routine.id)
            && conditionEditingStep != null;
        if (routine.isSuggestionConditionSetupPending && !isEditingCondition)
        {
            SwingUtilities.invokeLater(() ->
            {
                if (routine.isSuggestionConditionSetupPending && suggestionEditorRoutineId == null)
                {
                    openSuggestionConditionEditor(routine);
                }
            });
        }
        javax.swing.JComboBox<Routine.SuggestionTrigger> triggerChoice =
            new javax.swing.JComboBox<>(Routine.SuggestionTrigger.values());
        triggerChoice.setSelectedItem(isEditingCondition ? Routine.SuggestionTrigger.CONDITION : trigger);
        triggerChoice.addActionListener(event ->
        {
            Routine.SuggestionTrigger selectedTrigger = (Routine.SuggestionTrigger) triggerChoice.getSelectedItem();
            if (isEditingCondition)
            {
                cancelConditionEditor(routine);
            }
            if (selectedTrigger == null || selectedTrigger == trigger)
            {
                if (!isEditingCondition)
                {
                    cancelSuggestionConditionEditor(routine);
                }
                return;
            }
            if (selectedTrigger == Routine.SuggestionTrigger.CONDITION)
            {
                openSuggestionConditionEditor(routine);
                return;
            }
            closeSuggestionEditor();
            routine.isSuggestionConditionSetupPending = false;
            routine.suggestionTrigger = selectedTrigger;
            routine.isSuggestionSilenced = selectedTrigger == Routine.SuggestionTrigger.NEVER;
            plugin.saveRoutineMetadata(routine);
        });
        section.add(triggerChoice);
        section.add(Box.createVerticalStrut(8));

        if (isEditingCondition && conditionEditingStep != null && routine.steps.get(0) == conditionEditingStep)
        {
            section.add(createInteractiveStepCard(routine, 0));
            return card;
        }

        int triggerIndex = displayedTriggerIndex(routine);
        if (triggerIndex >= 0)
        {
            section.add(createInteractiveStepCard(routine, triggerIndex));
        }
        else if (trigger == Routine.SuggestionTrigger.CONDITION)
        {
            RoutineStep draft = new RoutineStep();
            draft.type = StepType.IF_CONDITION;
            draft.condition = routine.suggestWhen;
            JPanel row = createStepCard(draft, 0, false);
            JPanel actions = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 4, 0));
            actions.setOpaque(false);
            addIconButton(actions, SidebarIcon.Symbol.EDIT, "Edit condition", TEXT,
                () -> openSuggestionConditionEditor(routine));
            row.add(actions, BorderLayout.SOUTH);
            section.add(row);
        }
        return card;
    }

    private int displayedTriggerIndex(Routine routine)
    {
        if (routine == recordingPreviewRoutine)
        {
            return -1;
        }
        if (Objects.equals(suggestionEditorRoutineId, routine.id) && conditionEditingStep != null
            && routine.steps != null && !routine.steps.isEmpty() && routine.steps.get(0) == conditionEditingStep)
        {
            return 0;
        }
        if (Objects.equals(suggestionEditorRoutineId, routine.id) || routine.isSubroutine
            || routine.steps == null || routine.steps.isEmpty())
        {
            return -1;
        }
        Routine.SuggestionTrigger trigger = RoutineSuggestionMatches.suggestionTrigger(routine);
        RoutineStep first = routine.steps.get(0);
        if (first == null)
        {
            return -1;
        }
        if (trigger == Routine.SuggestionTrigger.FIRST_ACTION
            && first == RoutineSuggestionMatches.firstRecordedAction(routine))
        {
            return 0;
        }
        if (trigger == Routine.SuggestionTrigger.CONDITION && routine.suggestWhen == null
            && first.type == StepType.IF_CONDITION)
        {
            return 0;
        }
        return -1;
    }

    private SidebarCard createInteractiveStepCard(Routine routine, int index)
    {
        RoutineStep step = routine.steps.get(index);
        boolean isCurrent = isEditingLeadingSuggestion(routine) ? index == 0
            : lastGuide != null && lastGuide.getCurrentStep() == step;
        boolean isInLoopRange = isInLoopRange(routine, index);
        SidebarCard row = (SidebarCard) createStepCard(step, index, isCurrent, isInLoopRange);
        addLoopStartIndicator(row, routine, index);
        row.setSelected(loopRangeRoutine != routine && selectedPlaybackIndex == index, isCurrent ? CURRENT_ACCENT : GOLD);
        visibleStepCards.put(index, row);
        if (isInLoopRange)
        {
            addLoopRangeBoundaries(row, index);
        }
        if (loopRangeRoutine == routine)
        {
            // The trigger card participates in range selection like the other step cards.
        }
        else if (isCurrent && step.requiresManualResolution)
        {
            row.add(createManualStepControls(routine, index, selectedPlaybackIndex == index), BorderLayout.SOUTH);
        }
        else if (selectedPlaybackIndex == index || conditionEditingStep == step)
        {
            row.add(createStepActions(routine, index, true, isCurrent), BorderLayout.SOUTH);
        }
        java.awt.event.MouseAdapter selection = new java.awt.event.MouseAdapter()
        {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent event)
            {
                if (loopRangeRoutine == routine)
                {
                    selectLoopRangeEnd(routine, index);
                    return;
                }
                handlePlaybackCardClick(routine, index, event);
            }
        };
        row.addMouseListener(selection);
        StepDragHandler drag = loopRangeRoutine == routine ? null : new StepDragHandler(plugin, routine, index, row,
            destination -> selectedPlaybackIndex = destination);
        if (drag != null)
        {
            drag.attach(row);
        }
        for (java.awt.Component child : row.getComponents())
        {
            if (!(child instanceof java.awt.Container) || child instanceof JLabel)
            {
                child.addMouseListener(selection);
            }
            if (drag != null && child instanceof javax.swing.JComponent)
            {
                drag.attach((javax.swing.JComponent) child);
            }
        }
        row.setToolTipText(loopRangeRoutine == routine ? "Select the last step to loop" : "Drag to reorder step");
        return row;
    }

    private boolean isEditingLeadingSuggestion(Routine routine)
    {
        return Objects.equals(suggestionEditorRoutineId, routine.id) && conditionEditingStep != null
            && routine.steps != null && !routine.steps.isEmpty() && routine.steps.get(0) == conditionEditingStep;
    }

    private void openSuggestionConditionEditor(Routine routine)
    {
        if (routine.steps == null || routine.steps.isEmpty() || suggestionEditorRoutineId != null)
        {
            return;
        }
        suggestionEditorRoutineId = routine.id;
        plugin.setConditionEditorOpen(true);
        if (routine.steps.get(0).type == StepType.IF_CONDITION)
        {
            showLeadingConditionEditor(routine);
            return;
        }
        plugin.stageLeadingSuggestionCondition(routine, () ->
        {
            isStagedSuggestionBlock = true;
            showLeadingConditionEditor(routine);
        });
    }

    private void showLeadingConditionEditor(Routine routine)
    {
        openConditionEditor(routine, routine.steps.get(0), false);
        refresh(false, lastGuide, lastRoutines);
    }

    private void cancelSuggestionConditionEditor(Routine routine)
    {
        closeSuggestionEditor();
        if (routine.isSuggestionConditionSetupPending)
        {
            routine.isSuggestionConditionSetupPending = false;
            plugin.saveRoutineMetadata(routine);
            return;
        }
        refresh(false, lastGuide, lastRoutines);
    }

    private JLabel suggestionHelp(String text)
    {
        JLabel label = new JLabel("<html><div style='width:180px'>" + text + "</div></html>");
        label.setForeground(TEXT);
        return label;
    }

    private void closeSuggestionEditor()
    {
        suggestionEditorRoutineId = null;
        isStagedSuggestionBlock = false;
    }

    private void addStepList(Routine routine, int currentIndex, boolean isPlayback)
    {
        long startTime = plugin.getPerformanceDiagnostics().start();
        try
        {
            buildStepList(routine, currentIndex, isPlayback);
        }
        finally
        {
            plugin.getPerformanceDiagnostics().finish("Build step list", startTime, 5);
        }
    }

    static void retainTriggerCard(java.util.Map<Integer, SidebarCard> cards, int triggerIndex)
    {
        SidebarCard triggerCard = cards.get(triggerIndex);
        cards.clear();
        if (triggerIndex >= 0 && triggerCard != null)
        {
            cards.put(triggerIndex, triggerCard);
        }
    }

    private void buildStepList(Routine routine, int currentIndex, boolean isPlayback)
    {
        Point previousPosition = stepScroll.getViewport().getViewPosition();
        boolean hasChangedRoutine = !Objects.equals(routine.id, displayedRoutineId);
        boolean shouldRevealCurrent = hasChangedRoutine || currentIndex != displayedStepIndex;
        boolean isEditingCondition = conditionEditingStep != null && routine.steps.contains(conditionEditingStep);
        if (conditionEditingStep != null && !isEditingCondition && isPlayback)
        {
            closeConditionEditor();
        }
        if (isPlayback && !isEditingCondition
            && (hasChangedRoutine || selectedPlaybackIndex == displayedStepIndex || selectedPlaybackIndex < 0))
        {
            selectedPlaybackIndex = currentIndex;
        }
        if (shouldPreserveScrollOnJump)
        {
            shouldRevealCurrent = false;
            shouldPreserveScrollOnJump = false;
        }
        boolean canReuseRows = isPlayback && canReusePlaybackRows && !isExtractingSubroutine
            && loopRangeRoutine == null && conditionEditingStep == null && waitEditor == null
            && subroutinePicker == null && inventorySetupPicker == null
            && routine == displayedPlaybackRoutine && Objects.equals(routine.id, displayedRoutineId)
            && currentIndex != displayedStepIndex
            && displayedPlaybackSteps.equals(routine.steps) && selectedPlaybackIndex == currentIndex;
        int previousCurrentIndex = displayedStepIndex;
        java.util.Map<Integer, java.awt.Component> previousRows = new java.util.HashMap<>(playbackRowComponents);
        java.util.Map<Integer, SidebarCard> previousPlaybackCards = new java.util.HashMap<>(visibleStepCards);
        if (isPlayback)
        {
            playbackRowComponents.clear();
            // The auto-trigger card lives in the header and remains interactive.
            retainTriggerCard(visibleStepCards, displayedTriggerIndex(routine));
        }
        LoopRangeColumn.LoopRange previewLoop = loopRangeRoutine == routine && loopRangeEnd >= loopRangeStart
            && loopRangeStart >= 0 ? new LoopRangeColumn.LoopRange(loopRangeStart, loopRangeEnd,
                (Integer) loopRangePasses.getValue()) : null;
        LoopRangeColumn rows = new LoopRangeColumn(routine.steps, previewLoop)
        {
            @Override
            public void doLayout()
            {
                long startTime = plugin.getPerformanceDiagnostics().start();
                try
                {
                    super.doLayout();
                }
                finally
                {
                    plugin.getPerformanceDiagnostics().finish("Layout step list", startTime, 5);
                }
            }
        };
        rows.setSelectedStart(isPlayback && !isExtractingSubroutine ? selectedPlaybackIndex : -1);
        JPanel currentRow = null;
        int blockDepth = 0;
        for (int index = 0; index < routine.steps.size(); index++)
        {
            RoutineStep step = routine.steps.get(index);
            if (isPlayback && !isExtractingSubroutine && loopRangeRoutine == null && step.type == StepType.LOOP)
            {
                // The outline represents this marker in the normal step list.
                continue;
            }
            if (!isExtractingSubroutine && index == displayedTriggerIndex(routine))
            {
                if (step.type == StepType.IF_CONDITION)
                {
                    blockDepth++;
                }
                continue;
            }
            if (step.type == StepType.END_IF)
            {
                blockDepth = Math.max(0, blockDepth - 1);
            }
            if (canReuseRows && index != previousCurrentIndex && index != currentIndex
                && previousRows.containsKey(index))
            {
                java.awt.Component previousRow = previousRows.get(index);
                rows.addRow(index, previousRow);
                playbackRowComponents.put(index, previousRow);
                SidebarCard previousCard = previousPlaybackCards.get(index);
                if (previousCard != null)
                {
                    visibleStepCards.put(index, previousCard);
                }
                rows.add(Box.createVerticalStrut(4));
                if (step.type == StepType.IF_CONDITION)
                {
                    blockDepth++;
                }
                continue;
            }
            boolean isCurrent = isPlayback && !plugin.isRecordingDraft(routine) && index == currentIndex;
            boolean isSelected = isPlayback && index == selectedPlaybackIndex;
            boolean isInLoopRange = isInLoopRange(routine, index);
            boolean isInExtractionRange = isExtractingSubroutine
                && extractionStartIndex >= 0 && index >= extractionStartIndex && index <= extractionEndIndex;
            SidebarCard row = (SidebarCard) createStepCard(routine.steps.get(index), index, isCurrent,
                isInExtractionRange || isInLoopRange);
            if (isPlayback && !isExtractingSubroutine)
            {
                addLoopStartIndicator(row, routine, index);
            }
            visibleStepCards.put(index, row);
            row.setSelected(!isExtractingSubroutine && loopRangeRoutine != routine && isSelected, isCurrent ? CURRENT_ACCENT : GOLD);
            if (isInLoopRange)
            {
                addLoopRangeBoundaries(row, index);
            }
            else if (isExtractingSubroutine && isInExtractionRange)
            {
                JPanel boundaries = new JPanel(new java.awt.GridLayout(0, 1, 0, 2));
                boundaries.setOpaque(false);
                if (index == extractionStartIndex)
                {
                    boundaries.add(createExtractionBadge("START"));
                }
                if (index == extractionEndIndex && (!isChoosingExtractionEnd || index == routine.steps.size() - 1))
                {
                    boundaries.add(createExtractionBadge("END"));
                }
                row.add(boundaries, BorderLayout.EAST);
            }
            if (isCurrent)
            {
                currentRow = row;
            }
            int stepIndex = index;
            java.awt.event.MouseAdapter selection = new java.awt.event.MouseAdapter()
            {
                @Override
                public void mouseClicked(java.awt.event.MouseEvent event)
                {
                    if (loopRangeRoutine == routine)
                    {
                        selectLoopRangeEnd(routine, stepIndex);
                        return;
                    }
                    if (isExtractingSubroutine)
                    {
                        selectExtractionStep(stepIndex);
                        return;
                    }
                    if (isPlayback)
                    {
                        handlePlaybackCardClick(routine, stepIndex, event);
                    }
                }
            };
            row.addMouseListener(selection);
            for (java.awt.Component child : row.getComponents())
            {
                child.addMouseListener(selection);
            }
            if (isPlayback && !isExtractingSubroutine && loopRangeRoutine != routine && step.type != StepType.END_IF)
            {
                StepDragHandler drag = new StepDragHandler(plugin, routine, index, row,
                    destination -> selectedPlaybackIndex = destination);
                drag.attach(row);
                for (java.awt.Component child : row.getComponents())
                {
                    if (child instanceof javax.swing.JComponent)
                    {
                        drag.attach((javax.swing.JComponent) child);
                    }
                }
                row.setToolTipText("Drag to reorder step");
            }
            if (loopRangeRoutine == routine)
            {
                // Range selection uses the step cards directly.
            }
            else if (isPlayback && isCurrent && step.requiresManualResolution)
            {
                row.add(createManualStepControls(routine, index, isSelected), BorderLayout.SOUTH);
            }
            else if ((isSelected || conditionEditingStep == step || (waitEditorRoutine == routine && waitEditorAnchor == step)
                || (pickerRoutine == routine && pickerAnchor == step)
                || (setupPickerRoutine == routine && setupPickerAnchor == step)) && !isExtractingSubroutine)
            {
                row.add(createStepActions(routine, index, isPlayback, isCurrent), BorderLayout.SOUTH);
            }
            else if (isPlayback && !isExtractingSubroutine && step.type == StepType.IF_CONDITION
                && canRecordFirstStepInsideIf(routine, index))
            {
                JPanel controls = createVerticalPanel();
                controls.setOpaque(false);
                controls.setBorder(BorderFactory.createEmptyBorder(5, 0, 0, 0));
                int insertionIndex = index + 1;
                addIconButton(controls, SidebarIcon.Symbol.RECORD, "Record steps inside IF", DANGER, () ->
                    plugin.recordInsertedStepsInPlayback(routine, insertionIndex));
                row.add(controls, BorderLayout.SOUTH);
            }
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
            if (blockDepth > 0)
            {
                JPanel indented = new JPanel(new BorderLayout())
                {
                    @Override
                    public Dimension getMaximumSize()
                    {
                        return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
                    }
                };
                indented.setOpaque(false);
                indented.setBorder(BorderFactory.createEmptyBorder(0, Math.min(4, blockDepth) * 12, 0, 0));
                indented.add(row, BorderLayout.CENTER);
                indented.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
                rows.addRow(index, indented);
                if (isPlayback)
                {
                    playbackRowComponents.put(index, indented);
                }
            }
            else
            {
                rows.addRow(index, row);
                if (isPlayback)
                {
                    playbackRowComponents.put(index, row);
                }
            }
            rows.add(Box.createVerticalStrut(4));
            if (step.type == StepType.IF_CONDITION)
            {
                blockDepth++;
            }
        }
        stepScroll.setViewportView(rows);
        JPanel rowToShow = shouldRevealCurrent ? currentRow : null;
        Point position = hasChangedRoutine ? new Point() : previousPosition;
        int currentRefresh = refreshVersion;
        SwingUtilities.invokeLater(() ->
        {
            if (currentRefresh != refreshVersion)
            {
                return;
            }
            stepScroll.getViewport().setViewPosition(position);
            if (rowToShow != null)
            {
                rowToShow.scrollRectToVisible(new java.awt.Rectangle(0, 0,
                    rowToShow.getWidth(), rowToShow.getHeight()));
            }
        });
        displayedRoutineId = routine.id;
        displayedStepIndex = currentIndex;
        if (isPlayback)
        {
            displayedPlaybackRoutine = routine;
            displayedPlaybackSteps = new java.util.ArrayList<>(routine.steps);
            canReusePlaybackRows = !isExtractingSubroutine && loopRangeRoutine == null
                && conditionEditingStep == null && waitEditor == null && subroutinePicker == null
                && inventorySetupPicker == null && !plugin.isRecordingDraft(routine)
                && !isEditingLeadingSuggestion(routine);
        }
    }

    private JPanel createManualStepControls(Routine routine, int index, boolean isSelected)
    {
        JPanel controls = createVerticalPanel();
        controls.setOpaque(false);
        controls.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));
        SidebarButton confirm = styledButton("Confirm manually", SidebarIcon.Symbol.CHECK,
            BUTTON_BACKGROUND, GOLD, () -> plugin.changeStep(true));
        confirm.setFont(confirm.getFont().deriveFont(java.awt.Font.BOLD, 15f));
        confirm.setToolTipText("Confirm this step and continue");
        addSectionButton(controls, confirm);
        if (isSelected)
        {
            controls.add(createStepActions(routine, index, true, true));
        }
        return controls;
    }

    private void handlePlaybackCardClick(Routine routine, int index, java.awt.event.MouseEvent event)
    {
        if (!javax.swing.SwingUtilities.isLeftMouseButton(event))
        {
            return;
        }
        selectPlaybackCard(routine, index);
        if (event.getClickCount() != 2 || selectedPlaybackIndex != index || conditionEditingStep != null
            || plugin.isRecordingDraft(routine) || lastGuide.getRoutine() != routine)
        {
            return;
        }
        if (waitEditor != null && !waitEditor.finishConditionIfValid())
        {
            return;
        }
        shouldPreserveScrollOnJump = true;
        plugin.jumpToStep(routine, index);
    }

    private void selectPlaybackCard(Routine routine, int index)
    {
        if (conditionEditingStep != null)
        {
            return;
        }
        if (selectedPlaybackIndex == index)
        {
            return;
        }
        if (waitEditor != null && !waitEditor.finishConditionIfValid())
        {
            return;
        }
        SidebarCard next = visibleStepCards.get(index);
        if (next == null)
        {
            return;
        }
        int previousIndex = selectedPlaybackIndex;
        canReusePlaybackRows = false;
        selectedPlaybackIndex = index;
        java.awt.Container loopColumn = SwingUtilities.getAncestorOfClass(LoopRangeColumn.class, next);
        if (loopColumn instanceof LoopRangeColumn)
        {
            ((LoopRangeColumn) loopColumn).setSelectedStart(index);
        }
        SidebarCard previous = visibleStepCards.get(previousIndex);
        if (previous != null && previousIndex >= 0 && previousIndex < routine.steps.size())
        {
            RoutineStep previousStep = routine.steps.get(previousIndex);
            previous.setSelected(false, GOLD);
            if (waitEditorRoutine == routine && waitEditorAnchor == previousStep)
            {
                closeWaitEditor();
            }
            if (setupPickerRoutine == routine && setupPickerAnchor == previousStep)
            {
                closeInventorySetupPicker();
            }
            if (lastGuide.getCurrentStep() == previousStep && previousStep.requiresManualResolution)
            {
                java.awt.Component controls = ((BorderLayout) previous.getLayout()).getLayoutComponent(BorderLayout.SOUTH);
                if (controls != null)
                {
                    previous.remove(controls);
                }
                previous.add(createManualStepControls(routine, previousIndex, false), BorderLayout.SOUTH);
            }
            else if (conditionEditingStep != previousStep && pickerAnchor != previousStep)
            {
                BorderLayout layout = (BorderLayout) previous.getLayout();
                java.awt.Component actions = layout.getLayoutComponent(BorderLayout.SOUTH);
                if (actions != null)
                {
                    previous.remove(actions);
                }
            }
            previous.revalidate();
            previous.repaint();
        }
        RoutineStep step = routine.steps.get(index);
        boolean isCurrent = lastGuide.getCurrentStep() == step;
        next.setSelected(true, isCurrent ? CURRENT_ACCENT : GOLD);
        java.awt.Component oldActions = ((BorderLayout) next.getLayout()).getLayoutComponent(BorderLayout.SOUTH);
        if (oldActions != null)
        {
            next.remove(oldActions);
        }
        next.add(isCurrent && step.requiresManualResolution
            ? createManualStepControls(routine, index, true)
            : createStepActions(routine, index, true, isCurrent), BorderLayout.SOUTH);
        next.revalidate();
        next.repaint();
    }

    private void changePlaybackStep(boolean isForward)
    {
        if (waitEditor != null)
        {
            if (!waitEditor.finishConditionIfValid())
            {
                return;
            }
            if (waitEditor != null)
            {
                closeWaitEditor();
            }
        }
        plugin.changeStep(isForward);
    }

    private void showLoopMenu(SidebarButton button, Routine routine, List<Integer> markerIndices)
    {
        javax.swing.JPopupMenu menu = new javax.swing.JPopupMenu();
        for (int markerIndex : markerIndices)
        {
            RoutineStep marker = routine.steps.get(markerIndex);
            String count = marker.loopIterations == 0 ? "∞" : "x" + marker.loopIterations;
            javax.swing.JMenu loop = new javax.swing.JMenu(count + " · ends at step " + markerIndex);
            javax.swing.JMenuItem edit = new javax.swing.JMenuItem("Edit loop times");
            edit.addActionListener(event ->
            {
                javax.swing.JSpinner times = new javax.swing.JSpinner(
                    new javax.swing.SpinnerNumberModel(Math.max(0, marker.loopIterations), 0, 9999, 1));
                int result = JOptionPane.showConfirmDialog(this, times, "Loop times (0 = infinite)",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
                if (result == JOptionPane.OK_OPTION)
                {
                    marker.loopIterations = (Integer) times.getValue();
                    plugin.saveEditedRoutine(routine);
                }
            });
            javax.swing.JMenuItem remove = new javax.swing.JMenuItem("Remove loop");
            remove.addActionListener(event -> plugin.deleteRoutineStep(routine, markerIndex));
            loop.add(edit);
            loop.add(remove);
            menu.add(loop);
        }
        menu.show(button, 0, button.getHeight());
    }

    private void beginLoopRangeSelection(Routine routine, int startIndex)
    {
        if (startIndex < 0 || startIndex >= routine.steps.size() - 1
            || routine.steps.get(startIndex).type == StepType.END_IF
            || LoopRangeColumn.hasLoopStartingAt(routine.steps, startIndex))
        {
            return;
        }
        loopRangeRoutine = routine;
        loopRangeStart = startIndex;
        loopRangeEnd = -1;
        loopRangePasses = new javax.swing.JSpinner(new javax.swing.SpinnerNumberModel(0, 0, 9999, 1));
        loopRangePasses.addChangeListener(event ->
        {
            if (stepScroll.getViewport().getView() instanceof LoopRangeColumn)
            {
                ((LoopRangeColumn) stepScroll.getViewport().getView()).updatePreviewIterations((Integer) loopRangePasses.getValue());
            }
        });
        shouldPreserveScrollOnJump = true;
        refresh(false, lastGuide, lastRoutines);
    }

    private boolean isInLoopRange(Routine routine, int index)
    {
        return loopRangeRoutine == routine && index >= loopRangeStart
            && index <= (loopRangeEnd < 0 ? loopRangeStart : loopRangeEnd);
    }

    private void addLoopStartIndicator(SidebarCard row, Routine routine, int index)
    {
        if (!LoopRangeColumn.hasLoopStartingAt(routine.steps, index))
        {
            return;
        }
        java.awt.Component existing = ((BorderLayout) row.getLayout()).getLayoutComponent(BorderLayout.EAST);
        JLabel indicator = existing instanceof JLabel ? (JLabel) existing : new JLabel();
        indicator.setIcon(new SidebarIcon(SidebarIcon.Symbol.LOOP, GOLD));
        indicator.setToolTipText("Select step to see loop steps");
        indicator.getAccessibleContext().setAccessibleName("Loop starts here");
        if (existing == null)
        {
            row.add(indicator, BorderLayout.EAST);
        }
    }

    private void addLoopRangeBoundaries(SidebarCard row, int index)
    {
        JPanel boundaries = new JPanel(new java.awt.GridLayout(0, 1, 0, 2));
        boundaries.setOpaque(false);
        if (index == loopRangeStart)
        {
            boundaries.add(createExtractionBadge("START"));
        }
        if (index == loopRangeEnd)
        {
            boundaries.add(createExtractionBadge("END"));
        }
        if (boundaries.getComponentCount() > 0)
        {
            row.add(boundaries, BorderLayout.EAST);
        }
    }

    private void selectLoopRangeEnd(Routine routine, int endIndex)
    {
        if (endIndex < loopRangeStart)
        {
            return;
        }
        loopRangeEnd = endIndex;
        shouldPreserveScrollOnJump = true;
        refresh(false, lastGuide, lastRoutines);
    }

    private JPanel createLoopRangeControls(Routine routine)
    {
        JPanel controls = createVerticalPanel();
        controls.setBorder(BorderFactory.createEmptyBorder(6, 0, 4, 0));
        JLabel instruction = new JLabel(loopRangeEnd < 0 ? "Select the last step to loop"
            : "Start: " + (loopRangeStart + 1) + "   End: " + (loopRangeEnd + 1));
        instruction.setForeground(CURRENT_ACCENT);
        instruction.setFont(instruction.getFont().deriveFont(java.awt.Font.BOLD, 15f));
        controls.add(instruction);
        boolean isBalanced = loopRangeEnd >= loopRangeStart && ConditionalBlocks.isBalanced(
            routine.steps.subList(loopRangeStart, loopRangeEnd + 1));
        if (loopRangeEnd >= 0)
        {
            JPanel passes = new JPanel(new BorderLayout(5, 0));
            passes.setOpaque(false);
            JLabel label = new JLabel("Loop times (0 = infinite)");
            label.setForeground(TEXT);
            passes.add(label, BorderLayout.CENTER);
            loopRangePasses.setPreferredSize(new Dimension(65, loopRangePasses.getPreferredSize().height));
            loopRangePasses.setToolTipText("Total times to run the selected steps. Zero repeats forever.");
            passes.add(loopRangePasses, BorderLayout.EAST);
            controls.add(passes);
            if (!isBalanced)
            {
                controls.add(suggestionHelp("Include both IF and End IF in the range."));
            }
        }
        JPanel actions = new JPanel(new GridLayout(1, 2, 3, 0));
        actions.setOpaque(false);
        SidebarButton save = styledButton("Add loop", SidebarIcon.Symbol.LOOP,
            BUTTON_BACKGROUND, GOLD, () -> saveLoopRange(routine));
        save.setEnabled(isBalanced);
        actions.add(save);
        actions.add(styledButton("Cancel", SidebarIcon.Symbol.DELETE, BUTTON_BACKGROUND, TEXT, () ->
        {
            closeLoopRangeSelection();
            shouldPreserveScrollOnJump = true;
            refresh(false, lastGuide, lastRoutines);
        }));
        controls.add(actions);
        return controls;
    }

    private boolean saveLoopRange(Routine routine)
    {
        if (loopRangeRoutine != routine || loopRangeEnd < loopRangeStart
            || LoopRangeColumn.hasLoopStartingAt(routine.steps, loopRangeStart))
        {
            return false;
        }
        if (!LoopRangeEdits.canAddLoop(routine.steps, loopRangeStart, loopRangeEnd))
        {
            JOptionPane.showMessageDialog(this, "Loop ranges can be nested but cannot cross.");
            return false;
        }
        try
        {
            loopRangePasses.commitEdit();
        }
        catch (java.text.ParseException exception)
        {
            return false;
        }
        int endIndex = loopRangeEnd;
        if (!ConditionalBlocks.isBalanced(routine.steps.subList(loopRangeStart, endIndex + 1)))
        {
            return false;
        }
        RoutineStep step = new RoutineStep();
        step.type = StepType.LOOP;
        step.loopBackSteps = endIndex - loopRangeStart + 1;
        step.loopIterations = (Integer) loopRangePasses.getValue();
        closeLoopRangeSelection();
        plugin.insertStepAfter(routine, endIndex, step);
        return true;
    }

    private void closeLoopRangeSelection()
    {
        loopRangeRoutine = null;
        loopRangeStart = -1;
        loopRangeEnd = -1;
        loopRangePasses = null;
    }

    private JPanel createVerticalPanel()
    {
        return new SidebarColumn();
    }

    private JPanel createStepActions(Routine routine, int index, boolean isPlayback, boolean isCurrent)
    {
        if (waitEditorRoutine == routine && waitEditorAnchor == routine.steps.get(index)
            && waitEditor != null && waitEditor.isWaitingForCondition())
        {
            return waitEditor;
        }
        JPanel actions = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 4, 0));
        actions.setOpaque(false);
        actions.setBorder(BorderFactory.createEmptyBorder(5, 0, 0, 0));
        RoutineStep selectedStep = routine.steps.get(index);
        boolean isConditionStep = selectedStep.type == StepType.IF_CONDITION || selectedStep.type == StepType.BRANCH_CONDITION;
        if (isPlayback && !plugin.isRecordingDraft(routine) && (!isCurrent || selectedStep.type == StepType.END_IF))
        {
            addIconButton(actions, SidebarIcon.Symbol.JUMP, isConditionStep ? "Jump to condition" : "Jump to step", GOLD, () ->
            {
                shouldPreserveScrollOnJump = true;
                selectedPlaybackIndex = index;
                plugin.jumpToStep(routine, index);
            });
        }
        if (selectedStep.type == StepType.END_IF)
        {
            return actions;
        }
        String editTooltip = isConditionStep ? "Edit condition" : "Edit step";
        addIconButton(actions, SidebarIcon.Symbol.EDIT, editTooltip, TEXT, () ->
        {
            if (selectedStep.type == StepType.LOAD_SETUP)
            {
                openInventorySetupPicker(routine, selectedStep, true);
                return;
            }
            if (selectedStep.type == StepType.TIMER_ACTION)
            {
                showTimerActionPicker(actions, routine, updated ->
                {
                    selectedStep.timerId = updated.timerId;
                    selectedStep.timerName = updated.timerName;
                    selectedStep.timerAction = updated.timerAction;
                    plugin.saveEditedRoutine(routine);
                });
                return;
            }
            if (selectedStep.type == StepType.WAIT_SECONDS || selectedStep.type == StepType.WAIT_CONDITION)
            {
                openWaitEditor(routine, selectedStep);
                return;
            }
            if (selectedStep.type == StepType.KILL_NPCS)
            {
                KillStepEditor.open(this, plugin, selectedStep,
                    step -> plugin.saveKillStep(routine, selectedStep, step));
                return;
            }
            if (selectedStep.type == StepType.IF_CONDITION
                || selectedStep.type == StepType.BRANCH_CONDITION)
            {
                openConditionEditor(routine, selectedStep, false);
                refresh(false, lastGuide, lastRoutines);
                return;
            }
            RoutineEditor.editStep(routine.steps.get(index), () -> plugin.saveEditedRoutine(routine));
        });
        if (KillTargetMatcher.isAttackStep(selectedStep))
        {
            addIconButton(actions, SidebarIcon.Symbol.SWORD, "Convert attack to kill step", GOLD, () ->
                KillStepEditor.open(this, plugin, selectedStep,
                    step -> plugin.saveKillStep(routine, selectedStep, step)));
        }
        boolean isWaitStep = selectedStep.type == StepType.WAIT_SECONDS || selectedStep.type == StepType.WAIT_CONDITION;
        if (!isConditionStep && selectedStep.type != StepType.END_IF && !isWaitStep)
        {
            if (selectedStep.condition != null)
            {
                addIconButton(actions, SidebarIcon.Symbol.BRANCH, "Edit condition", GOLD, () ->
                {
                    if (conditionEditingStep == selectedStep)
                    {
                        return;
                    }
                    openConditionEditor(routine, selectedStep, false);
                    refresh(false, lastGuide, lastRoutines);
                });
            }
            else
            {
                addIconButton(actions, SidebarIcon.Symbol.BRANCH, "Add condition after", Color.WHITE, () ->
                {
                    RoutineStep condition = new RoutineStep();
                    condition.type = StepType.IF_CONDITION;
                    selectedPlaybackIndex = index + 1;
                    shouldPreserveScrollOnJump = true;
                    plugin.insertConditionalBlockAfter(routine, index, condition,
                        () -> openConditionEditor(routine, condition, true));
                });
            }
        }
        SidebarButton add = styledButton("", SidebarIcon.Symbol.ADD, BUTTON_BACKGROUND, GOLD, () -> {});
        add.setToolTipText("Add step(s) after");
        add.getAccessibleContext().setAccessibleName("Add step(s) after");
        add.setBorder(BorderFactory.createEmptyBorder(3, 4, 3, 4));
        add.addActionListener(event ->
        {
            javax.swing.JPopupMenu menu = new javax.swing.JPopupMenu();
            javax.swing.JMenuItem record = new javax.swing.JMenuItem("Record steps", new SidebarIcon(SidebarIcon.Symbol.RECORD, GOLD));
            record.addActionListener(action ->
            {
                plugin.recordAfterStep(routine, index);
            });
            javax.swing.JMenuItem kill = new javax.swing.JMenuItem("Kill NPCs", new SidebarIcon(SidebarIcon.Symbol.NPC, GOLD));
            kill.addActionListener(action -> KillStepEditor.open(this, plugin, null,
                step -> plugin.insertStepAfter(routine, index, step)));
            menu.add(record);
            menu.add(kill);
            javax.swing.JMenuItem setup = new javax.swing.JMenuItem("Load inventory setup",
                new SidebarIcon(SidebarIcon.Symbol.INVENTORY, GOLD));
            setup.addActionListener(action ->
            {
                openInventorySetupPicker(routine, selectedStep, false);
            });
            menu.add(setup);
            javax.swing.JMenuItem wait = new javax.swing.JMenuItem("Wait for", new SidebarIcon(SidebarIcon.Symbol.CLOCK, GOLD));
            wait.addActionListener(action -> addWaitAfter(routine, selectedStep));
            javax.swing.JMenuItem subroutine = new javax.swing.JMenuItem("Insert subroutine", new SidebarIcon(SidebarIcon.Symbol.SUBROUTINE, GOLD));
            subroutine.setToolTipText("Copy saved subroutine steps into this routine");
            subroutine.addActionListener(action ->
            {
                openSubroutinePicker(routine, selectedStep);
            });
            menu.add(wait);
            menu.add(RoutineTimerMenu.actionMenu(routine, step -> plugin.insertStepAfter(routine, index, step)));
            javax.swing.JMenuItem worldHop = new javax.swing.JMenuItem("World hop",
                new SidebarIcon(SidebarIcon.Symbol.TELEPORT, GOLD));
            worldHop.addActionListener(action -> addWorldHopAfter(routine, selectedStep));
            menu.add(worldHop);
            menu.add(subroutine);
            menu.show(add, 0, add.getHeight());
        });
        actions.add(add);
        List<Integer> loopMarkers = new java.util.ArrayList<>();
        for (int markerIndex = index + 1; markerIndex < routine.steps.size(); markerIndex++)
        {
            RoutineStep marker = routine.steps.get(markerIndex);
            if (marker.type == StepType.LOOP && markerIndex - marker.loopBackSteps == index)
            {
                loopMarkers.add(markerIndex);
            }
        }
        if (!loopMarkers.isEmpty())
        {
            SidebarButton manageLoop = styledButton("", SidebarIcon.Symbol.LOOP, BUTTON_BACKGROUND, GOLD, () -> {});
            manageLoop.setToolTipText("Manage loop");
            manageLoop.getAccessibleContext().setAccessibleName("Manage loop");
            manageLoop.addActionListener(event -> showLoopMenu(manageLoop, routine, loopMarkers));
            actions.add(manageLoop);
        }
        if (index < routine.steps.size() - 1 && loopMarkers.isEmpty())
        {
            addIconButton(actions, SidebarIcon.Symbol.LOOP, "Loop from this step", GOLD,
                () -> beginLoopRangeSelection(routine, index));
        }
        addIconButton(actions, SidebarIcon.Symbol.DELETE, isConditionStep ? "Delete condition" : "Delete step", DANGER, () ->
        {
            if (Objects.equals(suggestionEditorRoutineId, routine.id) && conditionEditingStep == selectedStep)
            {
                cancelConditionEditor(routine);
                return;
            }
            if (conditionEditingStep == selectedStep)
            {
                closeConditionEditor();
            }
            selectedPlaybackIndex = Math.max(0, index - 1);
            plugin.deleteRoutineStep(routine, index);
        });
        if (setupPickerRoutine == routine && setupPickerAnchor == selectedStep && inventorySetupPicker != null)
        {
            JPanel details = createVerticalPanel();
            details.setOpaque(false);
            details.add(actions);
            details.add(inventorySetupPicker);
            return details;
        }
        if (pickerRoutine == routine && pickerAnchor == selectedStep && subroutinePicker != null)
        {
            JPanel details = createVerticalPanel();
            details.setOpaque(false);
            details.add(actions);
            details.add(subroutinePicker);
            return details;
        }
        if (waitEditorRoutine == routine && waitEditorAnchor == selectedStep && waitEditor != null)
        {
            JPanel details = createVerticalPanel();
            details.setOpaque(false);
            details.add(actions);
            details.add(waitEditor);
            return details;
        }
        if (canRecordFirstStepInsideIf(routine, index))
        {
            addIconButton(actions, SidebarIcon.Symbol.RECORD, "Record steps inside IF", DANGER, () ->
                plugin.recordInsertedStepsInPlayback(routine, index + 1));
        }
        if (conditionEditingStep != routine.steps.get(index) || conditionEditor == null)
        {
            return actions;
        }
        JPanel details = createVerticalPanel();
        details.setOpaque(false);
        details.add(actions);
        details.add(conditionEditor);
        return details;
    }

    private boolean canRecordFirstStepInsideIf(Routine routine, int index)
    {
        RoutineStep step = routine.steps.get(index);
        return step.type == StepType.IF_CONDITION && step.condition != null && step.condition.isValid(0)
            && conditionEditingStep != step && index + 1 < routine.steps.size()
            && routine.steps.get(index + 1).type == StepType.END_IF;
    }

    private void openInventorySetupPicker(Routine routine, RoutineStep anchor, boolean isEditing)
    {
        setupPickerRoutine = routine;
        setupPickerAnchor = anchor;
        selectedPlaybackIndex = routine.steps.indexOf(anchor);
        inventorySetupPicker = new InventorySetupPicker(plugin.getInventorySetupNames(),
            plugin.getInventorySetupCategories(), isEditing ? anchor.inventorySetupName : null, name ->
        {
            closeInventorySetupPicker();
            if (isEditing)
            {
                anchor.inventorySetupName = name;
                plugin.saveEditedRoutine(routine);
                return;
            }
            int index = routine.steps.indexOf(anchor);
            if (index < 0)
            {
                refresh(false, lastGuide, lastRoutines);
                return;
            }
            RoutineStep step = new RoutineStep();
            step.type = StepType.LOAD_SETUP;
            step.inventorySetupName = name;
            plugin.insertStepAfter(routine, index, step);
        }, () ->
        {
            closeInventorySetupPicker();
            refresh(false, lastGuide, lastRoutines);
        });
        shouldPreserveScrollOnJump = true;
        refresh(false, lastGuide, lastRoutines);
    }

    private void closeInventorySetupPicker()
    {
        setupPickerRoutine = null;
        setupPickerAnchor = null;
        inventorySetupPicker = null;
    }

    private void openSubroutinePicker(Routine routine, RoutineStep anchor)
    {
        pickerRoutine = routine;
        pickerAnchor = anchor;
        selectedPlaybackIndex = anchor == null ? 0 : routine.steps.indexOf(anchor);
        subroutinePicker = new SubroutinePicker(plugin, routine, (source, isLinked) ->
        {
            int insertionIndex = anchor == null ? 0 : routine.steps.indexOf(anchor) + 1;
            closeSubroutinePicker();
            if (anchor != null && insertionIndex == 0)
            {
                refresh(false, lastGuide, lastRoutines);
                return;
            }
            plugin.insertSubroutineAfter(routine, insertionIndex, source, isLinked);
        }, () ->
        {
            closeSubroutinePicker();
            refresh(false, lastGuide, lastRoutines);
        });
        shouldPreserveScrollOnJump = true;
        refresh(false, lastGuide, lastRoutines);
    }

    private void closeSubroutinePicker()
    {
        pickerRoutine = null;
        pickerAnchor = null;
        subroutinePicker = null;
    }

    private void addWorldHopAfter(Routine routine, RoutineStep anchor)
    {
        int index = anchor == null ? -1 : routine.steps.indexOf(anchor);
        if (anchor != null && index < 0)
        {
            return;
        }
        RoutineStep hop = new RoutineStep();
        hop.type = StepType.WORLD_HOP;
        selectedPlaybackIndex = index + 1;
        shouldPreserveScrollOnJump = true;
        plugin.insertStepAfter(routine, index, hop);
    }

    private void addTimerMenuButton(JPanel panel, Routine routine)
    {
        SidebarButton button = new SidebarButton("Timers", SidebarIcon.Symbol.CLOCK, BUTTON_BACKGROUND, TEXT);
        button.setAlignmentX(LEFT_ALIGNMENT);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, button.getPreferredSize().height));
        RoutineGuide guide = plugin.getGuide();
        RoutineTimerMenu.install(button, routine, guide != null && guide.getRoutine() == routine ? guide.getTimers() : null,
            () -> plugin.saveEditedRoutine(routine));
        panel.add(button);
    }

    private void addTimerActionButton(JPanel panel, Routine routine, java.util.function.Consumer<RoutineStep> onSelect)
    {
        SidebarButton button = new SidebarButton("Timer action", SidebarIcon.Symbol.CLOCK, BUTTON_BACKGROUND, TEXT);
        button.setAlignmentX(LEFT_ALIGNMENT);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, button.getPreferredSize().height));
        button.addActionListener(event -> showTimerActionPicker(button, routine, onSelect));
        panel.add(button);
    }

    private void showTimerActionPicker(java.awt.Component anchor, Routine routine,
        java.util.function.Consumer<RoutineStep> onSelect)
    {
        javax.swing.JPopupMenu menu = new javax.swing.JPopupMenu();
        menu.add(RoutineTimerMenu.actionMenu(routine, onSelect));
        menu.show(anchor, 0, anchor.getHeight());
    }

    private void addWaitAfter(Routine routine, RoutineStep anchor)
    {
        int index = anchor == null ? -1 : routine.steps.indexOf(anchor);
        if (anchor != null && index < 0)
        {
            return;
        }
        RoutineStep wait = new RoutineStep();
        wait.type = StepType.WAIT_SECONDS;
        wait.waitSeconds = 5;
        selectedPlaybackIndex = index + 1;
        shouldPreserveScrollOnJump = true;
        plugin.insertStepAfter(routine, index, wait, () -> openWaitEditor(routine, wait));
    }

    private void openWaitEditor(Routine routine, RoutineStep step)
    {
        waitEditorRoutine = routine;
        waitEditorAnchor = step;
        selectedPlaybackIndex = routine.steps.indexOf(step);
        waitEditor = new WaitStepEditor(plugin, routine, step, updated ->
        {
            step.type = updated.type;
            step.waitSeconds = updated.waitSeconds;
            step.condition = updated.condition;
            if (updated.type == StepType.WAIT_CONDITION)
            {
                closeWaitEditor();
            }
            plugin.saveEditedRoutine(routine);
        }, () ->
        {
            closeWaitEditor();
            refresh(false, lastGuide, lastRoutines);
        }, () ->
        {
            plugin.setConditionEditorOpen(waitEditor != null && waitEditor.isWaitingForCondition());
            shouldPreserveScrollOnJump = true;
            refresh(false, lastGuide, lastRoutines);
        });
        plugin.setConditionEditorOpen(waitEditor.isWaitingForCondition());
        shouldPreserveScrollOnJump = true;
        refresh(false, lastGuide, lastRoutines);
    }

    private void closeWaitEditor()
    {
        plugin.setConditionEditorOpen(false);
        waitEditor = null;
        waitEditorRoutine = null;
        waitEditorAnchor = null;
    }

    private void openConditionEditor(Routine routine, RoutineStep step, boolean isNew)
    {
        plugin.setConditionEditorOpen(true);
        conditionEditingStep = step;
        isNewConditionStep = isNew;
        boolean canClear = step.type != StepType.IF_CONDITION && step.type != StepType.BRANCH_CONDITION
            && step.type != StepType.WAIT_CONDITION;
        Routine timerContext = Objects.equals(suggestionEditorRoutineId, routine.id) ? null : routine;
        conditionEditor = new InlineConditionEditor(plugin, timerContext, step.condition, condition ->
        {
            if (Objects.equals(suggestionEditorRoutineId, routine.id) && routine.steps.get(0) == step)
            {
                closeConditionEditor();
                closeSuggestionEditor();
                plugin.saveLeadingSuggestionCondition(routine, condition);
                return;
            }
            step.condition = condition;
            closeConditionEditor();
            plugin.saveEditedRoutine(routine);
        }, () -> cancelConditionEditor(routine), canClear ? () ->
        {
            step.condition = null;
            closeConditionEditor();
            plugin.saveEditedRoutine(routine);
        } : null);
    }

    private void cancelConditionEditor(Routine routine)
    {
        if (Objects.equals(suggestionEditorRoutineId, routine.id))
        {
            closeConditionEditor();
            boolean shouldDiscardBlock = isStagedSuggestionBlock;
            closeSuggestionEditor();
            if (shouldDiscardBlock)
            {
                plugin.discardLeadingSuggestionBlock(routine);
            }
            cancelSuggestionConditionEditor(routine);
            return;
        }
        RoutineStep step = conditionEditingStep;
        boolean shouldRemoveStep = isNewConditionStep;
        closeConditionEditor();
        if (shouldRemoveStep && step != null)
        {
            int index = routine.steps.indexOf(step);
            if (index >= 0)
            {
                selectedPlaybackIndex = Math.max(0, index - 1);
                plugin.deleteRoutineStep(routine, index);
                return;
            }
        }
        refresh(false, lastGuide, lastRoutines);
    }

    private void closeConditionEditor()
    {
        plugin.setConditionEditorOpen(false);
        conditionEditingStep = null;
        conditionEditor = null;
        isNewConditionStep = false;
    }

    private JPanel createStepCard(RoutineStep step, int index, boolean isSelected)
    {
        return createStepCard(step, index, isSelected, false);
    }

    private JPanel createStepCard(RoutineStep step, int index, boolean isSelected, boolean isInExtractionRange)
    {
        boolean isHighlighted = isSelected || isInExtractionRange;
        JPanel row = new SidebarCard(new BorderLayout(4, 0), isHighlighted ? CURRENT_BACKGROUND : CARD_BACKGROUND,
            isHighlighted ? CURRENT_ACCENT : CARD_BORDER)
        {
            @Override
            public Dimension getMaximumSize()
            {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }
        };
        String description = step.type == StepType.IF_CONDITION ? "IF" : step.describe();
        if (waitEditorAnchor == step && waitEditor != null && waitEditor.isWaitingForCondition())
        {
            description = "Wait for condition";
        }
        String conditionText = step.type == StepType.IF_CONDITION && step.condition != null
            ? "<br>" + escape(step.condition.toString()) : "";
        JLabel label = new JLabel("<html><div style='width:140px'>" + (index + 1) + ". "
            + escape(description) + conditionText + "</div></html>");
        label.setFont(label.getFont().deriveFont(16f));
        label.setForeground(TEXT);
        row.add(plugin.getStepIcons().createLabel(step, isHighlighted ? CURRENT_ACCENT : GOLD), BorderLayout.WEST);
        row.add(label, BorderLayout.CENTER);
        if (isSelected)
        {
            JLabel current = new JLabel("Current");
            current.setForeground(CURRENT_ACCENT);
            current.setFont(current.getFont().deriveFont(java.awt.Font.BOLD, 12f));
            row.add(current, BorderLayout.EAST);
        }
        String tooltip = createStepTooltip(step);
        row.setToolTipText(tooltip);
        for (java.awt.Component component : row.getComponents())
        {
            if (component instanceof javax.swing.JComponent)
            {
                ((javax.swing.JComponent) component).setToolTipText(tooltip);
            }
        }
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
        return row;
    }

    private String createStepTooltip(RoutineStep step)
    {
        String description = step.type == StepType.IF_CONDITION ? "IF" : step.describe();
        StringBuilder tooltip = new StringBuilder("<html>").append(escape(description));
        if (step.condition != null)
        {
            tooltip.append("<br>").append(describeConditionTree(step.condition, 0));
        }
        else if (step.type == StepType.IF_CONDITION || step.type == StepType.WAIT_CONDITION)
        {
            tooltip.append("<br>No condition configured");
        }
        return tooltip.append("</html>").toString();
    }

    private String describeConditionTree(RoutineCondition condition, int depth)
    {
        StringBuilder description = new StringBuilder();
        for (int level = 0; level < depth; level++)
        {
            description.append("&nbsp;&nbsp;&nbsp;&nbsp;");
        }
        description.append(escape(condition.toString()));
        if (condition.isGroup() && condition.children != null)
        {
            for (RoutineCondition child : condition.children)
            {
                if (child != null)
                {
                    description.append("<br>").append(describeConditionTree(child, depth + 1));
                }
            }
        }
        return description.toString();
    }

    private JLabel createExtractionBadge(String text)
    {
        JLabel badge = new JLabel(text, JLabel.CENTER);
        badge.setFont(badge.getFont().deriveFont(java.awt.Font.BOLD, 13f));
        badge.setForeground(CURRENT_ACCENT);
        badge.setOpaque(true);
        badge.setBackground(CURRENT_BACKGROUND);
        badge.setBorder(BorderFactory.createEmptyBorder(2, 4, 2, 4));
        return badge;
    }

    private JLabel heading(String text)
    {
        JLabel label = new JLabel(text == null ? "" : text);
        label.setForeground(TEXT);
        label.setFont(label.getFont().deriveFont(java.awt.Font.BOLD, 16f));
        return label;
    }

    private JLabel centeredHeading(String text)
    {
        JLabel label = heading(text);
        label.setHorizontalAlignment(JLabel.CENTER);
        label.setAlignmentX(CENTER_ALIGNMENT);
        label.setFont(label.getFont().deriveFont(java.awt.Font.BOLD, 24f));
        return label;
    }

    private JLabel subheading(String text)
    {
        JLabel label = new JLabel(text);
        label.setForeground(MUTED);
        label.setFont(label.getFont().deriveFont(15f));
        return label;
    }

    private SidebarButton styledButton(String label, SidebarIcon.Symbol symbol, Color background,
        Color foreground, Runnable action)
    {
        SidebarButton button = new SidebarButton(label, symbol, background, foreground);
        button.addActionListener(event -> action.run());
        return button;
    }

    private void addIconButton(JPanel panel, SidebarIcon.Symbol symbol, String tooltip, Color color, Runnable action)
    {
        SidebarButton button = styledButton("", symbol, BUTTON_BACKGROUND, color, action);
        button.setToolTipText(tooltip);
        button.getAccessibleContext().setAccessibleName(tooltip);
        if (panel.getLayout() instanceof java.awt.FlowLayout)
        {
            button.setBorder(BorderFactory.createEmptyBorder(3, 4, 3, 4));
        }
        panel.add(button);
    }

    private void addButton(JPanel panel, String label, Runnable action)
    {
        SidebarButton button = styledButton(label, null, BUTTON_BACKGROUND, TEXT, action);
        button.setAlignmentX(LEFT_ALIGNMENT);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, button.getPreferredSize().height));
        panel.add(button);
    }

    private String escape(String text)
    {
        return text == null ? "" : text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
