package com.routineautopilot.sharing;

import com.routineautopilot.RoutineAutopilotPlugin;

import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.util.List;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import net.runelite.client.util.LinkBrowser;

public class RoutineMarketplaceBrowser
{
    private final RoutineAutopilotPlugin plugin;
    private final GitHubRoutineCatalog catalog;
    private final JDialog dialog;
    private final JTextField repository;
    private final JTextField search = new JTextField(16);
    private final JTextField activity = new JTextField(16);
    private final JTextField requirements = new JTextField(16);
    private final JComboBox<String> order = new JComboBox<>(new String[]{"Popular", "Recent"});
    private final DefaultListModel<GitHubRoutineCatalog.Submission> results = new DefaultListModel<>();
    private final JList<GitHubRoutineCatalog.Submission> list = new JList<>(results);
    private final JTextArea details = new JTextArea();
    private final JLabel status = new JLabel(" ");
    private final JButton importButton = new JButton("Import selected");
    private final JButton viewButton = new JButton("View on GitHub");
    private String loadedRepository;
    private int requestVersion;

    public RoutineMarketplaceBrowser(java.awt.Component parent, RoutineAutopilotPlugin plugin, GitHubRoutineCatalog catalog)
    {
        this.plugin = plugin;
        this.catalog = catalog;
        Window owner = SwingUtilities.getWindowAncestor(parent);
        dialog = new JDialog(owner, "Routine Marketplace Browser", Dialog.ModalityType.MODELESS);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        repository = new JTextField(plugin.getMarketplaceRepository(), 22);
        buildLayout();
        dialog.setSize(new Dimension(650, 480));
        dialog.setLocationRelativeTo(parent);
    }

    public void open()
    {
        dialog.setVisible(true);
        if (GitHubRoutineCatalog.isValidRepository(repository.getText().trim()))
        {
            loadResults(false);
        }
        else
        {
            status.setText("Enter a GitHub owner/repository to browse.");
            repository.requestFocusInWindow();
        }
    }

    private void buildLayout()
    {
        JPanel filters = new JPanel(new java.awt.GridLayout(0, 1, 0, 4));
        JPanel repositoryRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
        repositoryRow.add(new JLabel("GitHub repository"));
        repositoryRow.add(repository);
        JButton load = new JButton("Load");
        load.addActionListener(event -> loadResults(false));
        repositoryRow.add(load);
        filters.add(repositoryRow);
        JPanel searchRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
        searchRow.add(new JLabel("Search"));
        searchRow.add(search);
        searchRow.add(order);
        JButton find = new JButton("Search");
        find.addActionListener(event -> loadResults(false));
        search.addActionListener(event -> loadResults(false));
        order.addActionListener(event -> loadResults(false));
        searchRow.add(find);
        JButton refresh = new JButton("Refresh");
        refresh.addActionListener(event -> loadResults(true));
        searchRow.add(refresh);
        filters.add(searchRow);
        JPanel filterRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
        filterRow.add(new JLabel("Activity"));
        filterRow.add(activity);
        filterRow.add(new JLabel("Requirements"));
        filterRow.add(requirements);
        activity.addActionListener(event -> loadResults(false));
        requirements.addActionListener(event -> loadResults(false));
        filters.add(filterRow);
        dialog.add(filters, BorderLayout.NORTH);

        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setCellRenderer((items, submission, index, isSelected, hasFocus) ->
        {
            DefaultListCellRenderer renderer = new DefaultListCellRenderer();
            renderer.putClientProperty("html.disable", Boolean.TRUE);
            String votes = submission.reactions == null ? "0" : String.valueOf(submission.reactions.upvotes);
            return renderer.getListCellRendererComponent(items, submission.title + "  ·  " + votes + " 👍",
                index, isSelected, hasFocus);
        });
        details.setEditable(false);
        details.setLineWrap(true);
        details.setWrapStyleWord(true);
        list.addListSelectionListener(event -> showSelection());
        JSplitPane content = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, new JScrollPane(list), new JScrollPane(details));
        content.setResizeWeight(0.4);
        dialog.add(content, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout());
        footer.add(status, BorderLayout.NORTH);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        importButton.setEnabled(false);
        viewButton.setEnabled(false);
        importButton.addActionListener(event ->
        {
            GitHubRoutineCatalog.Submission selected = list.getSelectedValue();
            if (selected != null)
            {
                plugin.importRoutine(selected.code);
            }
        });
        viewButton.addActionListener(event ->
        {
            GitHubRoutineCatalog.Submission selected = list.getSelectedValue();
            if (selected != null && loadedRepository != null)
            {
                LinkBrowser.browse("https://github.com/" + loadedRepository + "/issues/" + selected.number);
            }
        });
        actions.add(viewButton);
        actions.add(importButton);
        footer.add(actions, BorderLayout.SOUTH);
        dialog.add(footer, BorderLayout.SOUTH);
    }

    private void loadResults(boolean forceRefresh)
    {
        String selectedRepository = repository.getText().trim();
        if (!GitHubRoutineCatalog.isValidRepository(selectedRepository))
        {
            // Ignore responses from any earlier search and clear its selectable results.
            requestVersion++;
            loadedRepository = null;
            results.clear();
            showSelection();
            status.setText("Enter a valid GitHub owner/repository.");
            return;
        }
        plugin.saveMarketplaceRepository(selectedRepository);
        loadedRepository = selectedRepository;
        int currentRequest = ++requestVersion;
        results.clear();
        showSelection();
        status.setText("Loading public GitHub submissions…");
        catalog.search(selectedRepository, search.getText(), activity.getText(), requirements.getText(),
            order.getSelectedIndex() == 0, forceRefresh,
            (submissions, error) -> SwingUtilities.invokeLater(() ->
            {
                if (!dialog.isDisplayable() || currentRequest != requestVersion)
                {
                    return;
                }
                for (GitHubRoutineCatalog.Submission submission : submissions)
                {
                    results.addElement(submission);
                }
                status.setText(error != null ? error : submissions.size() + " submissions shown (up to 30).");
                if (!results.isEmpty())
                {
                    list.setSelectedIndex(0);
                }
            }));
    }

    private void showSelection()
    {
        GitHubRoutineCatalog.Submission selected = list.getSelectedValue();
        importButton.setEnabled(selected != null);
        viewButton.setEnabled(selected != null);
        if (selected == null)
        {
            details.setText("");
            return;
        }
        String body = selected.body == null ? "" : selected.body;
        details.setText(body.replace(selected.code, "[Sharing code available to import]"));
        details.setCaretPosition(0);
    }
}
