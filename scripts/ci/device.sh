#!/usr/bin/env bash
# 릴리스 빌드를 가상 기기에서 켜 본다. ci.yml 이 에뮬레이터 안에서 부른다.
#   1. 지난 버전(old/app-release.apk)을 깔아 켠 뒤, 그 버전이 직접 남긴 저장(app/src/test/resources/saves/1.1.1)을 놓는다.
#   2. 새 버전을 덮어 설치하고, 이어하기 → 낮 → 황혼 → 밤 → 베기 → 뒤로(멈춤) → 나갔다 오기 → 이어하기까지 간다.
#   3. 지우고 새로 설치해, 처음 켠 사람이 첫 낮까지 가는지 본다. 광고 SDK가 자리를 잡을 때까지 기다린다.
# 그림과 기록은 device/ 에 남겨 사람이 본다. 에뮬레이터가 사라지면 adb 는 스스로 끝나지 않으므로 모든 호출에 시간 제한을 둔다.
set -u
PKG=com.jeiel85.nightseedbastion
SAVES=app/src/test/resources/saves/1.1.1
NEW=app/build/outputs/apk/release/app-release.apk
mkdir -p device
adbt() { local s=$1; shift; timeout "$s" adb "$@"; }
pid() { adbt 30 shell pidof "$PKG" | tr -d '\r'; }
shot() { adbt 30 exec-out screencap -p > "device/$1.png"; }
fail() {
  echo "::error::$1"; shot fail; adbt 60 exec-out uiautomator dump /dev/tty > device/fail.xml 2> /dev/null
  grep -aE "FATAL EXCEPTION|AndroidRuntime: |F DEBUG|ANR in|has died| E Bastion" device/logcat.txt | tail -n 50; exit 1
}
alive() {
  [ -n "$(pid)" ] && [ "$(pid)" = "$first" ] || fail "$1: 앱이 죽었다"
  adbt 30 shell dumpsys activity activities | grep -m1 "ResumedActivity" | grep -q "$PKG/" || fail "$1: 앱이 앞에 있지 않다"
}
# 그래픽 칩이 없어 한 장에 몇 초가 걸리기도 한다. 정해 둔 시간을 기다리지 않고, 나올 때까지 기다린 뒤 얼마나 걸렸는지 적는다.
find() { # 찾을 글자… → "x y"
  local from=$SECONDS at
  while [ $((SECONDS - from)) -lt 90 ]; do
    at=$(adbt 40 exec-out uiautomator dump /dev/tty 2> /dev/null | python3 scripts/ci/screen.py where "$@") && { echo "  '$1' $((SECONDS - from))초" >&2; echo "$at"; return 0; }
    sleep 1
  done
  return 1
}
see() { find "$@" > /dev/null || fail "'$1' 이(가) 나오지 않는다"; }
# shellcheck disable=SC2086
tap() { local at; at=$(find "$@") || fail "누를 '$1' 이(가) 없다"; adbt 30 shell input tap $at; }

adbt 120 wait-for-device || fail "에뮬레이터가 없다"
# root 로 바꾸면 이어져 있던 adb 가 모두 끊긴다. 기록은 그다음에 받기 시작한다.
adbt 60 root; sleep 3; adbt 60 wait-for-device
timeout 1100 adb logcat -v threadtime > device/logcat.txt 2>&1 &
trap 'kill %1 2> /dev/null' EXIT
adbt 30 shell settings put secure immersive_mode_confirmations confirmed

