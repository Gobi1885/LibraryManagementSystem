#!/usr/bin/env sh
# Starts the Wyntrix Library web server and opens it in the default browser.
# Java comes from ./jre (packaged build), JAVA_HOME, or PATH.
set -eu

cd "$(dirname "$0")"

find_jar() {
    for candidate in app/*.jar target/*.jar ./*.jar; do
        if [ -f "$candidate" ]; then
            printf '%s\n' "$candidate"
            return 0
        fi
    done
    return 1
}

if ! JAR=$(find_jar); then
    echo "No application jar found in this folder."
    echo "Build it first with: ./mvnw package"
    exit 1
fi

JAVA_BIN=""
# Unzipping on some systems drops the executable bit from the bundled runtime,
# so put it back before deciding the bundled runtime is unusable.
if [ -f "jre/bin/java" ] && [ ! -x "jre/bin/java" ]; then
    chmod +x "jre/bin/java" 2>/dev/null || true
fi
if [ -x "jre/bin/java" ]; then
    JAVA_BIN="jre/bin/java"
elif [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/java" ]; then
    JAVA_BIN="$JAVA_HOME/bin/java"
elif command -v java >/dev/null 2>&1; then
    JAVA_BIN="java"
else
    echo "Java 17 or newer is required and none was found."
    echo "Install a JRE, or use the download that ships its own runtime."
    exit 1
fi

mkdir -p data

LIBRARY_PORT=${LIBRARY_PORT:-8080}
SCHEME="http"
if [ -n "${LIBRARY_SSL_KEYSTORE:-}" ]; then SCHEME="https"; fi
URL="$SCHEME://localhost:$LIBRARY_PORT"

# Open the browser a few seconds later, once Spring has had time to start.
(
    sleep 5
    if command -v xdg-open >/dev/null 2>&1; then xdg-open "$URL" >/dev/null 2>&1 || true
    elif command -v open >/dev/null 2>&1; then open "$URL" >/dev/null 2>&1 || true
    fi
) &

echo "Starting Wyntrix Library at $URL"
echo "Keep this window open while you use the app. Press Ctrl+C to stop the server."

exec "$JAVA_BIN" ${JAVA_OPTS:-} -jar "$JAR"
