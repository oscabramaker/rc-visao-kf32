@echo off
cd /d "%~dp0"
powershell.exe -NoProfile -ExecutionPolicy Bypass -Command "Add-Type -AssemblyName System.Windows.Forms; $d=New-Object System.Windows.Forms.OpenFileDialog; $d.Filter='Video+ Car 1.1.6 (*.apk)|*.apk'; if($d.ShowDialog() -eq 'OK'){ & './gerar.ps1' $d.FileName }"
pause
