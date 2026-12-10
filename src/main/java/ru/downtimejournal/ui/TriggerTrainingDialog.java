package ru.downtimejournal.ui;

import ru.downtimejournal.service.EventTypeService;
import ru.downtimejournal.service.ObjectGroupService;
import ru.downtimejournal.service.TriggerService;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class TriggerTrainingDialog extends JDialog {
    private static final String CREATE_GROUP = "＋ Создать новую группу…";
    private final ObjectGroupService groups;
    private final TriggerService triggers;
    private final EventTypeService eventTypes;
    private final JComboBox<String> group = new JComboBox<>();
    private final JTextField newGroup = new JTextField(22);
    private final JTextField keyword = new JTextField(30);
    private final JComboBox<String> eventType;
    private boolean accepted;

    public TriggerTrainingDialog(Window owner, String sourceMessage, ObjectGroupService groups,
                                 TriggerService triggers, EventTypeService eventTypes) {
        super(owner, "Добавить правило распознавания", ModalityType.APPLICATION_MODAL);
        this.groups = groups;
        this.triggers = triggers;
        this.eventTypes = eventTypes;
        eventType = new JComboBox<>(eventTypes.all().toArray(String[]::new));
        keyword.setText(ObjectsText.suggest(sourceMessage));
        group.setEditable(false);
        groups.all().forEach(group::addItem);
        group.addItem(CREATE_GROUP);
        group.addActionListener(e -> newGroup.setEnabled(CREATE_GROUP.equals(group.getSelectedItem())));
        newGroup.setEnabled(CREATE_GROUP.equals(group.getSelectedItem()));

        JPanel fields = new JPanel(new GridBagLayout());
        fields.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 6, 6, 6);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 0;
        addRow(fields, c, 0, "Группа", group);
        addRow(fields, c, 1, "Новая группа", newGroup);
        addRow(fields, c, 2, "Ключевое слово / фраза", keyword);
        addRow(fields, c, 3, "Тип события", eventType);
        JLabel help = new JLabel("Правило будет сохранено и применено к этому сообщению.");
        help.setForeground(UiTheme.MUTED);
        c.gridy = 4; c.gridx = 1; c.weightx = 1;
        fields.add(help, c);

        JButton manageTypes = new JButton("Типы событий…");
        manageTypes.addActionListener(e -> {
            new EventTypeManagerDialog(this, eventTypes).setVisible(true);
            String selected = (String) eventType.getSelectedItem();
            eventType.setModel(new DefaultComboBoxModel<>(eventTypes.all().toArray(String[]::new)));
            eventType.setSelectedItem(eventTypes.all().contains(selected) ? selected : eventTypes.defaultType());
        });
        JButton save = new JButton("Сохранить правило");
        JButton cancel = new JButton("Отмена");
        save.addActionListener(e -> saveRule());
        cancel.addActionListener(e -> dispose());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(manageTypes); buttons.add(save); buttons.add(cancel);
        add(fields, BorderLayout.CENTER); add(buttons, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(save);
        pack(); setLocationRelativeTo(owner);
    }

    private void saveRule() {
        String word = keyword.getText().trim();
        String groupName = CREATE_GROUP.equals(group.getSelectedItem()) ? newGroup.getText().trim() : (String) group.getSelectedItem();
        if (groupName == null || groupName.isBlank()) { warn("Выберите или укажите группу."); return; }
        if (word.isBlank()) { warn("Введите ключевое слово или фразу."); return; }
        boolean create = CREATE_GROUP.equals(group.getSelectedItem());
        try {
            Map<String, List<String>> values = triggers.getTriggers();
            String key = TriggerService.groupKey(groupName);
            List<String> words = new ArrayList<>(values.getOrDefault(key, List.of()));
            words.add(word);
            values.put(key, words);
            var duplicate = TriggerService.duplicateGroupTrigger(values);
            if (duplicate.isPresent()) { warn(duplicate.get()); return; }
            if (create) groups.add(groupName);
            triggers.ensureGroups(List.of(groupName));
            triggers.update(values);
            eventTypes.assign(word, (String) eventType.getSelectedItem());
            accepted = true;
            dispose();
        } catch (Exception ex) { warn(ex.getMessage()); }
    }

    private void warn(String message) {
        JOptionPane.showMessageDialog(this, message, "Правило не сохранено", JOptionPane.WARNING_MESSAGE);
    }

    private static void addRow(JPanel panel, GridBagConstraints c, int row, String label, Component input) {
        c.gridy = row; c.gridx = 0; c.weightx = 0;
        panel.add(new JLabel(label), c);
        c.gridx = 1; c.weightx = 1;
        panel.add(input, c);
    }

    public boolean accepted() { return accepted; }

    private static final class ObjectsText {
        private static String suggest(String text) {
            if (text == null) return "";
            return text.replaceAll("\\s+", " ").trim();
        }
    }
}
