#!/bin/bash
# Builds GamePlan.app and a .dmg installer in target/dist.
#   1. `mvn javafx:jlink` builds target/image: a trimmed Java runtime with only
#      the modules GamePlan uses, plus the app itself.
#   2. jpackage wraps that runtime into a Mac app bundle and a .dmg.
# Run on a Mac with a JDK installed. Uses `mvn` if on PATH, else IntelliJ's bundled Maven.
set -e
cd "$(dirname "$0")"

MVN=$(command -v mvn || echo "/Applications/IntelliJ IDEA.app/Contents/plugins/maven-plugin/lib/maven3/bin/mvn")
"$MVN" -q clean javafx:jlink

for TYPE in app-image dmg; do
  jpackage \
    --type "$TYPE" \
    --name GamePlan \
    --app-version 1.0.0 \
    --runtime-image target/image \
    --module gameplan/com.gameplan.MainWindow \
    --java-options "--enable-native-access=javafx.graphics" \
    --dest target/dist
done

echo "Done: target/dist/GamePlan.app and target/dist/GamePlan-1.0.0.dmg"
