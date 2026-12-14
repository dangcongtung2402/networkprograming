import win32com.client
import sys
import os

print("Initializing Word...")
sys.stdout.flush()
word = win32com.client.DispatchEx("Word.Application")
word.Visible = False
word.DisplayAlerts = 0

doc_path = os.path.abspath("C:/Users/ADMIN/Downloads/DiTuVippro_BaoCao_LapTrinhMang_HoanThienCuoi.docx")
print("Opening doc:", doc_path)
sys.stdout.flush()

doc = word.Documents.Open(FileName=doc_path, ConfirmConversions=False, ReadOnly=True, AddToRecentFiles=False)
print("Doc opened! Computing pages...")
sys.stdout.flush()

pages = doc.ComputeStatistics(2)
print("Exact Page Count:", pages)
sys.stdout.flush()

doc.Close(False)
word.Quit(0)
print("All finished successfully!")
