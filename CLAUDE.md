# running-log

학원 과제("오늘 배운 것 기반으로 기획해서 개발")용 개인 안드로이드 앱. 결정이 필요한 것은 쉬운 말로 묻는다.

## 목표

러닝 앱·스마트워치 기록 스크린샷을 올리면 Gemini vision이 숫자를 읽어 저장하고, 기록 목록과 주간 추이를 보여준다.

## MVP

1. 갤러리에서 스크린샷 선택
2. 날짜, 거리(km), 시간, 평균 페이스, 평균 심박, 케이던스 추출 (안 보이는 값은 비우고 추측 금지)
3. 확인·수정 후 앱 내부 DB에 저장
4. 기록 목록 + 주간 거리·평균 페이스 그래프
5. 최근 기록에 대한 Gemini의 한두 줄 코멘트

## 지켜야 할 것

- Kotlin + Jetpack Compose, 화면 문구는 한국어
- Gemini API 키: 상위 폴더 `.env`의 `GEMINI_API_KEY`를 gitignore 대상인 `local.properties`로 넘긴다. 키 값을 코드·git·화면·로그에 남기지 않는다.
- 모델은 영수증 봇 실습(`receipt-bot`)과 같다: `gemini-3.8-flash`, 과부하 때 `gemini-3.5-flash`
- 커밋·푸시는 사용자가 요청할 때만 한다.
- 시스템 이미지·SDK를 추가로 설치해야 하면 먼저 묻는다.
- 테스트 기기: AVD `Pixel_8_API_37` (Orca 모바일 에뮬레이터)
- 마지막에 `README.md`에 발표용으로 기획 의도 / 오늘 배운 것 중 쓴 기술 / 화면 캡처 / 한계와 다음 계획을 정리한다.

## 결정 사항

- 날짜·거리는 저장 필수(사진에 없으면 직접 입력), 주 시작은 월요일, 저장 후 수정·삭제 가능

## 명령 (Git Bash, 이 폴더에서)

```bash
sh copy-key.sh                              # ../.env → local.properties
./gradlew testDebugUnitTest assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## 구조 (`app/src/main/java/com/example/runninglog/`)

- `Run.kt`: 데이터, 입력 검사, 주간 합계 (단위 테스트 대상)
- `RunDb.kt`: SQLite 저장. 표를 바꾸면 DB 버전을 올리고 `onUpgrade`를 채운다.
- `Gemini.kt`: 사진 읽기와 코멘트
- `MainViewModel.kt`, `MainActivity.kt`: 상태와 화면

## 상태

MVP 구현과 에뮬레이터 테스트 완료(2026-12-08). 에뮬레이터가 반복 재시작하면 `README.md`의 3버튼 내비게이션 방법을 쓴다.
