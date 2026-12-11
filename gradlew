#!/bin/sh
# Uses the Gradle wrapper jar when present, otherwise falls back to a Gradle on PATH
# (the CI installs Gradle 8.9 via gradle/actions/setup-gradle@v4).
DIR="$(cd "$(dirname "$0")" && pwd)"
if [ -f "$DIR/gradle/wrapper/gradle-wrapper.jar" ]; then
  exec java -classpath "$DIR/gradle/wrapper/gradle-wrapper.jar" org.gradle.wrapper.GradleWrapperMain "$@"
else
  exec gradle "$@"
fi
