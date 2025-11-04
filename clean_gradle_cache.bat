@echo off
echo Cleaning Gradle caches...
echo.

echo Deleting project .gradle directory...
if exist ".gradle" (
    rmdir /s /q ".gradle"
    echo Project .gradle directory deleted.
) else (
    echo Project .gradle directory not found.
)

echo.
echo Deleting user .gradle directory...
if exist "%USERPROFILE%\.gradle" (
    echo WARNING: This will delete ALL Gradle caches for ALL projects!
    echo Press Ctrl+C to cancel, or any other key to continue...
    pause > nul
    rmdir /s /q "%USERPROFILE%\.gradle"
    echo User .gradle directory deleted.
) else (
    echo User .gradle directory not found.
)

echo.
echo Gradle caches cleaned successfully!
echo Please restart Android Studio and sync your project.
pause
