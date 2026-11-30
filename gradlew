#!/bin/sh

# Check for Java
if [ -z "$JAVA_HOME" ] && ! command -v java >/dev/null 2>&1; then
    echo "Error: JAVA_HOME is not set and no 'java' command could be found."
    exit 1
fi

CLASSPATH="$PWD/gradle/wrapper/gradle-wrapper.jar"

java -Dorg.gradle.appname="hermes-remote" -classpath "$CLASSPATH" org.gradle.wrapper.GradleWrapperMain "$@"

