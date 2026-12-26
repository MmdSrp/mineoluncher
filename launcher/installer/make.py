#!/usr/bin/env python3
"""Build MineoLauncher-Setup.exe with native makensis (no Wine needed).

Run `npx electron-builder --win dir` first, then `python3 installer/make.py`.
"""
import json, os, shutil, subprocess
from PIL import Image

root = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
app = os.path.join(root, 'dist', 'win-unpacked')
out = os.path.join(root, 'dist')
version = json.load(open(os.path.join(root, 'package.json')))['version']
ico = os.path.join(out, 'icon.ico')
Image.open(os.path.join(root, 'build', 'icon.png')).save(ico, sizes=[(s, s) for s in (16, 32, 48, 64, 128, 256)])

keep = {'en-US.pak', 'fa.pak'}
files, dirs = [], set()
for base, _, names in os.walk(app):
    rel = os.path.relpath(base, app)
    for n in sorted(names):
        if rel == 'locales' and n not in keep:
            continue
        files.append(os.path.normpath(os.path.join(rel, n)))
        if rel != '.':
            dirs.add(rel)

win = lambda p: p.replace('/', '\\')
add, remove = [], []
for f in files:
    d = os.path.dirname(f)
    add.append('  SetOutPath "$INSTDIR%s"\n  File "%s"' % ('\\' + win(d) if d else '', os.path.join(app, f)))
    remove.append('  Delete "$INSTDIR\\%s"' % win(f))
for d in sorted(dirs, key=len, reverse=True):
    remove.append('  RMDir "$INSTDIR\\%s"' % win(d))

