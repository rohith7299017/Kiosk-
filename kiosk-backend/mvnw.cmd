@REM Maven Wrapper script for Windows
@echo off
setlocal

set "WRAPPER_JAR=%~dp0.mvn\wrapper\maven-wrapper.jar"

@REM Find java.exe
if defined JAVA_HOME (
    set "JAVA_EXE=%JAVA_HOME%\bin\java.exe"
) else (
    set "JAVA_EXE=java.exe"
)

"%JAVA_EXE%" -version >NUL 2>&1
if ERRORLEVEL 1 (
    echo ERROR: JAVA_HOME is not set and no 'java' command could be found in your PATH.
    exit /B 1
)

"%JAVA_EXE%" "-Dmaven.multiModuleProjectDirectory=%~dp0" -classpath "%WRAPPER_JAR%" org.apache.maven.wrapper.MavenWrapperMain %*

endlocal
