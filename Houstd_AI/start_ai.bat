@echo off
echo ==============================================
echo Installing requirements...
python -m pip install -r requirements.txt
echo ==============================================
echo Starting Python AI Server...
python -m uvicorn main:app --reload --port 5000
pause