key = r'Software\Microsoft\Windows\CurrentVersion\Uninstall\MineoLauncher'
script = f'''Unicode true
SetCompressor /SOLID lzma
Name "Mineo Launcher"
OutFile "{out}/MineoLauncher-Setup.exe"
RequestExecutionLevel user
InstallDir "$LOCALAPPDATA\\Programs\\Mineo Launcher"
!include "MUI2.nsh"
!include "nsDialogs.nsh"
!include "LogicLib.nsh"
!define MUI_ICON "{ico}"
!define MUI_UNICON "{ico}"
!define MUI_ABORTWARNING
!define MUI_FINISHPAGE_RUN "$INSTDIR\\Mineo Launcher.exe"
Var Installed
Var RadioUpdate
Var RadioRemove
!define MUI_PAGE_CUSTOMFUNCTION_PRE SkipIfInstalled
!insertmacro MUI_PAGE_WELCOME
Page custom MaintenancePage MaintenanceLeave
!define MUI_PAGE_CUSTOMFUNCTION_PRE SkipIfInstalled
!insertmacro MUI_PAGE_DIRECTORY
!insertmacro MUI_PAGE_INSTFILES
!insertmacro MUI_PAGE_FINISH
!insertmacro MUI_UNPAGE_CONFIRM
!insertmacro MUI_UNPAGE_INSTFILES
!insertmacro MUI_LANGUAGE "English"
!insertmacro MUI_LANGUAGE "Farsi"

LangString TITLE ${{LANG_ENGLISH}} "Mineo Launcher is already installed"
LangString TITLE ${{LANG_FARSI}} "Mineo Launcher از قبل نصب است"
LangString UPDATE ${{LANG_ENGLISH}} "Update to version {version}"
LangString UPDATE ${{LANG_FARSI}} "آپدیت به نسخه {version}"
LangString REPAIR ${{LANG_ENGLISH}} "Repair (reinstall version {version})"
LangString REPAIR ${{LANG_FARSI}} "تعمیر (نصب دوباره نسخه {version})"
LangString REMOVE ${{LANG_ENGLISH}} "Uninstall"
LangString REMOVE ${{LANG_FARSI}} "حذف برنامه"
LangString CLOSEAPP ${{LANG_ENGLISH}} "Close Mineo Launcher, then press Retry."
LangString CLOSEAPP ${{LANG_FARSI}} "اول Mineo Launcher را ببند، بعد Retry را بزن."

Function .onInit
  !insertmacro MUI_LANGDLL_DISPLAY
  ReadRegStr $Installed HKCU "{key}" "DisplayVersion"
  ReadRegStr $0 HKCU "{key}" "InstallLocation"
  ${{If}} $0 != ""
    StrCpy $INSTDIR $0
  ${{EndIf}}
FunctionEnd

Function SkipIfInstalled
  ${{If}} $Installed != ""
    Abort
  ${{EndIf}}
FunctionEnd

Function MaintenancePage
  ${{If}} $Installed == ""
    Abort
  ${{EndIf}}
  !insertmacro MUI_HEADER_TEXT "$(TITLE)" "$Installed"
  nsDialogs::Create 1018
  Pop $0
  ${{If}} $Installed == "{version}"
    ${{NSD_CreateRadioButton}} 0 20u 100% 14u "$(REPAIR)"
  ${{Else}}
    ${{NSD_CreateRadioButton}} 0 20u 100% 14u "$(UPDATE)"
  ${{EndIf}}
  Pop $RadioUpdate
  ${{NSD_CreateRadioButton}} 0 42u 100% 14u "$(REMOVE)"
  Pop $RadioRemove
  ${{NSD_Check}} $RadioUpdate
  nsDialogs::Show
FunctionEnd

Function MaintenanceLeave
  ${{NSD_GetState}} $RadioRemove $0
  ${{If}} $0 == ${{BST_CHECKED}}
    Exec '"$INSTDIR\\Uninstall.exe"'
    Quit
  ${{EndIf}}
FunctionEnd

; Windows locks a running program; wait until it is closed.
Function WaitForClose
  retry:
  ${{IfNot}} ${{FileExists}} "$INSTDIR\\Mineo Launcher.exe"
    Return
  ${{EndIf}}
  ClearErrors
  FileOpen $0 "$INSTDIR\\Mineo Launcher.exe" a
  ${{If}} ${{Errors}}
    MessageBox MB_RETRYCANCEL|MB_ICONEXCLAMATION "$(CLOSEAPP)" /SD IDCANCEL IDRETRY retry
    Abort
  ${{EndIf}}
  FileClose $0
FunctionEnd

Section
  Call WaitForClose
{chr(10).join(add)}
  SetOutPath "$INSTDIR"
  WriteUninstaller "$INSTDIR\\Uninstall.exe"
  CreateShortcut "$DESKTOP\\Mineo Launcher.lnk" "$INSTDIR\\Mineo Launcher.exe"
  CreateShortcut "$SMPROGRAMS\\Mineo Launcher.lnk" "$INSTDIR\\Mineo Launcher.exe"
  WriteRegStr HKCU "{key}" "DisplayName" "Mineo Launcher"
  WriteRegStr HKCU "{key}" "DisplayVersion" "{version}"
  WriteRegStr HKCU "{key}" "InstallLocation" "$INSTDIR"
  WriteRegStr HKCU "{key}" "DisplayIcon" "$INSTDIR\\Mineo Launcher.exe"
  WriteRegStr HKCU "{key}" "UninstallString" '"$INSTDIR\\Uninstall.exe"'
SectionEnd

Section "Uninstall"
{chr(10).join(remove)}
  Delete "$INSTDIR\\Uninstall.exe"
  RMDir "$INSTDIR"
  Delete "$DESKTOP\\Mineo Launcher.lnk"
  Delete "$SMPROGRAMS\\Mineo Launcher.lnk"
  DeleteRegKey HKCU "{key}"
SectionEnd
'''
nsi = os.path.join(out, 'installer.nsi')
open(nsi, 'w', encoding='utf-8').write(script)
makensis = shutil.which('makensis') or r'C:\Program Files (x86)\NSIS\makensis.exe'
subprocess.run([makensis, '-V2', '-INPUTCHARSET', 'UTF8', nsi], check=True)
