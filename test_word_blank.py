import win32com.client
import sys

print("Initializing Word...")
sys.stdout.flush()
word = win32com.client.DispatchEx("Word.Application")
print("Word version:", word.Version)
word.Visible = False
word.DisplayAlerts = 0
sys.stdout.flush()

doc = word.Documents.Add()
print("Created blank doc, pages:", doc.ComputeStatistics(2))
doc.Close(False)
word.Quit(0)
print("Done!")
