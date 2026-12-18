@echo off
title AI Interview Preparation System
cd /d "%~dp0"
echo Starting AI Interview Preparation System...
echo Enter the MySQL password for interview_app when asked.
echo Password characters will not appear while you type.
echo.
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0run.ps1"
echo.
echo If startup failed, copy the error above and share it in the chat.
pause
