#!/usr/bin/env bash
# Userland Android toolchain setup for macOS — no sudo, no Homebrew, no Android Studio.
# Mirrors scripts/setup-android-toolchain.sh (WSL2) but for Darwin. Idempotent.
#
#   SDK      -> ~/Library/Android/sdk   (the macOS convention; see PLAN.md §6)
#   JDK      -> uses an already-installed JDK 17+ found via /usr/libexec/java_home
#   Gradle   -> not installed globally; the project uses ./gradlew (wrapper)
#
# Success marker: prints TOOLCHAIN_SETUP_DONE on the last line.
set -euo pipefail

SDK_ROOT="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
CLT_VERSION="11076708"   # cmdline-tools 12.0 (2024); fine for platform 35 / build-tools 35
PLATFORM="platforms;android-35"
BUILD_TOOLS="build-tools;35.0.0"

echo "==> SDK root: $SDK_ROOT"
mkdir -p "$SDK_ROOT/cmdline-tools"

# --- JDK 21 (newest the current Gradle 8.9 / AGP 8.6 chain supports; JDK 22+ won't run Gradle 8.9) ---
JDK_HOME="$(/usr/libexec/java_home -v 21 2>/dev/null || /usr/libexec/java_home -v 17 2>/dev/null)"
if [ -z "${JDK_HOME:-}" ]; then
  echo "ERROR: no JDK 21 (or 17) found. Install Temurin 21 into ~/Library/Java/JavaVirtualMachines." >&2
  exit 1
fi
export JAVA_HOME="$JDK_HOME"
echo "==> JAVA_HOME: $JAVA_HOME"
"$JAVA_HOME/bin/java" -version

# --- command-line tools (only if not already present) ---
if [ ! -x "$SDK_ROOT/cmdline-tools/latest/bin/sdkmanager" ]; then
  echo "==> Downloading Android command-line tools ($CLT_VERSION)..."
  TMP_ZIP="$(mktemp -t clt).zip"
  curl -fSL "https://dl.google.com/android/repository/commandlinetools-mac-${CLT_VERSION}_latest.zip" -o "$TMP_ZIP"
  rm -rf "$SDK_ROOT/cmdline-tools/latest" "$SDK_ROOT/cmdline-tools/cmdline-tools"
  unzip -q "$TMP_ZIP" -d "$SDK_ROOT/cmdline-tools"
  mv "$SDK_ROOT/cmdline-tools/cmdline-tools" "$SDK_ROOT/cmdline-tools/latest"
  rm -f "$TMP_ZIP"
else
  echo "==> command-line tools already present, skipping download."
fi

SDKMANAGER="$SDK_ROOT/cmdline-tools/latest/bin/sdkmanager"

# --- accept licenses + install packages ---
echo "==> Accepting licenses..."
# `yes |` gets SIGPIPE (141) once sdkmanager stops reading; that's expected, not a failure.
yes 2>/dev/null | "$SDKMANAGER" --sdk_root="$SDK_ROOT" --licenses >/dev/null 2>&1 || true

echo "==> Installing platform-tools, $PLATFORM, $BUILD_TOOLS ..."
"$SDKMANAGER" --sdk_root="$SDK_ROOT" "platform-tools" "$PLATFORM" "$BUILD_TOOLS"

echo "==> Installed packages:"
"$SDKMANAGER" --sdk_root="$SDK_ROOT" --list_installed || true

echo "ANDROID_HOME=$SDK_ROOT"
echo "JAVA_HOME=$JAVA_HOME"
echo "TOOLCHAIN_SETUP_DONE"
