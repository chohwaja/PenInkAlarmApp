# 펜 잉크 알람 - Android 앱(APK) 만들기

GitHub에 이 폴더를 올리면 GitHub가 자동으로 설치 파일(PenInkAlarm.apk)을 만들어 줍니다.
PC에 따로 설치할 프로그램은 없습니다. (PC 크롬 또는 엣지 브라우저 사용)

## 1. GitHub에 올리기 (PC)
1. github.com 로그인 → 오른쪽 위 [+] → **New repository**
2. Repository name: `PenInkAlarmApp` / **Public** 선택 → **Create repository**
3. 다음 화면에서 **uploading an existing file** 클릭
4. 압축을 푼 `PenInkAlarmApp` 폴더를 열고, **안에 있는 것 전부**
   (`.github`, `app`, `build.gradle`, `settings.gradle`, `gradle.properties`, `README.md`)를
   선택해서 업로드 화면에 끌어다 놓기 → 아래 **Commit changes** 클릭
   - `.github` 폴더가 안 보이면: 탐색기 [보기] → [표시] → [숨긴 항목] 체크

## 2. APK 자동 생성 확인 (약 5분)
1. 저장소 위쪽 **Actions** 탭 클릭
2. "Build APK" 항목이 노란 원(진행 중) → **초록 체크**가 되면 완료
   - 빨간 X 이면 실패: 그 항목을 눌러 빨간 단계의 화면을 캡처해 문의하세요.
   - Actions 탭에 아무것도 없으면 아래 "문제 해결" 참고

## 3. 휴대폰에 설치
1. 휴대폰 크롬에서 `https://github.com/내아이디/PenInkAlarmApp/releases` 열기
2. **PenInkAlarm.apk** 를 눌러 다운로드
3. 다운로드 완료 알림 → 열기 → **설치**
   - "출처를 알 수 없는 앱" 경고가 나오면 [설정] → **이 출처 허용** 켜고 뒤로 → 설치
   - "Play 프로텍트" 경고가 나오면 [자세히] → **무시하고 설치**
4. 앱 서랍의 **펜 잉크 알람** 아이콘 실행 → 카메라 권한 **[앱 사용 중에만 허용]**

이 APK 링크를 카톡으로 보내면 다른 휴대폰에도 같은 방법으로 설치할 수 있습니다.
(apk 파일을 카톡으로 직접 보내도 설치 가능)

## 앱 특징
- 인터넷 없이 동작, 크롬·링크 필요 없음
- 열면 바로 감시 시작, 터치 없이도 알람 소리 재생
- 진동, 감시 중 화면 꺼짐 방지는 앱이 직접 처리
- 설정(점검 주기, 소리, 볼륨 등)은 앱 안에 저장

## 화면 자동 업데이트 (재설치 불필요)
앱은 실행할 때마다 `https://아이디.github.io/PenInkAlarmApp/pen_ink_alarm.html` 에서
최신 화면을 받아 적용합니다. (Settings → Pages 에서 Branch: main, /(root) 로 켜 두어야 함)
- 화면·기능 수정: 저장소 맨 위의 `pen_ink_alarm.html` 만 새 파일로 교체 → 사용자 앱을 껐다 켜면 적용
- 인터넷이 없으면 마지막으로 받은 화면으로 실행
- 앱 자체(카메라 권한, 진동 등 Android 부분)를 고친 경우에만 apk 재설치 필요

## 방문 열림 알람 (DoorAlarm.apk)
같은 저장소에서 **방문 열림 알람** 앱도 함께 만들어집니다. 펜 잉크 알람과 따로 설치됩니다.
- 설치: Releases 에서 **DoorAlarm.apk** 를 내려받아 위와 같은 방법으로 설치
- 휴대폰을 문이 보이는 곳에 고정하고 충전기를 꽂은 뒤, 문을 닫은 상태에서 앱 실행
- 노란 상자(감시 영역)를 손가락으로 드래그해서 문짝과 문틀을 감싸기
- 문이 열리면 소리·진동 알람, 다시 닫히면 다음 열림을 기다림. 열리고 닫힌 시각은 [기록]에 남음
- 사람이 지나가기만 해도 울리면 [열림 확인 시간]을 늘리거나 [민감도 기준]을 올리기
- 화면 수정: 저장소 맨 위의 `door_alarm.html` 만 고치면 됨 (펜 잉크 알람과 같은 자동 업데이트 방식)
- 브라우저로 바로 써 보기: `https://아이디.github.io/PenInkAlarmApp/door_alarm.html`

## 앱 내용 수정 후 다시 만들기
`app/src/main/assets/index.html` 을 새 파일로 교체해서 올리면 자동으로 새 APK가 만들어집니다.
같은 서명 키를 쓰므로 휴대폰에서 **지우지 않고 덮어서 설치(업데이트)** 됩니다.

## 문제 해결
- **Actions 탭이 비어 있음**: `.github` 폴더가 안 올라간 것입니다.
  Actions 탭 → **set up a workflow yourself** → 파일 이름을 `build-apk.yml` 로 하고
  이 꾸러미의 `.github/workflows/build-apk.yml` 내용을 붙여넣기 → Commit
- **Releases 에 apk 가 없음**: Settings → Actions → General → Workflow permissions →
  **Read and write permissions** 선택 → Save → Actions 탭에서 "Build APK" → **Re-run jobs**
- **카메라 화면이 검음**: 휴대폰 설정 → 애플리케이션 → 펜 잉크 알람 → 권한 → 카메라 허용

※ 서명 키(app/penink.keystore)는 이 앱 전용 개인용 키입니다.
