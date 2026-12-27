#!/usr/bin/env bash
# PlatinumBridge first proven build. Run in disposable checkout only.
# Base head b057fac4. No publish/hosting. Exact hash + log out.
set -euo pipefail
echo "HEAD $(git rev-parse HEAD)"
java -version
./gradlew --version
./gradlew clean build --stacktrace 2>&1 | tee build-proof.log
ls -lh build/libs/*.jar
sha256sum build/libs/*.jar | tee build-proof.sha256
echo "BUILD_PROOF_OK $(git rev-parse --short HEAD)"
