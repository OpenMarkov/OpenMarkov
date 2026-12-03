package org.openmarkov.gui.dialog;

import org.openmarkov.gui.commonComponents.JComboBoxFunctionRender;
import org.openmarkov.gui.configuration.versionControl.Commit;
import org.openmarkov.gui.configuration.versionControl.Task;
import org.openmarkov.gui.dialog.common.DialogBase;
import org.owasp.html.HtmlPolicyBuilder;
import org.owasp.html.PolicyFactory;

import javax.swing.DefaultListModel;
import javax.swing.JList;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextPane;
import javax.swing.ListSelectionModel;
import javax.swing.WindowConstants;
import javax.swing.event.ListSelectionEvent;
import javax.swing.text.html.HTMLEditorKit;
import javax.swing.text.html.StyleSheet;
import java.awt.Window;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public final class JChangelogDialog extends DialogBase {
    
    private final HashMap<Commit, List<Task>> tasksOf;
    
    private final JList<Commit> commitList;
    private final JTextPane commitDescription;
    
    public JChangelogDialog(Window owner) {
        this.tasksOf = new HashMap<>();
        super(owner);
        this.setModal(true);
        this.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        this.setTitle("Changelog");
        this.commitList = new JList<>();
        this.commitList.setCellRenderer(new JComboBoxFunctionRender<Commit>(commit -> {
            var commitAsString = commit.authoredAt().toString();
            if (commit == Commit.CURRENT.get()) {
                return "Current version - " + commitAsString;
            }
            if (commit == Commit.LAST.get()) {
                return "Last used version - " + commitAsString;
            }
            return commitAsString;
        }));
        DefaultListModel<Commit> model = new DefaultListModel<>();
        List<Commit> commits = Commit.ALL.get().stream().filter(this::shouldDisplay).toList();
        model.addAll(commits);
        this.commitList.setModel(model);
        this.commitList.setSelectionMode(ListSelectionModel.SINGLE_INTERVAL_SELECTION);
        
        HTMLEditorKit kit = new HTMLEditorKit();
        StyleSheet css = kit.getStyleSheet();
        css.addRule("p { margin-top: 0; margin-bottom: 8; }");
        css.addRule("td { padding: 0; }");
        
        this.commitDescription = new JTextPane();
        this.commitDescription.setEditorKit(kit);
        this.commitDescription.setEditable(false);
        
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, new JScrollPane(this.commitList), new JScrollPane(this.commitDescription));
        splitPane.setDividerLocation(Math.max(splitPane.getDividerLocation(), 150));
        this.add(splitPane);
        
        this.commitList.addListSelectionListener(this::onIntervalSelectionChanges);
        
        int currentCommitIndex = model.indexOf(Commit.CURRENT.get());
        int lastCommitIndex = model.indexOf(Commit.LAST.get());
        
        if (currentCommitIndex != -1 && lastCommitIndex != -1) {
            int first = Math.min(currentCommitIndex, lastCommitIndex);
            int last = Math.max(currentCommitIndex, lastCommitIndex);
            this.commitList.setSelectionInterval(first, Math.max(last - 1, first));
        } else if (Math.max(currentCommitIndex, lastCommitIndex) != -1) {
            this.commitList.setSelectedIndex(Math.max(currentCommitIndex, lastCommitIndex));
        }
        
        this.setSize(800, 600);
    }
    
    private boolean shouldDisplay(Commit commit) {
        if (commit == null) {
            return false;
        }
        if (commit == Commit.LAST.get() || commit == Commit.CURRENT.get()) {
            return true;
        }
        List<Task> tasks = this.tasksOf(commit, false);
        if (tasks.isEmpty()) {
            return false;
        }
        if (Arrays.stream(CATEGORIES).anyMatch(category -> tasks.stream().anyMatch(category::matches))) {
            return true;
        }
        return false;
    }
    
    public record Category(String name, EnumSet<Task.Kind> kinds) {
        private boolean matches(Task task) {
            return this.kinds().stream().anyMatch(task.kinds::contains);
        }
    }
    
    private static final Category[] CATEGORIES = new Category[]{
            new Category("New features", EnumSet.of(Task.Kind.FEATURE)),
            new Category("UX / UI", EnumSet.of(Task.Kind.UX, Task.Kind.UI)),
            new Category("Bugs", EnumSet.of(Task.Kind.BUGFIX)),
    };
    
    private static final PolicyFactory NO_HTML_POLICY = new HtmlPolicyBuilder().toFactory();
    
    private void onIntervalSelectionChanges(ListSelectionEvent listSelectionEvent) {
        var tasks = this.commitList.getSelectedValuesList()
                                   .stream()
                                   .map(commit -> tasksOf(commit, true))
                                   .flatMap(Collection::stream)
                                   .toList();
        
        var categoriesToTasks = tasks.stream()
                                     .flatMap(task -> Arrays.stream(JChangelogDialog.CATEGORIES)
                                                            .filter(category -> category.matches(task))
                                                            .findFirst()
                                                            .map(category -> Map.entry(category, task))
                                                            .stream())
                                     .collect(Collectors.groupingBy(
                                             Map.Entry::getKey,
                                             Collectors.mapping(Map.Entry::getValue, Collectors.toList())
                                     ));
        categoriesToTasks.remove(null);
        
        String categoriesAsHTML = categoriesToTasks.entrySet().stream()
                                                   .sorted(Comparator.comparingInt(entry -> Arrays.stream(JChangelogDialog.CATEGORIES)
                                                                                                  .toList()
                                                                                                  .indexOf(entry.getKey())))
                                                   .map(entry -> {
            String tasksAsHTML = entry.getValue()
                                      .stream()
                                      .map(task -> task.message)
                                      .distinct()
                                      .map(taskMessage -> JChangelogDialog.NO_HTML_POLICY.sanitize(taskMessage)
                                                                                         .replace("\n", "<br>"))
                                      .map(content -> "<table border='0' cellpadding='0' cellspacing='0' width='100%'>"
                                              + "<tr>"
                                              + "<td valign='top' width='20'><h3>&#8226;</h3></td>"
                                              + "<td valign='top'><h2>"
                                              + content
                                              + "</h2></td>"
                                              + "</tr>"
                                              + "</table><br>")
                                      .collect(Collectors.joining());
            return "<h1>" + JChangelogDialog.NO_HTML_POLICY.sanitize(entry.getKey().name) + "</h1>" + tasksAsHTML;
        }).collect(Collectors.joining());
        
        String html = "<html><body>" + categoriesAsHTML + "</body></html>";
        this.commitDescription.setText(html);
        this.commitDescription.setCaretPosition(0);
    }
    
    private List<Task> tasksOf(Commit commit, boolean canSave) {
        if (this.tasksOf.get(commit) instanceof List<Task> tasks) {
            return tasks;
        }
        List<Task> taskList = commit.tasks().toList();
        if (canSave) {
            this.tasksOf.put(commit, taskList);
        }
        return taskList;
    }
    
}
