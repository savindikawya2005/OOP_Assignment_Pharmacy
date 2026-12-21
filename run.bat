@echo off
if not exist build mkdir build

echo Compiling PharmaCare...
javac -d build -cp "lib\*" ^
    src\pharmacy\Main.java ^
    src\pharmacy\db\*.java ^
    src\pharmacy\exception\*.java ^
    src\pharmacy\model\*.java ^
    src\pharmacy\util\*.java ^
    src\pharmacy\service\*.java ^
    src\pharmacy\ui\*.java

if errorlevel 1 (
    echo Compilation failed.
    pause
    exit /b 1
)

echo Launching PharmaCare...
java -cp "build;lib\*" pharmacy.Main
