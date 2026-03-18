#!/bin/sh
# ----------------------------------------------------------------------------
# Maven Wrapper startup script, version 3.3.2
# ----------------------------------------------------------------------------

set -euf

MVNW_REPOURL="${MVNW_REPOURL:-https://repo.maven.apache.org/maven2}"
BASEDIR="$(cd "$(dirname "$0")" && pwd)"

WRAPPER_JAR="$BASEDIR/.mvn/wrapper/maven-wrapper.jar"
WRAPPER_PROPERTIES="$BASEDIR/.mvn/wrapper/maven-wrapper.properties"

if [ ! -f "$WRAPPER_JAR" ]; then
  mkdir -p "$BASEDIR/.mvn/wrapper"
  WRAPPER_JAR_URL="$MVNW_REPOURL/org/apache/maven/wrapper/maven-wrapper/3.3.2/maven-wrapper-3.3.2.jar"
  echo "Downloading Maven Wrapper jar to $WRAPPER_JAR"
  if command -v curl >/dev/null 2>&1; then
    curl -fsSL "$WRAPPER_JAR_URL" -o "$WRAPPER_JAR"
  elif command -v wget >/dev/null 2>&1; then
    wget -q "$WRAPPER_JAR_URL" -O "$WRAPPER_JAR"
  else
    echo "Neither curl nor wget found; cannot download Maven Wrapper jar."
    exit 1
  fi
fi

if [ -n "${JAVA_HOME:-}" ]; then
  JAVA_EXE="$JAVA_HOME/bin/java"
else
  JAVA_EXE="java"
fi

exec "$JAVA_EXE" -classpath "$WRAPPER_JAR" \
  -Dmaven.multiModuleProjectDirectory="$BASEDIR" \
  -Dmaven.wrapper.properties="$WRAPPER_PROPERTIES" \
  org.apache.maven.wrapper.MavenWrapperMain "$@"

