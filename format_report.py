from pathlib import Path
from docx import Document
from docx.shared import Cm, Pt, RGBColor
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.enum.style import WD_STYLE_TYPE
from docx.oxml import OxmlElement
from docx.oxml.ns import qn

path = Path('Пояснительная_записка.docx')
doc = Document(path)
sec = doc.sections[0]
sec.page_width = Cm(21)
sec.page_height = Cm(29.7)
sec.left_margin = Cm(3)
sec.right_margin = Cm(1)
sec.top_margin = Cm(2)
sec.bottom_margin = Cm(2)
sec.header_distance = Cm(1.0)
sec.footer_distance = Cm(1.0)
sec.different_first_page_header_footer = True

def font(run, size=14, bold=False, italic=False, underline=False, name='Times New Roman'):
    run.font.name = name
    run.font.size = Pt(size)
    run.font.bold = bold
    run.font.italic = italic
    run.font.underline = underline
    run.font.color.rgb = RGBColor(0, 0, 0)
    rpr = run._element.get_or_add_rPr()
    rf = rpr.rFonts
    if rf is None:
        rf = OxmlElement('w:rFonts'); rpr.insert(0, rf)
    for key in ('ascii', 'hAnsi', 'cs', 'eastAsia'):
        rf.set(qn('w:' + key), name)

def set_style(name, size=14, align=WD_ALIGN_PARAGRAPH.JUSTIFY, first=Cm(1.25), before=0, after=0, line=1.5, bold=False):
    st = doc.styles[name]
    st.font.name = 'Times New Roman'; st.font.size = Pt(size); st.font.bold = bold; st.font.color.rgb = RGBColor(0,0,0)
    st._element.rPr.rFonts.set(qn('w:ascii'),'Times New Roman'); st._element.rPr.rFonts.set(qn('w:hAnsi'),'Times New Roman'); st._element.rPr.rFonts.set(qn('w:eastAsia'),'Times New Roman')
    pf=st.paragraph_format; pf.alignment=align; pf.first_line_indent=first; pf.left_indent=Cm(0); pf.right_indent=Cm(0); pf.space_before=Pt(before); pf.space_after=Pt(after); pf.line_spacing=line
    return st

def re_heading_level(text):
    import re
    m=re.match(r'^(\d+)(?:\.(\d+))?(?:\.(\d+))?\s',text)
    return sum(1 for x in m.groups() if x) if m else 0

set_style('Normal')
for n in ('Heading 1','Heading 2','Heading 3'):
    if n not in doc.styles:
        doc.styles.add_style(n, WD_STYLE_TYPE.PARAGRAPH)
    st=doc.styles[n]
    st.font.name='Times New Roman'; st.font.size=Pt(14); st.font.bold=False; st.font.italic=False; st.font.underline=False; st.font.color.rgb=RGBColor(0,0,0)
    st._element.rPr.rFonts.set(qn('w:ascii'),'Times New Roman'); st._element.rPr.rFonts.set(qn('w:hAnsi'),'Times New Roman'); st._element.rPr.rFonts.set(qn('w:eastAsia'),'Times New Roman')
    pf=st.paragraph_format; pf.left_indent=Cm(0); pf.right_indent=Cm(0); pf.first_line_indent=Cm(1.25); pf.line_spacing=1.5; pf.space_before=Pt(0); pf.space_after=Pt(0); pf.keep_with_next=True; pf.keep_together=True

toc_styles = {}
for n, left in [('TOC 1',0),('TOC 2',0.5),('TOC 3',1.0)]:
    try: st=doc.styles[n]
    except KeyError: st=doc.styles.add_style(n, WD_STYLE_TYPE.PARAGRAPH)
    st.base_style=doc.styles['Normal']; st.font.name='Times New Roman'; st.font.size=Pt(14); st.font.bold=False; st.font.color.rgb=RGBColor(0,0,0)
    st._element.rPr.rFonts.set(qn('w:ascii'),'Times New Roman'); st._element.rPr.rFonts.set(qn('w:hAnsi'),'Times New Roman'); st._element.rPr.rFonts.set(qn('w:eastAsia'),'Times New Roman')
    pf=st.paragraph_format; pf.alignment=WD_ALIGN_PARAGRAPH.LEFT; pf.first_line_indent=Cm(0); pf.left_indent=Cm(left); pf.space_before=Pt(0); pf.space_after=Pt(0); pf.line_spacing=1.5

