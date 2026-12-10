package ru.downtimejournal.ui;

import ru.downtimejournal.model.IncidentStatusDefinition;
import ru.downtimejournal.service.IncidentStatusService;

import javax.swing.*;
import java.awt.*;

public class StatusManagerDialog extends JDialog {
    private final IncidentStatusService statuses;
    private final DefaultListModel<IncidentStatusDefinition> model = new DefaultListModel<>();
    private final JList<IncidentStatusDefinition> list = new JList<>(model);

    public StatusManagerDialog(Window owner, IncidentStatusService statuses) {
        super(owner, "Статусы записей", ModalityType.APPLICATION_MODAL);
        this.statuses = statuses;
        JPanel content = new JPanel(new BorderLayout(8, 8));
        content.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        content.add(new JLabel("Добавляйте статусы и назначайте статус по умолчанию и статус закрытия."), BorderLayout.NORTH);
        content.add(new JScrollPane(list), BorderLayout.CENTER);
        JButton add = new JButton("Добавить статус");
        JButton makeDefault = new JButton("Статус по умолчанию");
        JButton makeClosed = new JButton("Статус закрытия");
        JButton remove = new JButton("Удалить выбранный");
        JButton close = new JButton("Готово");
        add.addActionListener(e -> addStatus());
        makeDefault.addActionListener(e -> setDefault());
        makeClosed.addActionListener(e -> setClosed());
        remove.addActionListener(e -> removeStatus());
        close.addActionListener(e -> dispose());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        actions.add(add); actions.add(makeDefault); actions.add(makeClosed); actions.add(remove);
        JPanel buttons = new JPanel(new BorderLayout());
        buttons.add(actions, BorderLayout.CENTER);
        JPanel done = new JPanel(new FlowLayout(FlowLayout.RIGHT)); done.add(close);
        buttons.add(done, BorderLayout.EAST);
        content.add(buttons, BorderLayout.SOUTH);
        add(content);
        setSize(540, 360);
        setLocationRelativeTo(owner);
        refresh();
    }

    private void addStatus() {
        String label = JOptionPane.showInputDialog(this, "Название нового статуса:", "Добавить статус", JOptionPane.PLAIN_MESSAGE);
        if (label == null) return;
        try { statuses.add(label); refresh(); }
        catch (IllegalArgumentException ex) { JOptionPane.showMessageDialog(this, ex.getMessage(), "Статус не добавлен", JOptionPane.WARNING_MESSAGE); }
    }

    private void removeStatus() {
        IncidentStatusDefinition selected = list.getSelectedValue();
        if (selected == null) return;
        try { statuses.remove(selected.id); refresh(); }
        catch (IllegalArgumentException ex) { JOptionPane.showMessageDialog(this, ex.getMessage(), "Статус не удалён", JOptionPane.WARNING_MESSAGE); }
    }

    private void setDefault() { updateRole(true); }
    private void setClosed() { updateRole(false); }
    private void updateRole(boolean defaultRole) {
        IncidentStatusDefinition selected = list.getSelectedValue();
        if (selected == null) return;
        try {
            if (defaultRole) statuses.setDefault(selected.id); else statuses.setClosed(selected.id);
            refresh();
        } catch (IllegalArgumentException ex) { JOptionPane.showMessageDialog(this, ex.getMessage(), "Статус не изменён", JOptionPane.WARNING_MESSAGE); }
    }

    private void refresh() {
        model.clear();
        statuses.all().forEach(model::addElement);
        list.setCellRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> owner, Object value, int index, boolean selected, boolean focus) {
                super.getListCellRendererComponent(owner, value, index, selected, focus);
                IncidentStatusDefinition status = (IncidentStatusDefinition) value;
                String role = statuses.isDefault(status.id) ? " — по умолчанию" : statuses.isClosed(status.id) ? " — при закрытии" : "";
                setText(status.label + role);
                return this;
            }
        });
    }
}
