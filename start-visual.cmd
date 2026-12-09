@echo off
setlocal
cd /d "%~dp0" || exit /b 1

if not defined JAVA_HOME (
    for /d %%J in ("%USERPROFILE%\.jdks\temurin-21*" "%USERPROFILE%\.jdks\openjdk-21*" "%ProgramFiles%\Eclipse Adoptium\jdk-21*") do (
        if not defined JAVA_HOME if exist "%%~fJ\bin\javac.exe" set "JAVA_HOME=%%~fJ"
    )
)
if defined JAVA_HOME (
    if not exist "%JAVA_HOME%\bin\javac.exe" goto missingJava
) else (
    where javac.exe >nul 2>nul || goto missingJava
)

set "SPACE_MAVEN="
if defined MAVEN_HOME if exist "%MAVEN_HOME%\bin\mvn.cmd" set "SPACE_MAVEN=%MAVEN_HOME%\bin\mvn.cmd"
for /f "delims=" %%M in ('where mvn.cmd 2^>nul') do if not defined SPACE_MAVEN set "SPACE_MAVEN=%%M"
if not defined SPACE_MAVEN (
    for /d %%I in ("%ProgramFiles%\JetBrains\IntelliJ IDEA*" "%LOCALAPPDATA%\Programs\IntelliJ IDEA*") do (
        if exist "%%~fI\plugins\maven-plugin\lib\maven3\bin\mvn.cmd" set "SPACE_MAVEN=%%~fI\plugins\maven-plugin\lib\maven3\bin\mvn.cmd"
    )
)
if not defined SPACE_MAVEN goto missingMaven

set "SPACE_SESSION=%CD%\target\visual-session"
if not exist "%SPACE_SESSION%\" mkdir "%SPACE_SESSION%" || goto failed
if not exist "%SPACE_SESSION%\csillagkoz.db" if exist "csillagkoz.db" (
    copy /y "csillagkoz.db" "%SPACE_SESSION%\csillagkoz.db" >nul || goto failed
)
call "%SPACE_MAVEN%" -f visual-pom.xml "-Djavafx.workingDirectory=%SPACE_SESSION%" %* compile javafx:run
if errorlevel 1 goto failed
exit /b 0

:missingJava
echo JDK 21 was not found. Set JAVA_HOME or add the JDK bin folder to PATH.
goto failed

:missingMaven
echo Maven was not found. Set MAVEN_HOME or add Maven to PATH. IntelliJ can also run visual-pom.xml.

:failed
pause
exit /b 1
