import win32com.client
import sys
import os

word = win32com.client.DispatchEx("Word.Application")
word.Visible = False
word.DisplayAlerts = 0

p = os.path.normpath("C:/Users/ADMIN/Downloads/DiTuVippro_BaoCao_LapTrinhMang_HoanThienCuoi.docx")
print("Opening:", p)
sys.stdout.flush()

try:
    doc = word.Documents.Open(p, False, True, False)
    print("Opened successfully!")
    print("Pages:", doc.ComputeStatistics(2))
    doc.Close(False)
except Exception as e:
    print("Exception:", e)
finally:
    word.Quit(0)
    print("Quit Word.")
