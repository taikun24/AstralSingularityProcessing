#!/usr/bin/env bash
# クライアントを起動して画面を順に撮影する。画像は run-shots/shots/ に出る。引数はそのまま Gradle に渡す。
cd "$(dirname "$0")/.." || exit 1
mkdir -p build run-shots
rm -rf run-shots/shots run-shots/saves/shots
cat > run-shots/options.txt <<'OPTIONS'
lang:ja_jp
guiScale:2
pauseOnLostFocus:false
onboardAccessibility:false
tutorialStep:none
skipMultiplayerWarning:true
narrator:0
renderDistance:4
soundCategory_master:0.0
OPTIONS
log="build/shots.log"
./gradlew --console=plain --project-cache-dir ".gradle/env-shots" runClientShots "$@" > "$log" 2>&1
echo "log: $log"
grep -E "エラー:|error:|Mixin apply failed|has failed to load|BUILD FAILED" "$log" | cut -c1-400
grep -q "ClientShots finished" "$log" && ls run-shots/shots
