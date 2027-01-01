@echo off
cd /d "%~dp0"
title KnowledgeHub - Web Exam
echo http://127.0.0.1:8081/?lang=zh
echo Demo accounts are listed in README.md
java -jar target\knowledge-community-1.0.0.jar --spring.profiles.active=demo --server.address=127.0.0.1 --server.port=8081
if errorlevel 1 pause
