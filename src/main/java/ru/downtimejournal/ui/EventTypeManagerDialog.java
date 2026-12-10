package ru.downtimejournal.ui;

import ru.downtimejournal.service.EventTypeService;

import javax.swing.*;
import java.awt.*;

public class EventTypeManagerDialog extends JDialog {
    private final EventTypeService eventTypes;
    private final DefaultListModel<String> model = new DefaultListModel<>();
    private final JList<String> list = new JList<>(model);

    public EventTypeManagerDialog(Window owner, EventTypeService eventTypes) {
        super(owner, "Типы событий", ModalityType.APPLICATION_MODAL);
        this.eventTypes = eventTypes;
        setLayout(new BorderLayout(8, 8));
        JPanel content = new JPanel(new BorderLayout(8, 8));
        content.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        content.add(new JLabel("Добавляйте типы, которые можно назначать ключевым словам."), BorderLayout.NORTH);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        content.add(new JScrollPane(list), BorderLayout.CENTER);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton add = new JButton("Добавить тип");
        JButton remove = new JButton("Удалить выбранный");
        JButton close = new JButton("Готово");
        add.addActionListener(e -> addType());
        remove.addActionListener(e -> removeType());
        close.addActionListener(e -> dispose());
        buttons.add(add);
        buttons.add(remove);
        buttons.add(close);
        content.add(buttons, BorderLayout.SOUTH);
        add(content);
        setSize(440, 360);
        setLocationRelativeTo(owner);
        refresh();
    }

    private void addType() {
        String value = JOptionPane.showInputDialog(this, "Название нового типа события:", "Добавить тип", JOptionPane.PLAIN_MESSAGE);
        if (value == null) return;
        try { eventTypes.add(value); refresh(); }
        catch (IllegalArgumentException ex) { JOptionPane.showMessageDialog(this, ex.getMessage(), "Тип не добавлен", JOptionPane.WARNING_MESSAGE); }
    }

    private void removeType() {
        String selected = list.getSelectedValue();
        if (selected == null) return;
        try { eventTypes.remove(selected); refresh(); }
        catch (IllegalArgumentException ex) { JOptionPane.showMessageDialog(this, ex.getMessage(), "Тип не удалён", JOptionPane.WARNING_MESSAGE); }
    }

    private void refresh() {
        model.clear();
        eventTypes.all().forEach(model::addElement);
    }
}
