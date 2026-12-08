#!/bin/sh
# 저장소 루트 .env의 GEMINI_API_KEY를 local.properties로 옮긴다. 키 값은 출력하지 않는다.
cd "$(dirname "$0")" || exit 1
key=$(sed -n 's/^GEMINI_API_KEY=//p' ../.env | head -1 | tr -d '\r"' | tr -d "'")
[ -n "$key" ] || { echo "../.env 에 GEMINI_API_KEY가 없습니다."; exit 1; }
sdk=$(printf '%s' "${ANDROID_HOME:-$LOCALAPPDATA/Android/Sdk}" | sed 's|\\|/|g')
printf 'sdk.dir=%s\nGEMINI_API_KEY=%s\n' "$sdk" "$key" > local.properties
echo "local.properties를 만들었습니다."
