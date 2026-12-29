#!/usr/bin/env bash
# GameTest を環境ごとに同時に実行し、結果の行だけを出す。
#   tools/gametest.sh [base] [astral] [noae2] [insane] [astral-local]   省略すると base だけ
# insane は、隣のフォルダーの InsaneAE でビルドした 1.20.1 版の一番新しい jar を使う (INSANE_JAR で変えられる)。
# astral-local は、ASTRAL_MODS に指定したフォルダーの jar で別の版の AME を試す。
# フォルダーには AME と、その版が要求する Mekanism Elements と Patchouli を入れる。
# 起動に失敗しても Gradle は成功で終わるので、「全部通った」の行があるかどうかで判定する。
cd "$(dirname "$0")/.." || exit 1
mkdir -p build

run() {
    local name="$1" log="build/gametest_$1.log"
    shift
    ./gradlew --console=plain --project-cache-dir ".gradle/env-$name" runGameTestServer "$@" > "$log" 2>&1
    {
        echo "== $name (log: $log)"
        grep -E "required tests|optional tests|LogTestReporter|エラー:|error:|Mixin apply failed|has failed to load|BUILD FAILED|^Caused by|^[a-z.]*(Exception|Error):" "$log" | cut -c1-600
    }
    grep -qE "All [0-9]+ required tests passed" "$log"
}

# Git Bash の /c/... は Gradle に渡せないので、ドライブ名の形にする。
full_path() {
    echo "$(cd "$(dirname "$1")" && { pwd -W 2>/dev/null || pwd; })/$(basename "$1")"
}

pids=()
for name in "${@:-base}"; do
    case "$name" in
        base) run base & ;;
        astral) run astral -PwithAstral=true & ;;
        noae2) run noae2 -PwithAe2=false & ;;
        insane)
            jar="${INSANE_JAR:-$(ls -t ../InsaneAE/versions/1.20.1-forge/build/libs/insaneae-*.jar 2>/dev/null | head -1)}"
            [ -f "$jar" ] || { echo "InsaneAE の jar がない" >&2; exit 2; }
            run insane "-PinsaneJar=$(full_path "$jar")" & ;;
        astral-local)
            [ -d "$ASTRAL_MODS" ] || { echo "ASTRAL_MODS に jar の入ったフォルダーを指定する" >&2; exit 2; }
            run astral-local -PwithAstral=true "-PastralMods=$(full_path "$ASTRAL_MODS")" & ;;
        *) echo "unknown environment: $name" >&2; exit 2 ;;
    esac
    pids+=($!)
done
status=0
for pid in "${pids[@]}"; do
    wait "$pid" || status=1
done
exit $status
