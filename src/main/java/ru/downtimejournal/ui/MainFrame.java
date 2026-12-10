package ru.downtimejournal.ui;

import ru.downtimejournal.model.*;
import ru.downtimejournal.service.*;
import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import java.awt.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import java.util.stream.Collectors;

public class MainFrame extends JFrame implements JournalObserver {
    private static final DateTimeFormatter FORMAT=DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
    private final JournalService service; private final TriggerService triggers; private final ObjectGroupService groups; private final EventTypeService eventTypes; private final IncidentStatusService statuses;
    private final IncidentTableModel tableModel=new IncidentTableModel(); private final JTable table=new JTable(tableModel);
    private final JComboBox<StatusFilter> status=new JComboBox<>(); private final JComboBox<String> groupFilter=new JComboBox<>();
    private final JTextField search=new JTextField(22); private final JLabel stats=new JLabel();
    private List<DowntimeIncident> shown=new ArrayList<>();
    public MainFrame(JournalService service,TriggerService triggers,ObjectGroupService groups,EventTypeService eventTypes,IncidentStatusService statuses){
        super("Журнал учёта технических простоев");this.service=service;this.triggers=triggers;this.groups=groups;this.eventTypes=eventTypes;this.statuses=statuses;service.addObserver(this);
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);setMinimumSize(new Dimension(1120,650));getContentPane().setBackground(UiTheme.BACKGROUND);setLayout(new BorderLayout(10,10));
        JPanel top=new JPanel();top.setOpaque(false);top.setAlignmentX(Component.LEFT_ALIGNMENT);top.setLayout(new BoxLayout(top,BoxLayout.Y_AXIS));top.setBorder(BorderFactory.createEmptyBorder(18,20,6,20));
        JLabel title=new JLabel("Журнал технических простоев");title.setFont(new Font("Segoe UI",Font.BOLD,22));title.setForeground(UiTheme.TEXT);
        JLabel subtitle=new JLabel("Инциденты ИТ-инфраструктуры · импорт, контроль и отчётность");subtitle.setForeground(UiTheme.MUTED);
        JPanel heading=new JPanel();heading.setOpaque(false);heading.setAlignmentX(Component.LEFT_ALIGNMENT);heading.setLayout(new BoxLayout(heading,BoxLayout.Y_AXIS));heading.add(title);heading.add(Box.createVerticalStrut(3));heading.add(subtitle);top.add(heading);top.add(Box.createVerticalStrut(12));
        JToolBar toolbar=new JToolBar();toolbar.setAlignmentX(Component.LEFT_ALIGNMENT);toolbar.setFloatable(false);toolbar.setOpaque(false);toolbar.setBorder(BorderFactory.createEmptyBorder());
        addButton(toolbar,"Новая запись",e->edit(null),true); addButton(toolbar,"Импорт чата",e->importChat(),true); toolbar.addSeparator(); addButton(toolbar,"Изменить",e->edit(selected()),false); addButton(toolbar,"Закрыть",e->closeSelected(),false); addButton(toolbar,"Удалить",e->deleteSelected(),false); toolbar.addSeparator(); addButton(toolbar,"Группы и триггеры",e->editGroupTriggers(),false); addButton(toolbar,"Статусы",e->{new StatusManagerDialog(this,statuses).setVisible(true);refreshStatusOptions();refresh();},false); toolbar.addSeparator(); addButton(toolbar,"Экспорт",e->export(),true);top.add(toolbar);add(top,BorderLayout.NORTH);
        JPanel filters=new JPanel(new FlowLayout(FlowLayout.LEFT,12,10));filters.setBackground(UiTheme.SURFACE);filters.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(UiTheme.BORDER),BorderFactory.createEmptyBorder(0,8,0,8)));filters.add(new JLabel("Статус"));filters.add(status);filters.add(new JLabel("Группа объектов"));filters.add(groupFilter);filters.add(new JLabel("Поиск"));filters.add(search);
        groupFilter.addItem("Все группы");groups.all().forEach(groupFilter::addItem);refreshStatusOptions();
        status.addActionListener(e->refresh());groupFilter.addActionListener(e->refresh());search.getDocument().addDocumentListener(new javax.swing.event.DocumentListener(){public void insertUpdate(javax.swing.event.DocumentEvent e){refresh();}public void removeUpdate(javax.swing.event.DocumentEvent e){refresh();}public void changedUpdate(javax.swing.event.DocumentEvent e){refresh();}});
        JPanel center=new JPanel(new BorderLayout(0,10));center.setOpaque(false);center.setBorder(BorderFactory.createEmptyBorder(0,20,0,20));center.add(filters,BorderLayout.NORTH);table.setAutoCreateRowSorter(true);table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);table.setRowHeight(32);table.setShowVerticalLines(false);table.setGridColor(new Color(235,239,245));table.setFillsViewportHeight(true);table.getTableHeader().setPreferredSize(new Dimension(10,38));table.getTableHeader().setReorderingAllowed(false);table.setDefaultRenderer(Object.class,new RowRenderer());
        int[] widths={55,145,145,115,235,185,300,155,95};for(int c=0;c<widths.length;c++)table.getColumnModel().getColumn(c).setPreferredWidth(widths[c]);table.getColumnModel().getColumn(8).setCellRenderer(new StatusRenderer());
        JScrollPane tableScroll=new JScrollPane(table);tableScroll.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));center.add(tableScroll,BorderLayout.CENTER);add(center,BorderLayout.CENTER);
        stats.setOpaque(true);stats.setBackground(UiTheme.SURFACE);stats.setForeground(UiTheme.TEXT);stats.setFont(new Font("Segoe UI",Font.BOLD,13));stats.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1,0,0,0,UiTheme.BORDER),BorderFactory.createEmptyBorder(13,20,13,20)));add(stats,BorderLayout.SOUTH);
        table.addMouseListener(new java.awt.event.MouseAdapter(){@Override public void mouseClicked(java.awt.event.MouseEvent e){if(e.getClickCount()==2)edit(selected());}@Override public void mousePressed(java.awt.event.MouseEvent e){popup(e);}@Override public void mouseReleased(java.awt.event.MouseEvent e){popup(e);}private void popup(java.awt.event.MouseEvent e){if(!e.isPopupTrigger())return;int row=table.rowAtPoint(e.getPoint());if(row>=0)table.setRowSelectionInterval(row,row);JPopupMenu menu=new JPopupMenu();menu.add("Открыть исходное сообщение").addActionListener(x->viewSource());menu.add("Изменить запись").addActionListener(x->edit(selected()));menu.add("Закрыть инцидент").addActionListener(x->closeSelected());menu.add("Удалить запись").addActionListener(x->deleteSelected());menu.show(table,e.getX(),e.getY());}});
        table.setToolTipText("Дважды щёлкните запись, чтобы изменить её; правый щелчок открывает дополнительные действия");search.setToolTipText("Поиск по объекту, описанию и причине простоя");status.setToolTipText("Отфильтровать инциденты по статусу");groupFilter.setToolTipText("Показать инциденты выбранной группы объектов");
        installShortcuts();
        refresh();setLocationByPlatform(true);
    }
    private static void addButton(JToolBar bar,String label,java.awt.event.ActionListener action,boolean primary){JButton b=new JButton(label);b.setFocusPainted(false);b.setFont(new Font("Segoe UI",Font.BOLD,12));b.setMargin(new Insets(8,12,8,12));b.setBackground(primary?new Color(235,243,255):UiTheme.SURFACE);b.setForeground(primary?UiTheme.ACCENT:UiTheme.TEXT);b.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(primary?new Color(202,221,248):UiTheme.BORDER),BorderFactory.createEmptyBorder(1,2,1,2)));if(label.contains("Новая"))b.setToolTipText("Создать запись (Ctrl+N)");else if(label.contains("Импорт"))b.setToolTipText("Вставить сообщения или загрузить .txt (Ctrl+I)");else if(label.contains("Экспорт"))b.setToolTipText("Сохранить отчёт в CSV, TXT или JSON (Ctrl+E)");b.addActionListener(action);bar.add(b);bar.add(Box.createHorizontalStrut(5));}
    private void installShortcuts(){
        JRootPane root=getRootPane();InputMap map=root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);ActionMap actions=root.getActionMap();
        map.put(KeyStroke.getKeyStroke("control N"),"newIncident");actions.put("newIncident",new AbstractAction(){public void actionPerformed(java.awt.event.ActionEvent e){edit(null);}});
        map.put(KeyStroke.getKeyStroke("control I"),"importChat");actions.put("importChat",new AbstractAction(){public void actionPerformed(java.awt.event.ActionEvent e){importChat();}});
        map.put(KeyStroke.getKeyStroke("control E"),"exportReport");actions.put("exportReport",new AbstractAction(){public void actionPerformed(java.awt.event.ActionEvent e){export();}});
        map.put(KeyStroke.getKeyStroke("DELETE"),"deleteIncident");actions.put("deleteIncident",new AbstractAction(){public void actionPerformed(java.awt.event.ActionEvent e){deleteSelected();}});
    }
    private static class RowRenderer extends javax.swing.table.DefaultTableCellRenderer { @Override public Component getTableCellRendererComponent(JTable t,Object v,boolean selected,boolean focus,int row,int col){Component c=super.getTableCellRendererComponent(t,v,selected,focus,row,col);c.setBackground(selected?UiTheme.SELECTED:(row%2==0?Color.WHITE:new Color(249,251,253)));c.setForeground(UiTheme.TEXT);setBorder(BorderFactory.createEmptyBorder(0,9,0,9));return c;} }
    private class StatusRenderer extends javax.swing.table.DefaultTableCellRenderer { @Override public Component getTableCellRendererComponent(JTable t,Object v,boolean selected,boolean focus,int row,int col){Component c=super.getTableCellRendererComponent(t,statuses.label(Objects.toString(v,"")),selected,focus,row,col);boolean closed=statuses.isClosed(Objects.toString(v,""));c.setBackground(selected?UiTheme.SELECTED:(closed?new Color(236,248,241):new Color(255,248,231)));c.setForeground(closed?new Color(37,126,79):new Color(166,112,20));setHorizontalAlignment(CENTER);setBorder(BorderFactory.createEmptyBorder(0,5,0,5));return c;} }
    private DowntimeIncident selected(){int row=table.getSelectedRow();if(row<0)return null;return shown.get(table.convertRowIndexToModel(row));}
    private void edit(DowntimeIncident base){IncidentDialog d=new IncidentDialog(this,base==null?"Новая запись":"Редактирование записи",base,groups.all(),eventTypes.all(),statuses);d.setVisible(true);if(d.accepted())try{service.save(d.value(base));refresh();}catch(Exception ex){JOptionPane.showMessageDialog(this,ex.getMessage(),"Ошибка",JOptionPane.ERROR_MESSAGE);}}
    private void closeSelected(){DowntimeIncident i=selected();if(i==null){warnSelect();return;}String value=JOptionPane.showInputDialog(this,"Время восстановления (дд.мм.гггг чч:мм):",LocalDateTime.now().format(FORMAT));if(value==null)return;try{service.close(i.id,LocalDateTime.parse(value.trim(),FORMAT));}catch(Exception ex){JOptionPane.showMessageDialog(this,"Проверьте время в формате дд.мм.гггг чч:мм.\n"+ex.getMessage(),"Ошибка",JOptionPane.ERROR_MESSAGE);}}
    private void deleteSelected(){DowntimeIncident i=selected();if(i==null){warnSelect();return;}if(JOptionPane.showConfirmDialog(this,"Удалить запись о «"+i.objectName+"»?","Подтверждение",JOptionPane.YES_NO_OPTION)==JOptionPane.YES_OPTION)service.delete(i.id);}
    private void importChat() {
        ImportDialog dialog = new ImportDialog(this, service, groups, triggers, eventTypes);
        dialog.setVisible(true);
        refreshGroupFilter();
        if (!dialog.accepted()) return;

        try {
            int saved = service.importAndSave(dialog.parsed());
            search.setText("");
            status.setSelectedIndex(0);
            groupFilter.setSelectedItem("Все группы");
            refresh();
            String message = saved == 0
                    ? "Новых записей нет: такие ID проблем уже есть в журнале."
                    : "Добавлено записей: " + saved;
            JOptionPane.showMessageDialog(this, message, "Импорт завершён", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Ошибка импорта", JOptionPane.ERROR_MESSAGE);
        }
    }
    private void viewSource(){DowntimeIncident i=selected();if(i==null)return;JTextPane pane=new JTextPane();pane.setEditable(false);pane.setText(i.sourceMessage==null||i.sourceMessage.isBlank()?"Для этой записи исходное сообщение не указано.":i.sourceMessage);pane.setCaretPosition(0);
        javax.swing.text.StyledDocument doc=pane.getStyledDocument();javax.swing.text.Style style=pane.addStyle("trigger",null);javax.swing.text.StyleConstants.setBold(style,true);javax.swing.text.StyleConstants.setForeground(style,new Color(185,65,20));
        for(String word:i.matchedTriggers){String txt=pane.getText().toLowerCase(Locale.ROOT);int at=0;while((at=txt.indexOf(word.toLowerCase(Locale.ROOT),at))>=0){doc.setCharacterAttributes(at,word.length(),style,false);at+=word.length();}}
        JOptionPane.showMessageDialog(this,new JScrollPane(pane),"Исходное сообщение",JOptionPane.INFORMATION_MESSAGE);}
    private void editGroupTriggers(){GroupTriggerDialog dialog=new GroupTriggerDialog(this,groups,triggers,eventTypes,this::refreshGroupFilter);dialog.setVisible(true);}
    private void export(){
        JFileChooser chooser=new JFileChooser();
        javax.swing.filechooser.FileNameExtensionFilter csvFilter=new javax.swing.filechooser.FileNameExtensionFilter("CSV для Excel (*.csv)","csv");
        javax.swing.filechooser.FileNameExtensionFilter txtFilter=new javax.swing.filechooser.FileNameExtensionFilter("Текст (*.txt)","txt");
        javax.swing.filechooser.FileNameExtensionFilter jsonFilter=new javax.swing.filechooser.FileNameExtensionFilter("JSON (*.json)","json");
        chooser.addChoosableFileFilter(csvFilter);chooser.addChoosableFileFilter(txtFilter);chooser.addChoosableFileFilter(jsonFilter);chooser.setFileFilter(csvFilter);chooser.setSelectedFile(new File("report.csv"));
        if(chooser.showSaveDialog(this)!=JFileChooser.APPROVE_OPTION)return;
        File file=chooser.getSelectedFile();String name=file.getName().toLowerCase(Locale.ROOT);
        if(!name.contains(".")){String ext=chooser.getFileFilter() instanceof javax.swing.filechooser.FileNameExtensionFilter f?f.getExtensions()[0]:"csv";file=new File(file.getParentFile(),file.getName()+"."+ext);name=file.getName().toLowerCase(Locale.ROOT);}
        try{
            String content;
            if(name.endsWith(".json")) content=new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(shown);
            else if(name.endsWith(".txt")) content=shown.stream().map(i->i.startDateTime+" | "+(i.endDateTime==null?"":i.endDateTime)+" | "+i.durationText()+" | "+i.incidentType+" | "+i.objectName+" | "+i.employeeName+" "+i.employeePosition+" | "+i.cause).collect(Collectors.joining("\r\n"));
            else content=CsvReportExporter.toCsv(shown);
            Files.writeString(file.toPath(),content,StandardCharsets.UTF_8);
            JOptionPane.showMessageDialog(this,"Отчёт сохранён:\n"+file,"Экспорт завершён",JOptionPane.INFORMATION_MESSAGE);
        }catch(Exception ex){error(ex);}
    }
    private void warnSelect(){JOptionPane.showMessageDialog(this,"Выберите запись в таблице.");}
    private void error(Exception ex){JOptionPane.showMessageDialog(this,ex.getMessage(),"Ошибка",JOptionPane.ERROR_MESSAGE);}
    private void refreshGroupFilter(){Object selected=groupFilter.getSelectedItem();groupFilter.removeAllItems();groupFilter.addItem("Все группы");groups.all().forEach(groupFilter::addItem);groupFilter.setSelectedItem(selected);refresh();}
    @Override public void journalChanged(){SwingUtilities.invokeLater(this::refresh);}
    private void refresh() {
        ensureGroupFilterOptions();
        String query = search.getText().trim().toLowerCase(Locale.ROOT);
        StatusFilter statusFilter = (StatusFilter) status.getSelectedItem();
        String selectedGroup = (String) groupFilter.getSelectedItem();

        shown = service.all().stream()
                .filter(incident -> matchesStatus(incident, statusFilter))
                .filter(incident -> matchesGroup(incident, selectedGroup))
                .filter(incident -> matchesSearch(incident, query))
                .sorted(Comparator.comparing((DowntimeIncident item) -> item.startDateTime,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .collect(Collectors.toCollection(ArrayList::new));

        tableModel.fireTableDataChanged();
        updateStatistics();
    }

    private void ensureGroupFilterOptions() {
        if (groupFilter.getItemCount() > 0) return;
        groupFilter.addItem("Все группы");
        groups.all().forEach(groupFilter::addItem);
    }

    private boolean matchesStatus(DowntimeIncident incident, StatusFilter filter) {
        return filter == null || filter.statusId() == null || Objects.equals(filter.statusId(), incident.status);
    }

    private void refreshStatusOptions(){Object selected=status.getSelectedItem();String selectedId=selected instanceof StatusFilter filter?filter.statusId():null;status.removeAllItems();status.addItem(new StatusFilter(null,"Все"));for(var definition:statuses.all())status.addItem(new StatusFilter(definition.id,definition.label));for(int index=0;index<status.getItemCount();index++)if(Objects.equals(status.getItemAt(index).statusId(),selectedId)){status.setSelectedIndex(index);break;}if(status.getSelectedIndex()<0)status.setSelectedIndex(0);}

    private boolean matchesGroup(DowntimeIncident incident, String selectedGroup) {
        return selectedGroup == null || selectedGroup.equals("Все группы")
                || Objects.equals(selectedGroup, incident.objectGroup);
    }

    private boolean matchesSearch(DowntimeIncident incident, String query) {
        if (query.isBlank()) return true;
        String searchable = String.join(" ", Objects.toString(incident.objectName, ""),
                Objects.toString(incident.cause, ""), Objects.toString(incident.sourceMessage, ""));
        return searchable.toLowerCase(Locale.ROOT).contains(query);
    }

    private void updateStatistics() {
        JournalStatistics totals = service.statistics(shown);
        stats.setText("Записей: " + totals.totalIncidents()
                + "    Открытых: " + totals.openIncidents()
                + "    Простой всего: " + totals.downtimeMinutes() / 60 + " ч "
                + totals.downtimeMinutes() % 60 + " мин");
    }
    private class IncidentTableModel extends AbstractTableModel {private final String[] cols={"№","Начало","Окончание","Длительность","Группа / задача","ФИО и должность","Причина","Тип события","Статус"};public int getRowCount(){return shown.size();}public int getColumnCount(){return cols.length;}public String getColumnName(int c){return cols[c];}public Object getValueAt(int r,int c){DowntimeIncident i=shown.get(r);return switch(c){case 0->i.id;case 1->i.startDateTime==null?"":i.startDateTime.format(FORMAT);case 2->i.endDateTime==null?"":i.endDateTime.format(FORMAT);case 3->i.durationText();case 4->Objects.equals(i.objectGroup,i.objectName)?Objects.toString(i.objectGroup,""):Objects.toString(i.objectGroup,"")+" — "+Objects.toString(i.objectName,"");case 5->Objects.toString(i.employeeName,"")+" "+Objects.toString(i.employeePosition,"");case 6->i.cause;case 7->i.incidentType;case 8->i.status;default->"";};}}
    private record StatusFilter(String statusId,String label){@Override public String toString(){return label;}}
}
