#!/usr/bin/env bash
set -u

BRANCHES="master feature/standalone-core"
ROOT="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
LOG_FILE="$ROOT/.platinum-build.log"
JAR_NAME="PlatinumBridge-0.1.0-test.jar"
DOWNLOADS="$HOME/storage/downloads"

cd "$ROOT" || exit 1

echo ""
echo " PlatinumBridge | Clean Build"
echo " ----------------------------"

CURRENT_BRANCH="$(git branch --show-current 2>/dev/null || true)"
if [[ " $BRANCHES " != *" $CURRENT_BRANCH "* ]]; then
    echo "[STOP] Switch to master or feature/standalone-core first (currently: ${CURRENT_BRANCH:-detached HEAD})."
    exit 1
fi

echo "[1/4] Updating source..."
if ! git pull --ff-only origin "$CURRENT_BRANCH" > "$LOG_FILE" 2>&1; then
    echo "[FAILED] Git update. Details:"
    tail -n 25 "$LOG_FILE"
    exit 1
fi

echo "[2/4] Building and running tests..."
if ! bash ./gradlew --no-daemon clean build --console=plain >> "$LOG_FILE" 2>&1; then
    echo "[FAILED] Build or tests. Last log lines:"
    tail -n 45 "$LOG_FILE"
    echo ""
    echo "Full log: $LOG_FILE"
    exit 1
fi

if [[ ! -s "$ROOT/build/libs/$JAR_NAME" ]]; then
    echo "[FAILED] Expected JAR was not produced: build/libs/$JAR_NAME"
    echo "Full log: $LOG_FILE"
    exit 1
fi

echo "[3/4] Checking Android Downloads..."
if [[ ! -d "$DOWNLOADS" ]]; then
    echo "[STOP] Android storage is not set up yet."
    echo "Run: termux-setup-storage"
    echo "Allow access, then run ./build.sh again."
    exit 1
fi

echo "[4/4] Copying test JAR..."
if ! cp -f "$ROOT/build/libs/$JAR_NAME" "$DOWNLOADS/$JAR_NAME"; then
    echo "[FAILED] Could not copy the JAR to Downloads."
    exit 1
fi

if [[ ! -s "$DOWNLOADS/$JAR_NAME" ]]; then
    echo "[FAILED] JAR copy could not be verified."
    exit 1
fi

WARNINGS="$(grep -c 'warning:' "$LOG_FILE" 2>/dev/null || true)"
SIZE="$(du -h "$DOWNLOADS/$JAR_NAME" | cut -f1)"

echo ""
echo " BUILD SUCCESSFUL"
echo " Tests: passed"
echo " JAR:   Downloads/$JAR_NAME ($SIZE)"
echo " Warnings: $WARNINGS (details in .platinum-build.log)"
echo ""
