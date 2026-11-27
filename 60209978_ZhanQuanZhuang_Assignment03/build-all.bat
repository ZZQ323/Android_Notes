@echo off
REM Build all three BMI architecture variants
REM Run this script on Windows in PowerShell or CMD

echo ========================================
echo Building BMI-MVP
echo ========================================
cd BMI-MVP
call gradlew.bat clean assembleDebug
if %ERRORLEVEL% NEQ 0 (
    echo ERROR: BMI-MVP build failed
    exit /b 1
)
cd ..

echo.
echo ========================================
echo Building BMI-MVVM
echo ========================================
cd BMI-MVVM
call gradlew.bat clean assembleDebug
if %ERRORLEVEL% NEQ 0 (
    echo ERROR: BMI-MVVM build failed
    exit /b 1
)
cd ..

echo.
echo ========================================
echo Building BMI-MVI
echo ========================================
cd BMI-MVI
call gradlew.bat clean assembleDebug
if %ERRORLEVEL% NEQ 0 (
    echo ERROR: BMI-MVI build failed
    exit /b 1
)
cd ..

echo.
echo ========================================
echo All builds completed successfully!
echo ========================================
echo APK locations:
echo   BMI-MVP:  BMI-MVP\app\build\outputs\apk\debug\app-debug.apk
echo   BMI-MVVM: BMI-MVVM\app\build\outputs\apk\debug\app-debug.apk
echo   BMI-MVI:  BMI-MVI\app\build\outputs\apk\debug\app-debug.apk
