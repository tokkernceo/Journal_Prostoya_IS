package ru.downtimejournal.ui;

import ru.downtimejournal.service.ObjectGroupService;
import ru.downtimejournal.service.TriggerService;
import ru.downtimejournal.service.EventTypeService;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.*;
import java.util.List;

public class GroupTriggerDialog extends JDialog {
    private final ObjectGroupService groups;
    private final TriggerService triggers;
    private final EventTypeService eventTypes;
    private final Runnable groupsChanged;
    private final JPanel groupButtons = new JPanel();
    private final JLabel selectedTitle = new JLabel();
    private final JLabel validationMessage = new JLabel(" ");
    private final JPanel keywordRows = new JPanel();
    private final List<JTextField> keywordFields = new ArrayList<>();
    private final List<JComboBox<String>> typeFields = new ArrayList<>();
    private final JButton save = new JButton("Сохранить и закрыть");
    private final Map<String, List<KeywordDraft>> drafts = new LinkedHashMap<>();
    private String selectedGroup;

    public GroupTriggerDialog(Window owner, ObjectGroupService groups, TriggerService triggers, EventTypeService eventTypes, Runnable groupsChanged) {
        super(owner, "Группы и триггеры", ModalityType.APPLICATION_MODAL);
        this.groups = groups;
        this.triggers = triggers;
        this.eventTypes = eventTypes;
        this.groupsChanged = groupsChanged;
        Map<String, List<String>> values = triggers.getTriggers();
        for (String group : groups.all()) drafts.put(group, values.getOrDefault(TriggerService.groupKey(group), List.of()).stream()
                .flatMap(value -> TriggerService.parseLines(value).stream())
                .map(keyword -> new KeywordDraft(keyword, eventTypes.typeForKeyword(keyword)))
                .collect(java.util.stream.Collectors.toCollection(ArrayList::new)));

        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        JPanel sidebar = new JPanel(new BorderLayout(0, 8));
        sidebar.setBackground(UiTheme.BACKGROUND);
        sidebar.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 14));
        JLabel groupsLabel = new JLabel("ГРУППЫ ОБЪЕКТОВ");
        groupsLabel.setFont(new Font("Segoe UI", Font.BOLD, 11));
        groupsLabel.setForeground(UiTheme.MUTED);
        sidebar.add(groupsLabel, BorderLayout.NORTH);
        groupButtons.setLayout(new BoxLayout(groupButtons, BoxLayout.Y_AXIS));
        groupButtons.setBackground(UiTheme.BACKGROUND);
        sidebar.add(new JScrollPane(groupButtons), BorderLayout.CENTER);
        sidebar.setPreferredSize(new Dimension(245, 400));

        JPanel editor = new JPanel(new BorderLayout(8, 10));
        editor.setBackground(UiTheme.SURFACE);
        editor.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(UiTheme.BORDER), BorderFactory.createEmptyBorder(15, 16, 15, 16)));
        selectedTitle.setFont(new Font("Segoe UI", Font.BOLD, 18));
        selectedTitle.setForeground(UiTheme.TEXT);
        JLabel help = new JLabel("Одна фраза в строке. Справа выберите тип события для ключевого слова.");
        help.setForeground(UiTheme.MUTED);
        JPanel editorHeader = new JPanel();
        editorHeader.setOpaque(false);
        editorHeader.setLayout(new BoxLayout(editorHeader, BoxLayout.Y_AXIS));
        editorHeader.add(selectedTitle);
        editorHeader.add(Box.createVerticalStrut(5));
        editorHeader.add(help);
        editor.add(editorHeader, BorderLayout.NORTH);
        JPanel editorBody = new JPanel(new BorderLayout(0, 7));
        editorBody.setOpaque(false);
        keywordRows.setLayout(new BoxLayout(keywordRows, BoxLayout.Y_AXIS));
        keywordRows.setBackground(UiTheme.SURFACE);
        JScrollPane keywordScroll = new JScrollPane(keywordRows);
        keywordScroll.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        editorBody.add(keywordScroll, BorderLayout.CENTER);
        validationMessage.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        validationMessage.setForeground(new Color(180, 55, 45));
        JButton addKeyword = new JButton("＋ Добавить ключевое слово");
        addKeyword.setFocusPainted(false);
        addKeyword.setForeground(UiTheme.ACCENT);
        addKeyword.addActionListener(e -> addKeywordRow(new KeywordDraft("", eventTypes.defaultType()), true));
        JButton manageTypes = new JButton("Типы событий");
        manageTypes.setFocusPainted(false);
        manageTypes.addActionListener(e -> {
            saveDraft();
            new EventTypeManagerDialog(this, eventTypes).setVisible(true);
            rebuildKeywordRows(drafts.getOrDefault(selectedGroup, List.of()));
        });
        JPanel keywordFooter = new JPanel(new BorderLayout(8, 0));
        keywordFooter.setOpaque(false);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
        actions.setOpaque(false);
        actions.add(manageTypes);
        actions.add(addKeyword);
        keywordFooter.add(validationMessage, BorderLayout.CENTER);
        keywordFooter.add(actions, BorderLayout.EAST);
        editorBody.add(keywordFooter, BorderLayout.SOUTH);
        editor.add(editorBody, BorderLayout.CENTER);

        save.setFocusPainted(false);
        save.addActionListener(e -> finish());
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        footer.setOpaque(false);
        footer.add(save);
        editor.add(footer, BorderLayout.SOUTH);

        JPanel content = new JPanel(new BorderLayout(12, 0));
        content.setBackground(UiTheme.BACKGROUND);
        content.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        content.add(sidebar, BorderLayout.WEST);
        content.add(editor, BorderLayout.CENTER);
        setContentPane(content);
        rebuildGroupList(groups.all().isEmpty() ? null : groups.all().get(0));
        setMinimumSize(new Dimension(820, 520));
        setSize(900, 560);
        setLocationRelativeTo(owner);
    }

    private void rebuildGroupList(String select) {
        groupButtons.removeAll();
        ButtonGroup selection = new ButtonGroup();
        for (String name : groups.all()) {
            JToggleButton button = new JToggleButton(name);
            button.setHorizontalAlignment(SwingConstants.LEFT);
            button.setFocusPainted(false);
            button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
            button.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 8));
            button.addActionListener(e -> selectGroup(name));
            button.addMouseListener(new MouseAdapter() {
                @Override public void mousePressed(MouseEvent e) { showGroupMenu(e, name, button); }
                @Override public void mouseReleased(MouseEvent e) { showGroupMenu(e, name, button); }
            });
            selection.add(button);
            groupButtons.add(button);
            if (Objects.equals(name, select)) button.setSelected(true);
        }
        JButton add = new JButton("Добавить группу");
        add.setAlignmentX(Component.LEFT_ALIGNMENT);
        add.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        add.setFocusPainted(false);
        add.setForeground(UiTheme.ACCENT);
        add.addActionListener(e -> addGroup());
        groupButtons.add(Box.createVerticalStrut(7));
        groupButtons.add(add);
        groupButtons.revalidate();
        groupButtons.repaint();
        if (select != null && groups.all().contains(select)) selectGroup(select);
        else if (!groups.all().isEmpty()) selectGroup(groups.all().get(0));
        else {
            selectedGroup = null;
            selectedTitle.setText("Добавьте группу");
            keywordFields.clear();
            typeFields.clear();
            keywordRows.removeAll();
            keywordRows.revalidate();
            keywordRows.repaint();
        }
    }

    private void selectGroup(String name) {
        saveDraft();
        selectedGroup = name;
        selectedTitle.setText(name);
        rebuildKeywordRows(drafts.getOrDefault(name, List.of()));
    }

    private void saveDraft() {
        if (selectedGroup != null) {
            List<KeywordDraft> values = new ArrayList<>();
            for (int index = 0; index < keywordFields.size(); index++) {
                String keyword = keywordFields.get(index).getText().trim();
                if (!keyword.isBlank()) values.add(new KeywordDraft(keyword, (String) typeFields.get(index).getSelectedItem()));
            }
            drafts.put(selectedGroup, values);
        }
    }

    private void validateDrafts() {
        saveDraft();
        Map<String, List<String>> values = triggers.getTriggers();
        for (String group : groups.all()) {
            values.put(TriggerService.groupKey(group), drafts.getOrDefault(group, List.of()).stream().map(KeywordDraft::keyword).toList());
        }
        Optional<String> duplicate = keywordFields.stream().map(JTextField::getText)
                .filter(text -> text.contains(",") || text.contains(";"))
                .findFirst().map(text -> "Вводите одно ключевое слово или фразу в каждое поле отдельно.")
                .or(() -> TriggerService.duplicateGroupTrigger(values));
        validationMessage.setText(duplicate.orElse(" "));
        save.setEnabled(duplicate.isEmpty());
    }

    private void rebuildKeywordRows(List<KeywordDraft> values) {
        keywordRows.removeAll();
        keywordFields.clear();
        typeFields.clear();
        for (KeywordDraft value : values) addKeywordRow(value, false);
        keywordRows.revalidate();
        keywordRows.repaint();
        validateDrafts();
    }

    private void addKeywordRow(KeywordDraft value, boolean focus) {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);
        row.setBorder(BorderFactory.createEmptyBorder(5, 7, 5, 7));
        JTextField field = new JTextField(value.keyword());
        field.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        field.setToolTipText("Одно ключевое слово или фраза");
        JComboBox<String> type = new JComboBox<>(eventTypes.all().toArray(String[]::new));
        type.setSelectedItem(eventTypes.all().contains(value.eventType()) ? value.eventType() : eventTypes.defaultType());
        typeFields.add(type);
        JButton remove = new JButton("Удалить");
        remove.setFocusPainted(false);
        remove.addActionListener(e -> {
            keywordRows.remove(row);
            keywordFields.remove(field);
            typeFields.remove(type);
            keywordRows.revalidate();
            keywordRows.repaint();
            validateDrafts();
        });
        JPanel rowInput = new JPanel(new BorderLayout(6, 0));
        rowInput.setOpaque(false);
        rowInput.add(field, BorderLayout.CENTER);
        rowInput.add(type, BorderLayout.EAST);
        type.setPreferredSize(new Dimension(165, type.getPreferredSize().height));
        row.add(rowInput, BorderLayout.CENTER);
        row.add(remove, BorderLayout.EAST);
        keywordFields.add(field);
        keywordRows.add(row);
        keywordRows.revalidate();
        keywordRows.repaint();
        field.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { validateDrafts(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { validateDrafts(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { validateDrafts(); }
        });
        if (focus) field.requestFocusInWindow();
        validateDrafts();
    }

    private void addGroup() {
        String name = JOptionPane.showInputDialog(this, "Название новой группы:", "Добавить группу", JOptionPane.PLAIN_MESSAGE);
        if (name == null) return;
        try {
            groups.add(name);
            triggers.ensureGroups(List.of(name.trim()));
            drafts.put(name.trim(), new ArrayList<>());
            groupsChanged.run();
            rebuildGroupList(name.trim());
        } catch (Exception ex) { showError(ex); }
    }

    private void showGroupMenu(MouseEvent event, String name, JToggleButton button) {
        if (!event.isPopupTrigger()) return;
        button.setSelected(true);
        selectGroup(name);
        JPopupMenu menu = new JPopupMenu();
        JMenuItem rename = new JMenuItem("Переименовать группу");
        rename.addActionListener(e -> renameGroup(name));
        JMenuItem delete = new JMenuItem("Удалить группу");
        delete.addActionListener(e -> deleteGroup(name));
        menu.add(rename);
        menu.add(delete);
        menu.show(button, event.getX(), event.getY());
    }

    private void renameGroup(String oldName) {
        String name = JOptionPane.showInputDialog(this, "Новое название группы:", oldName);
        if (name == null || name.isBlank()) return;
        try {
            saveDraft();
            List<KeywordDraft> value = drafts.remove(oldName);
            groups.rename(oldName, name);
            triggers.renameGroup(oldName, name.trim());
            drafts.put(name.trim(), value == null ? new ArrayList<>() : value);
            groupsChanged.run();
            rebuildGroupList(name.trim());
        } catch (Exception ex) { showError(ex); }
    }

    private void deleteGroup(String name) {
        if (JOptionPane.showConfirmDialog(this, "Удалить группу «" + name + "» и её триггеры?", "Удаление группы", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        try {
            groups.delete(name);
            triggers.removeGroup(name);
            drafts.remove(name);
            groupsChanged.run();
            rebuildGroupList(null);
        } catch (Exception ex) { showError(ex); }
    }

    private void finish() {
        saveDraft();
        validateDrafts();
        if (!save.isEnabled()) {
            JOptionPane.showMessageDialog(this, validationMessage.getText(), "Повторяющийся триггер", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Map<String, List<String>> updated = triggers.getTriggers();
        for (String group : groups.all()) {
            List<KeywordDraft> list = drafts.getOrDefault(group, List.of());
            updated.put(TriggerService.groupKey(group), list.stream().map(KeywordDraft::keyword).toList());
        }
        try {
            triggers.update(updated);
            for (String group : groups.all()) drafts.getOrDefault(group, List.of())
                    .forEach(keyword -> eventTypes.assign(keyword.keyword(), keyword.eventType()));
            groupsChanged.run();
            dispose();
        } catch (Exception ex) { showError(ex); }
    }

    private void showError(Exception ex) {
        JOptionPane.showMessageDialog(this, ex.getMessage(), "Не удалось изменить группу", JOptionPane.ERROR_MESSAGE);
    }

    private record KeywordDraft(String keyword, String eventType) { }
}
