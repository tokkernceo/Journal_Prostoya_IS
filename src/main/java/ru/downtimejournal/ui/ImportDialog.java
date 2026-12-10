package ru.downtimejournal.ui;

import ru.downtimejournal.model.DowntimeIncident;
import ru.downtimejournal.service.EventTypeService;
import ru.downtimejournal.service.ObjectGroupService;
import ru.downtimejournal.service.TriggerService;
import javax.swing.*;
import java.awt.*;
import java.awt.datatransfer.DataFlavor;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

public class ImportDialog extends JDialog {
    private final JTextArea text=new JTextArea(18,70); private final JComboBox<String> mode=new JComboBox<>(new String[]{"Чат с датой/именем","Каждая строка — сообщение"});
    private final ru.downtimejournal.service.JournalService service;
    private final ObjectGroupService groups;
    private final TriggerService triggers;
    private final EventTypeService eventTypes;
    private List<DowntimeIncident> parsed=List.of(); private boolean accepted;
    public ImportDialog(Window owner,ru.downtimejournal.service.JournalService service,ObjectGroupService groups,TriggerService triggers,EventTypeService eventTypes){super(owner,"Импорт переписки",ModalityType.APPLICATION_MODAL);this.service=service;this.groups=groups;this.triggers=triggers;this.eventTypes=eventTypes;text.setLineWrap(true);text.setWrapStyleWord(true);text.setBorder(BorderFactory.createEmptyBorder(10,12,10,12));
        JButton paste=new JButton("Вставить из буфера"),open=new JButton("Открыть .txt"),analyze=new JButton("Распознать и сохранить"),cancel=new JButton("Отмена");
        paste.addActionListener(e->{try{text.replaceSelection((String)Toolkit.getDefaultToolkit().getSystemClipboard().getData(DataFlavor.stringFlavor));}catch(Exception ex){JOptionPane.showMessageDialog(this,"Не удалось прочитать буфер обмена.");}});
        open.addActionListener(e->{JFileChooser c=new JFileChooser();if(c.showOpenDialog(this)==JFileChooser.APPROVE_OPTION){try{text.setText(Files.readString(c.getSelectedFile().toPath(),StandardCharsets.UTF_8));}catch(Exception ex){JOptionPane.showMessageDialog(this,"Не удалось прочитать файл: "+ex.getMessage());}}});
        analyze.addActionListener(e->analyze());
        cancel.addActionListener(e->dispose());
        JPanel top=new JPanel(new FlowLayout(FlowLayout.LEFT,8,8));top.setBorder(BorderFactory.createEmptyBorder(4,8,4,8));top.add(paste);top.add(open);top.add(new JLabel("Формат:"));top.add(mode);
        JPanel bottom=new JPanel(new FlowLayout(FlowLayout.RIGHT,8,9));bottom.setBorder(BorderFactory.createMatteBorder(1,0,0,0,UiTheme.BORDER));bottom.add(analyze);bottom.add(cancel);
        setLayout(new BorderLayout(8,8));add(top,BorderLayout.NORTH);add(new JScrollPane(text),BorderLayout.CENTER);add(bottom,BorderLayout.SOUTH);pack();setLocationRelativeTo(owner);
    }
    private void analyze(){
        if(text.getText().isBlank()){JOptionPane.showMessageDialog(this,"Вставьте текст или откройте файл.");return;}
        var analysis=service.analyzeMessages(text.getText(),mode.getSelectedIndex()==1);
        parsed=analysis.recognized();
        if(!analysis.unmatched().isEmpty()){
            String sample=analysis.unmatched().get(0).text();
            String prompt=parsed.isEmpty()?"Не найдено ключевых слов для сообщения:\n\n":"Пропущено без совпадений: "+analysis.unmatched().size()+". Первое сообщение:\n\n";
            int choice=JOptionPane.showConfirmDialog(this,prompt+truncate(sample,300)+"\n\nДобавить правило распознавания?","Обучение правилам",JOptionPane.YES_NO_OPTION,JOptionPane.QUESTION_MESSAGE);
            if(choice==JOptionPane.YES_OPTION){
            TriggerTrainingDialog training=new TriggerTrainingDialog(this,sample,groups,triggers,eventTypes);
            training.setVisible(true);
                if(training.accepted()){analyze();return;}
            }
        }
        if(parsed.isEmpty()){JOptionPane.showMessageDialog(this,"Инциденты по триггерам не найдены.");return;}
        showPreview();
    }
    private static String truncate(String value,int limit){return value.length()<=limit?value:value.substring(0,limit)+"…";}
    private void showPreview(){
        if(parsed.isEmpty())return;
        String[] columns={"Время начала","Объект","Тип события","Триггеры","Сообщение"};Object[][] data=new Object[parsed.size()][5];
        for(int n=0;n<parsed.size();n++){DowntimeIncident i=parsed.get(n);data[n]=new Object[]{i.startDateTime,i.objectName,i.incidentType,String.join(", ",i.matchedTriggers),i.sourceMessage};}
        JTable table=new JTable(data,columns);table.setAutoResizeMode(JTable.AUTO_RESIZE_LAST_COLUMN);table.setRowHeight(30);table.setFillsViewportHeight(true);table.getTableHeader().setReorderingAllowed(false);
        if(JOptionPane.showConfirmDialog(this,new JScrollPane(table),"Найдено сообщений: "+parsed.size()+". Сохранить их в журнал?",JOptionPane.OK_CANCEL_OPTION)==JOptionPane.OK_OPTION){accepted=true;dispose();}
    }
    public boolean accepted(){return accepted;} public List<DowntimeIncident> parsed(){return parsed;}
}
