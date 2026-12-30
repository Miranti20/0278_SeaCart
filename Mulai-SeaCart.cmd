@echo off
setlocal
title SeaCart 1.2 - MySQL 8.0 dan HTTPS
cd /d "%~dp0backend"
where node.exe >nul 2>&1
if errorlevel 1 (
 echo Pasang Node.js 22 atau 24 LTS, kemudian buka lagi file ini.
 pause
 exit /b 1
)
node -e "process.exit(Number(process.versions.node.split('.')[0])>=22?0:1)"
if errorlevel 1 (
 echo Gunakan Node.js 22 atau lebih baru.
 pause
 exit /b 1
)
if not exist "node_modules\.package-lock.json" (
 echo Menyiapkan dependensi untuk pertama kali. Internet diperlukan.
 call npm.cmd ci --no-audit --no-fund
 if errorlevel 1 (
  echo Unduhan gagal. Periksa internet dan coba lagi.
  pause
  exit /b 1
 )
)
node src\studio.js
if errorlevel 1 pause
