#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
JAVA_HOME=/usr/lib/jvm/java-25-openjdk-arm64
export JAVA_HOME
export PATH="$JAVA_HOME/bin:$PATH"
export ANDROID_HOME=/data/local/tmp/eta/android-sdk
export ANDROID_SDK_ROOT="$ANDROID_HOME"
export GRADLE_USER_HOME=/data/local/tmp/eta/buildenv/gradle-home
# Build unsigned. The dedicated signing key stays on the owner’s PC.
unset ETA_RELEASE_STORE_FILE ETA_RELEASE_STORE_PASSWORD ETA_RELEASE_KEY_ALIAS ETA_RELEASE_KEY_PASSWORD
exec /data/local/tmp/eta/buildenv/gradle-9.9.3/bin/gradle :app:assembleRelease --no-daemon --no-configuration-cache --stacktrace
