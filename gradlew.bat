@echo off
setlocal

rem Check for Java 17+
where java >nul 2>nul
if %ERRORLEVEL% neq 0 (
    echo Error: JAVA_HOME is not set and no 'java' command could be found.
    goto :eof
)

set CLASSPATH=%~dp0\gradle\wrapper\gradle-wrapper.jar

java -Dorg.gradle.appname="hermes-remote" -classpath "%CLASSPATH%" org.gradle.wrapper.GradleWrapperMain %*
