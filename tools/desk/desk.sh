#!/bin/bash
# PC에서 앱의 코드를 그대로 돌린다. Gradle도 에뮬레이터도 쓰지 않아 몇 초면 된다.
#   desk.sh bots [판 수] [월상,…]      봇들이 어디까지 가는지 표로 찍는다
#   desk.sh build                       그리기 코드를 컴파일한다
#   desk.sh run <장면> [값…]            장면을 그려 PNG로 남긴다
# LWJGL은 libGDX 게임들이 받아 둔 Gradle 캐시의 것을, 컴파일러는 안드로이드 스튜디오의 것을 쓴다.
set -e
cd "$(dirname "$0")/../.."; O=${DESK_OUT:-build/desk}; mkdir -p "$O"
K="${KOTLINC:-/c/Program Files/Android/Android Studio/plugins/Kotlin/kotlinc}"; S=app/src/main/java/com/jeiel85/nightseedbastion
LWJGL=$LWJGL_CACHE; for g in "$GRADLE_USER_HOME" "$HOME/.gradle" /d/Users/*/DevData/Home/.gradle; do [ -n "$LWJGL" ] || { d="$g/caches/modules-2/files-2.1/org.lwjgl"; [ -d "$d" ] && LWJGL=$d; }; done || true
w() { cygpath -w "$1"; }
std="$(w "$K/lib/kotlin-stdlib.jar")"
compile() { # compile <나갈 곳> <클래스패스> <소스…>
  local out=$1 cp=$2; shift 2
  java -Xmx700m -cp "$(w "$K/lib/kotlin-compiler.jar");$std;$(w "$K/lib/kotlin-script-runtime.jar");$(w "$K/lib/kotlin-reflect.jar");$(w "$K/lib/kotlinx-coroutines-core-jvm.jar");$(w "$K/lib/annotations-13.0.jar")" \
    org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -kotlin-home "$(w "$K")" -nowarn -jvm-target 17 -cp "$cp" -d "$out" "$@"
}
gl() { local cp="" m s f; for m in lwjgl lwjgl-glfw lwjgl-opengl; do for s in "" -natives-windows; do f=$(find "$LWJGL/$m/3.3.3" -name "$m-3.3.3$s.jar" | head -1); cp="$cp;$(w "$f")"; done; done; echo "${cp#;}"; }
RULES="$S/siege $S/game/Blessings.kt $S/game/Run.kt $S/data/GameModels.kt"
case $1 in
bots) shift; compile "$O/bots" "$std" $RULES app/src/test/java/com/jeiel85/nightseedbastion/siege/Bots.kt tools/desk/BotTable.kt
  java -Xmx300m -cp "$(w "$O/bots");$std" desk.BotTableKt "$@";;
build) compile "$O/classes" "$(gl)" $RULES $S/world app/src/test/java/com/jeiel85/nightseedbastion/Takes.kt tools/desk/DeskGl.kt tools/desk/Desk.kt;;
run) shift; java -Xmx1000m -cp "$(w "$O/classes");$std;$(gl)" desk.DeskKt "$@";;
esac
