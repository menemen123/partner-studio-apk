"""Run after baksmali on V8 runtime.dex and on the compiled NFC module."""
from pathlib import Path
import sys, shutil
base, module = map(Path,sys.argv[1:])
folder = Path('com/partnerstudio/runtime')
sales = base / folder / 'SalesActivity.smali'
data = sales.read_text()
needle = '    invoke-virtual {v0, v1}, Landroid/widget/Spinner;->setOnItemSelectedListener(Landroid/widget/AdapterView$OnItemSelectedListener;)V\n\n    move-object v13, v0'
assert data.count(needle)==1 and 'NfcCheck;->attach' not in data
files=list((module/folder).glob('NfcCheck*.smali'))
assert files
for f in files: shutil.copy2(f,base/folder/f.name)
sales.write_text(data.replace(needle,needle+'''

    iget-object v1, v14, Lcom/partnerstudio/runtime/SalesActivity;->page:Landroid/widget/LinearLayout;
    move-object/from16 v2, v17
    invoke-static {v14, v1, v2}, Lcom/partnerstudio/runtime/NfcCheck;->attach(Landroid/app/Activity;Landroid/widget/LinearLayout;Landroid/widget/EditText;)V'''))
