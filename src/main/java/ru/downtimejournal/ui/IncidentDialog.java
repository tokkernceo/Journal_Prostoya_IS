package ru.downtimejournal.ui;

import ru.downtimejournal.model.*;
import ru.downtimejournal.service.IncidentStatusService;
import javax.swing.*;
import java.awt.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class IncidentDialog extends JDialog {
    private static final DateTimeFormatter FORMAT=DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
    private final JTextField start=new JTextField(16), end=new JTextField(16), object=new JTextField(22), employee=new JTextField(22), position=new JTextField(22);
    private final JTextArea cause=new JTextArea(3,32);
    private final JComboBox<String> group; private final JComboBox<String> type;
    private final JComboBox<IncidentStatusDefinition> status;
    private final JTextArea source=new JTextArea(5,35); private boolean accepted;
    private final IncidentStatusService statuses;
    public IncidentDialog(Window owner,String title,DowntimeIncident value,List<String> groups,List<String> eventTypes,IncidentStatusService statuses) {
        super(owner,title,ModalityType.APPLICATION_MODAL);this.statuses=statuses; group=new JComboBox<>(groups.toArray(String[]::new)); type=new JComboBox<>(eventTypes.toArray(String[]::new));status=new JComboBox<>(statuses.all().toArray(IncidentStatusDefinition[]::new));
        if(value!=null) { start.setText(fmt(value.startDateTime)); end.setText(fmt(value.endDateTime)); object.setText(value.objectName); employee.setText(value.employeeName); position.setText(value.employeePosition); cause.setText(value.cause); group.setSelectedItem(value.objectGroup); if(value.incidentType!=null&&java.util.Arrays.stream(eventTypes.toArray(String[]::new)).noneMatch(value.incidentType::equals))type.addItem(value.incidentType); type.setSelectedItem(value.incidentType); status.getModel().setSelectedItem(statuses.all().stream().filter(item->item.id.equals(value.status)).findFirst().orElseGet(()->new IncidentStatusDefinition(value.status,statuses.label(value.status)))); source.setText(value.sourceMessage); }
        else { start.setText(fmt(LocalDateTime.now()));status.getModel().setSelectedItem(statuses.all().stream().filter(item->item.id.equals(statuses.defaultStatusId())).findFirst().orElse(null)); if (!groups.isEmpty()) { group.setSelectedIndex(0); object.setText(groups.get(0)); } }
        source.setLineWrap(true); source.setWrapStyleWord(true);cause.setLineWrap(true);cause.setWrapStyleWord(true);
        JPanel fields=new JPanel(new GridBagLayout());fields.setBorder(BorderFactory.createEmptyBorder(12,14,12,14)); GridBagConstraints c=new GridBagConstraints(); c.insets=new Insets(5,7,5,7); c.fill=GridBagConstraints.HORIZONTAL;
        int row=0; addRow(fields,c,row++,"Начало (дд.мм.гггг чч:мм)",start); addRow(fields,c,row++,"Статус",status); addRow(fields,c,row++,"Окончание (для закрытого статуса)",end); addRow(fields,c,row++,"Группа объектов",group); addRow(fields,c,row++,"Объект",object); addRow(fields,c,row++,"ФИО работника",employee); addRow(fields,c,row++,"Должность",position); addRow(fields,c,row++,"Причина / описание",new JScrollPane(cause)); addRow(fields,c,row++,"Тип события",type); addRow(fields,c,row,"Исходное сообщение",new JScrollPane(source));
        JButton ok=new JButton("Сохранить"),cancel=new JButton("Отмена"); ok.addActionListener(e->{accepted=true;dispose();}); cancel.addActionListener(e->dispose());
        JPanel buttons=new JPanel(new FlowLayout(FlowLayout.RIGHT,8,10));buttons.setBorder(BorderFactory.createMatteBorder(1,0,0,0,UiTheme.BORDER));buttons.add(ok);buttons.add(cancel);
        setLayout(new BorderLayout());add(fields,BorderLayout.CENTER);add(buttons,BorderLayout.SOUTH);getRootPane().setDefaultButton(ok);pack();setLocationRelativeTo(owner);
    }
    private static void addRow(JPanel p,GridBagConstraints c,int row,String label,Component input){ c.gridy=row;c.gridx=0;c.weightx=0;JLabel caption=new JLabel(label);caption.setForeground(UiTheme.MUTED);p.add(caption,c);c.gridx=1;c.weightx=1;p.add(input,c); }
    private static String fmt(LocalDateTime d){return d==null?"":d.format(FORMAT);}
    public boolean accepted(){return accepted;}
    public DowntimeIncident value(DowntimeIncident base){
        DowntimeIncident i=base==null?new DowntimeIncident():base;
        i.startDateTime=LocalDateTime.parse(start.getText().trim(),FORMAT); String e=end.getText().trim(); i.endDateTime=e.isEmpty()?null:LocalDateTime.parse(e,FORMAT);
        i.objectGroup=(String)group.getSelectedItem();i.objectName=object.getText().trim();i.employeeName=employee.getText().trim();i.employeePosition=position.getText().trim();i.cause=cause.getText().trim();i.incidentType=(String)type.getSelectedItem();i.sourceMessage=source.getText();
        IncidentStatusDefinition selectedStatus=(IncidentStatusDefinition)status.getSelectedItem();i.status=selectedStatus==null?statuses.defaultStatusId():selectedStatus.id;
        if(statuses.isClosed(i.status)){String endText=end.getText().trim();i.endDateTime=endText.isEmpty()?null:LocalDateTime.parse(endText,FORMAT);if(i.endDateTime!=null)i.closeAt(i.endDateTime);}
        else{i.endDateTime=null;i.durationMinutes=0;}
        return i;
    }
}
