import os
import win32com.client

word = None
try:
    word = win32com.client.DispatchEx("Word.Application")
    word.Visible = False
    word.DisplayAlerts = 0
    doc_path = os.path.abspath("C:/Users/ADMIN/Downloads/DiTuVippro_BaoCao_LapTrinhMang_HoanThienCuoi.docx")
    print("Opening doc:", doc_path)
    doc = word.Documents.Open(doc_path, ReadOnly=True)
    pages = doc.ComputeStatistics(2) # wdStatisticPages
    print("Computed Statistics Pages:", pages)
    doc.Close(False)
except Exception as e:
    print("Error:", e)
finally:
    if word:
        word.Quit(0)