echo "지난 버전"
adbt 300 install -r old/app-release.apk || fail "지난 버전 설치"
adbt 90 shell am start -W -n "$PKG/.MainActivity" || fail "지난 버전 켜기"
sleep 12; shot 0-old
grep -aqE "Process: $PKG" device/logcat.txt && { echo "::warning::지난 버전은 이 안드로이드에서 죽는다"; grep -aE -A 25 "FATAL EXCEPTION" device/logcat.txt | head -n 40; }
adbt 30 shell am force-stop "$PKG"
DATA=/data/data/$PKG; own=$(adbt 30 shell stat -c %u:%g "$DATA" | tr -d '\r')
adbt 30 shell "ls $DATA/databases" | tr -d '\r' | tr '\n' ' '; echo
adbt 30 shell "rm -f $DATA/databases/nightseed_bastion_db*; mkdir -p $DATA/databases $DATA/shared_prefs"
adbt 60 push "$SAVES/day.db" "$DATA/databases/nightseed_bastion_db" && adbt 60 push "$SAVES/settings.xml" "$DATA/shared_prefs/settings.xml" || fail "저장 놓기"
adbt 30 shell "chown -R $own $DATA/databases $DATA/shared_prefs; restorecon -R $DATA"

echo "새 버전을 덮어 설치"
old=$(wc -l < device/logcat.txt); since() { tail -n "+$((old + 1))" device/logcat.txt; } # 여기부터가 새 버전의 기록이다
adbt 300 install -r "$NEW" || fail "덮어 설치"
adbt 120 shell am start -W -n "$PKG/.MainActivity" || fail "켜기"
night=$(sed -n '/^\[day\]/,/^$/s/^night=//p' "$SAVES/facts.txt" | tr -d '\r'); shards=$(sed -n '/^\[day\]/,/^$/s/^shards=//p' "$SAVES/facts.txt" | tr -d '\r')
see "Continue"; see "Night $night"; first=$(pid); [ -n "$first" ] || fail "켜기: 앱이 죽었다"
sleep 6; shot 1-title; colours=$(adbt 30 exec-out screencap | python3 scripts/ci/screen.py drawn); echo "첫 화면의 색 $colours 가지"
[ "${colours:-0}" -gt 800 ] || fail "성벽이 그려지지 않았다"

tap "Continue"; see "On to dusk"; see "Day before night $night"; see "$shards"; sleep 4; shot 2-day; alive "낮"
tap "On to dusk"; see "Begin the night"; sleep 3; shot 3-dusk; alive "황혼"
tap "Begin the night"; see "Pause"; sleep 8; shot 4-night
for y in 560 640 720 800 880 620 700 780; do adbt 30 shell input swipe 90 $y 450 $((y - 50)) 180; sleep 1; done
shot 5-cut; alive "베기"

adbt 30 shell input keyevent BACK; see "Resume" "Continue"; see "Paused"; shot 6-back-pauses; alive "뒤로"
adbt 30 shell input keyevent HOME; sleep 4; [ "$(pid)" = "$first" ] || fail "나가기: 앱이 죽었다"
adbt 90 shell am start -W -n "$PKG/.MainActivity" > /dev/null; see "Paused"; sleep 3; shot 7-returned; alive "돌아오기"
adbt 30 shell input keyevent BACK; see "Pause"; sleep 3; shot 8-resumed; alive "이어서"

echo "처음 설치"
adbt 60 uninstall "$PKG" > /dev/null; adbt 300 install -r "$NEW" || fail "새로 설치"
adbt 120 shell am start -W -n "$PKG/.MainActivity" > /dev/null || fail "처음 켜기"
see "Start"; first=$(pid); sleep 25; shot 9-fresh; alive "처음 켜기"
tap "Start"; see "On to dusk"; sleep 3; shot 10-first-day; alive "첫 낮"

sleep 2; since | grep -aq "$PKG" || fail "새 버전의 기록이 없다"
since | grep -aE " (Bastion|Saves|Extras) *:" | tail -n 12
since | grep -aqE " E Bastion *:" && fail "성벽을 그리지 못했다"
since | grep -aqE " W Saves *:" && fail "저장을 읽다 버린 것이 있다"
since | grep -aqE "Process: $PKG|ANR in $PKG|>>> $PKG <<<" && fail "기록에 오류가 있다"
echo "통과"
