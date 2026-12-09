#!/usr/bin/env sh
# Refills offline/maven, the project's own copy of all plugins and libraries.
# Needs the internet. Run it after changing a version or adding a library. See offline/README.md.
set -e
cd "$(dirname "$0")/.."
# Stops the helper processes of this run and throws away its download folder (about 1.5 GB).
# Gradle's own process stops when asked. The Kotlin compiler's helper would stay for two hours, so
# it is ended by its command line - which names this folder.
clean_up() {
    ./gradlew --stop -g build/gradle-home-online >/dev/null 2>&1 || true
    pkill -f gradle-home-online >/dev/null 2>&1 || true
    rm -rf build/gradle-home-online
}

# Start from an empty download folder: what is left in it from an older run would be copied too.
if [ -d build/gradle-home-online ]; then clean_up; fi
./gradlew updateOfflineRepo -Pbaduk.online=true -g build/gradle-home-online --rerun-tasks
clean_up
echo
echo "Done. Now test without the internet:  ./gradlew --offline clean test assembleDebug"