main_titles = {'1 ПОСТАНОВКА ЗАДАЧИ':'1 Постановка задачи','2 ТЕОРЕТИЧЕСКАЯ ЧАСТЬ':'2 Теоретическая часть','3 ПРАКТИЧЕСКАЯ ЧАСТЬ':'3 Практическая часть'}
center_titles={'СОДЕРЖАНИЕ':'Содержание','ВВЕДЕНИЕ':'Введение','ЗАКЛЮЧЕНИЕ':'Заключение','СПИСОК ЛИТЕРАТУРЫ':'Список литературы'}
paras=list(doc.paragraphs)
toc_index=next((i for i,p in enumerate(paras) if p.text.strip()=='Содержание'),len(paras))
for index,p in enumerate(paras):
    txt=p.text.strip()
    if txt in main_titles: p.text=main_titles[txt]
    elif txt in center_titles: p.text=center_titles[txt]
    if 'приложение Д' in p.text: p.text=p.text.replace('приложение Д','приложение Е')
    if 'Приложение Д' in p.text: p.text=p.text.replace('Приложение Д','Приложение Е')
    if txt.startswith(('Таблица ','Рисунок ')): p.text=p.text.replace(' — ',' – ')

    if p.style.name == 'Normal':
        p.paragraph_format.alignment=WD_ALIGN_PARAGRAPH.JUSTIFY
        p.paragraph_format.first_line_indent=Cm(1.25)
        p.paragraph_format.left_indent=Cm(0); p.paragraph_format.right_indent=Cm(0)
        p.paragraph_format.space_before=Pt(0); p.paragraph_format.space_after=Pt(0); p.paragraph_format.line_spacing=1.5
        if index < toc_index:
            p.paragraph_format.first_line_indent=Cm(0)
            if txt.startswith(('[ПОЛНОЕ НАЗВАНИЕ','[ФАКУЛЬТЕТ','[КАФЕДРА]','ПОЯСНИТЕЛЬНАЯ ЗАПИСКА','к курсовому проекту','Журнал учёта','[Город]')):
                p.paragraph_format.alignment=WD_ALIGN_PARAGRAPH.CENTER
            elif txt.startswith(('Шифр:','Выполнил:','[Фамилия Имя','Руководитель:')):
                p.paragraph_format.alignment=WD_ALIGN_PARAGRAPH.RIGHT
        elif txt.startswith('Таблица '):
            p.paragraph_format.alignment=WD_ALIGN_PARAGRAPH.LEFT; p.paragraph_format.first_line_indent=Cm(0)
        elif txt.startswith('Рисунок '):
            p.paragraph_format.alignment=WD_ALIGN_PARAGRAPH.CENTER; p.paragraph_format.first_line_indent=Cm(0)
    elif p.style.name.startswith('Heading'):
        pf=p.paragraph_format; pf.keep_with_next=True; pf.keep_together=True; pf.page_break_before=False
        pf.left_indent=Cm(0); pf.right_indent=Cm(0); pf.first_line_indent=Cm(1.25); pf.line_spacing=1.5; pf.space_before=Pt(0); pf.space_after=Pt(0)
        if p.text in ('Содержание','Введение'):
            pf.alignment=WD_ALIGN_PARAGRAPH.CENTER; pf.first_line_indent=Cm(0); pf.page_break_before=False; pf.space_after=Pt(24)
        elif p.text in ('Заключение','Список литературы'):
            pf.alignment=WD_ALIGN_PARAGRAPH.CENTER; pf.first_line_indent=Cm(0); pf.page_break_before=True; pf.space_after=Pt(24)
        elif p.text in ('1 Постановка задачи','2 Теоретическая часть','3 Практическая часть'):
            pf.alignment=WD_ALIGN_PARAGRAPH.LEFT; pf.page_break_before=True; pf.space_after=Pt(24)
        elif p.text.startswith('ПРИЛОЖЕНИЕ '):
            pf.alignment=WD_ALIGN_PARAGRAPH.CENTER; pf.first_line_indent=Cm(0); pf.page_break_before=False; pf.space_after=Pt(0)
        elif p.text.startswith('Таблица ') or p.text.startswith('Рисунок '):
            pf.first_line_indent=Cm(0); pf.space_before=Pt(0); pf.space_after=Pt(0)
            pf.alignment=WD_ALIGN_PARAGRAPH.LEFT if p.text.startswith('Таблица ') else WD_ALIGN_PARAGRAPH.CENTER
        elif re_heading_level(p.text) == 1:
            pf.alignment=WD_ALIGN_PARAGRAPH.LEFT; pf.space_after=Pt(24)
        elif re_heading_level(p.text) == 2:
            pf.alignment=WD_ALIGN_PARAGRAPH.LEFT; pf.space_after=Pt(24)
        else:
            pf.alignment=WD_ALIGN_PARAGRAPH.LEFT
        pPr=p._p.get_or_add_pPr()
        if pPr.find(qn('w:suppressAutoHyphens')) is None: pPr.append(OxmlElement('w:suppressAutoHyphens'))
    else:
        p.paragraph_format.line_spacing=1.5
        p.paragraph_format.space_before=Pt(0); p.paragraph_format.space_after=Pt(0)

    for run in p.runs:
        size = 14
        font(run,size=size,bold=False,italic=False,underline=False)

