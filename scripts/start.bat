@echo off
setlocal
rem MultiClicker - run from source (requires JDK 17+)
rem First run compiles src\MultiClicker.java into out\, then launches the app.

cd /d "%~dp0.."

if exist out\MultiClicker.class goto run
where /q javac
if errorlevel 1 goto nojava

if not exist out mkdir out
javac -encoding UTF-8 -cp "lib\jnativehook.jar" -d out src\MultiClicker.java 2>build-log.txt
if errorlevel 1 goto buildfail
del build-log.txt >nul 2>nul

:run
start "" javaw -cp "lib\jnativehook.jar;out" MultiClicker
exit /b 0

:buildfail
powershell -NoProfile -Command "Add-Type -AssemblyName PresentationFramework; [System.Windows.MessageBox]::Show('Build failed. Please send build-log.txt to me.','Launcher error')" >nul 2>nul
exit /b 1

:nojava
powershell -NoProfile -Command "Add-Type -AssemblyName PresentationFramework; [System.Windows.MessageBox]::Show('JDK 17+ not found. Please install JDK or tell me.','Launcher error')" >nul 2>nul
exit /b 1