# Every body chapter begins on a new page. Introductory and unnumbered sections are centered.
def remove_numpr(p):
    pPr=p._p.get_or_add_pPr(); n=pPr.find(qn('w:numPr'))
    if n is not None: pPr.remove(n)

for p in doc.paragraphs:
    if p.style.name == 'List Number':
        original=p.text
        p.style=doc.styles['Normal']; remove_numpr(p); p.paragraph_format.first_line_indent=Cm(1.25); p.paragraph_format.alignment=WD_ALIGN_PARAGRAPH.JUSTIFY
        p.text='-\u00a0'+original
        for r in p.runs: font(r)

paragraphs=list(doc.paragraphs)
for index,p in enumerate(paragraphs):
    if p.style.name.startswith('Heading') and index+1<len(paragraphs) and paragraphs[index+1].style.name.startswith('Heading'):
        p.paragraph_format.space_after=Pt(0)

# Place page number in the top-center header; the distinct first-page header remains empty.
header=sec.header
hp=header.paragraphs[0]
for r in list(hp.runs): r._element.getparent().remove(r._element)
hp.alignment=WD_ALIGN_PARAGRAPH.CENTER; hp.paragraph_format.first_line_indent=Cm(0); hp.paragraph_format.space_before=Pt(0); hp.paragraph_format.space_after=Pt(0)
r=hp.add_run(); font(r)
begin=OxmlElement('w:fldChar'); begin.set(qn('w:fldCharType'),'begin')
instr=OxmlElement('w:instrText'); instr.set(qn('xml:space'),'preserve'); instr.text=' PAGE '
sep=OxmlElement('w:fldChar'); sep.set(qn('w:fldCharType'),'separate')
txt=OxmlElement('w:t'); txt.text='2'
end=OxmlElement('w:fldChar'); end.set(qn('w:fldCharType'),'end')
r._r.extend([begin,instr,sep,txt,end])
for p in sec.footer.paragraphs:
    for r in list(p.runs): r._element.getparent().remove(r._element)

# Table text is set to the same primary font and spacing; captions follow the diploma's caption alignment.
for table in doc.tables:
    table.alignment=1
    for row in table.rows:
        trPr=row._tr.get_or_add_trPr()
        cant=OxmlElement('w:cantSplit'); trPr.append(cant)
        for cell in row.cells:
            tcPr=cell._tc.get_or_add_tcPr()
            for shd in list(tcPr.findall(qn('w:shd'))): tcPr.remove(shd)
            for p in cell.paragraphs:
                p.paragraph_format.alignment=WD_ALIGN_PARAGRAPH.LEFT
                p.paragraph_format.first_line_indent=Cm(0); p.paragraph_format.left_indent=Cm(0); p.paragraph_format.right_indent=Cm(0)
                p.paragraph_format.space_before=Pt(0); p.paragraph_format.space_after=Pt(0); p.paragraph_format.line_spacing=1.5
                for r in p.runs: font(r,14,bold=False)
    if table.rows: 
        trPr=table.rows[0]._tr.get_or_add_trPr(); repeat=OxmlElement('w:tblHeader'); repeat.set(qn('w:val'),'true'); trPr.append(repeat)

# Remove empty spacer paragraphs immediately after tables; spacing is controlled by paragraph styles.
body=doc._element.body
for child in list(body):
    if child.tag != qn('w:p'): continue
    para_text=''.join((t.text or '') for t in child.iter(qn('w:t'))).strip()
    if para_text: continue
    prev=child.getprevious()
    if prev is not None and prev.tag == qn('w:tbl'):
        body.remove(child)

# Format appendices with the required label, status, and title lines.
appendix_sequence=[
 ('ПРИЛОЖЕНИЕ А','Приложение А','(обязательное)','Диаграмма классов'),
 ('ПРИЛОЖЕНИЕ Б','Приложение Б','(обязательное)','Блок-схемы алгоритмов'),
 ('ПРИЛОЖЕНИЕ В','Приложение В','(обязательное)','Листинг программы'),
 ('ПРИЛОЖЕНИЕ Г','Приложение Г','(обязательное)','Материалы тестирования'),
 ('ПРИЛОЖЕНИЕ Д','Приложение Е','(рекомендуемое)','Экранные формы')]
def insert_after(paragraph, text):
    el=OxmlElement('w:p'); paragraph._p.addnext(el)
    from docx.text.paragraph import Paragraph
    p=Paragraph(el, paragraph._parent); p.style=doc.styles['Normal']; p.alignment=WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.first_line_indent=Cm(0); p.paragraph_format.line_spacing=1.5; p.paragraph_format.space_before=Pt(0); p.paragraph_format.space_after=Pt(0)
    rr=p.add_run(text); font(rr,14)
    return p
appendix_heads=[p for p in list(doc.paragraphs) if p.text.strip().startswith('ПРИЛОЖЕНИЕ ')]
for index,p in enumerate(appendix_heads):
    if index < len(appendix_sequence):
        old,new,status,title=appendix_sequence[index]
        p.text=new
        p.alignment=WD_ALIGN_PARAGRAPH.CENTER; p.paragraph_format.first_line_indent=Cm(0); p.paragraph_format.space_after=Pt(0); p.paragraph_format.page_break_before=False
        for r in p.runs: font(r,14)
        q=insert_after(p,status); insert_after(q,title)

# Add the recommended screen-form appendix, if it is not already present.
if not any('Экранные формы' in p.text for p in doc.paragraphs):
    p=doc.add_paragraph(style='Heading 1'); p.add_run('Приложение Д'); p.paragraph_format.page_break_before=True; p.alignment=WD_ALIGN_PARAGRAPH.CENTER; p.paragraph_format.first_line_indent=Cm(0)
    q=insert_after(p,'(рекомендуемое)'); insert_after(q,'Экранные формы')
    doc.add_paragraph('В приложение включаются снимки актуального интерфейса: главное окно журнала, импорт с предпросмотром, управление группами и триггерами, форма записи и результат экспорта. Все изображения должны быть получены из финальной версии и не содержать служебных данных.',style='Normal')

# Tell Word to refresh table-of-contents and page fields on open.
settings=doc.settings._element; upd=OxmlElement('w:updateFields'); upd.set(qn('w:val'),'true'); settings.append(upd)
doc.save(path)

print('Applied SТО formatting to',path)
