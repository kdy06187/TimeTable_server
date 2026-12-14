# TimeTable App
## 프로젝트 개요


대학교 시간표 및 개인 일정 관리를 지원하는 RESTful API 기반 백엔드 서버. Spring Boot와 JPA를 활용하여 데이터 무결성을 유지하며, 무거운 연산(성적 계산 등)은 프론트엔드로 위임하여 서버 부하를 최소화하고 최적화된 데이터 통신에 집중.

### 1. Tech Stack

| 분류 | 기술 스택 |
| :--- | :--- |
| **Framework** | Spring Boot, Spring Data JPA |
| **Language** | Java |
| **Database** | MySQL |
| **Architecture** | Layered Architecture, RESTful API |

---

### 2. Core Architecture & Features

* **Entity-DTO 엄격한 분리:** 영속성 객체(Entity)와 데이터 전송 객체(DTO)를 철저히 분리. API 스펙 변경 시 DB 스키마 영향을 차단하고, 프론트엔드 렌더링에 필요한 연관 데이터만 추출하여 응답 페이로드 최적화.
* **Soft Delete (논리적 삭제) 적용:** Hibernate `@SQLRestriction("is_deleted = false")`를 적용. 과목 데이터 삭제 시 물리적 삭제 대신 플래그 상태만 변경하여 데이터 보존 및 실수로 인한 데이터 노출 원천 차단.
* **도메인 로직 캡슐화:** `Grade` Enum 클래스를 도입하여 성적 데이터(A+, B0 등)를 안전하게 관리. 단순 문자열이 아닌 도메인 객체로 캡슐화하여 데이터베이스 저장 시 무결성을 확보하고 서비스 레이어의 응집도 향상.
* **클라이언트 위임(Offloading) 아키텍처:** 기존 서버에서 수행하던 학기별 총 평점(GPA) 및 이수 학점 계산 로직을 프론트엔드(Android)로 위임. 서버는 불필요한 집계 연산 및 트랜잭션 오버헤드를 줄이고, 순수 데이터 서빙 레이어로서의 성능 극대화.
* **JPA 연관관계 최적화:** `Course`와 `CourseTime` 간 1:N 매핑. `CascadeType.ALL`, `orphanRemoval=true` 및 `FetchType.LAZY`(지연 로딩)를 적용하여 불필요한 쿼리 발생 최소화.

---

### 3. Database Schema

| 테이블명 | 주요 데이터 및 역할 |
| :--- | :--- |
| `course` | 학기, 과목명, 교수, 학점, 부여된 성적 정보 저장. `is_deleted` 컬럼을 활용한 Soft Delete 적용. |
| `course_time` | 과목의 요일, 시작 시간, 종료 시간 저장. `course` 테이블과 1:N 매핑. |
| `schedule` | 캘린더에 렌더링할 개인 일정 정보(제목, 메모, 시작/종료 일시) 저장. |

---

### 4. API Specification

자세한 요청·응답 규칙은 계약서 [`docs/api-contract.md`](docs/api-contract.md)(v1.1)가 기준이다. 이 표는 그 요약이다.

| # | 도메인 | Method | URI | 기능 설명 | 성공 | 주요 오류 |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| 1 | **과목** | `POST` | `/api/courses` | 과목 추가. `credit` 필수(정수 1~4). 성적은 받지 않음(새 과목은 미입력, 과목 색은 서버에 저장하지 않고 앱 기기 저장) | 201 + Course | 400 |
| 2 | | `PATCH` | `/api/courses/{id}` | 과목 정보 수정. 모든 필드 선택, 보낸 필드만 반영(`semester`·`credit` 포함), `times`는 전체 교체 | 200 + Course | 400, 404 |
| 3 | | `GET` | `/api/courses` | 삭제되지 않은 전체 과목 목록(학기 필터는 앱이 함) | 200 + Course[] | - |
| 4 | | `DELETE` | `/api/courses/{id}` | 과목 소프트 삭제(삭제 표시만) | 204 | 404 |
| 5 | **성적** | `PATCH` | `/api/courses/{id}/grade` | 성적·학점·전공 입력. `letterGrade`가 null이면 미입력 | 200 + Course | 400, 404 |
| 6 | | `GET` | `/api/grades/summary?semester=` | 학기 평점·취득 학점(요청할 때 계산) | 200 + Summary | 400 |
| 7 | **일정** | `POST` | `/api/schedules` | 일정 추가 | 201 + Schedule | 400 |
| 8 | | `GET` | `/api/schedules` | 전체 일정 목록 | 200 + Schedule[] | - |
| 9 | | `PATCH` | `/api/schedules/{id}` | 일정 수정(**전체 교체**, memo를 빼면 지워짐) | 200 + Schedule | 400, 404 |
| 10 | | `DELETE` | `/api/schedules/{id}` | 일정 삭제(실제 삭제) | 204 | 404 |

* `times[].timeEnd`는 **끝 교시가 아니라 교시 수**다. 끝 교시 = `timeStart + timeEnd − 1`.
* 일정 시간은 응답에서 항상 `yyyy-MM-dd'T'HH:mm:ss`(초 포함)로 나간다.
* 모든 오류는 `{ "code": "...", "message": "..." }` JSON이다. code: `VALIDATION_FAILED`·`INVALID_REQUEST`(400), `COURSE_NOT_FOUND`·`SCHEDULE_NOT_FOUND`·`NOT_FOUND`(404), `METHOD_NOT_ALLOWED`(405), `UNSUPPORTED_MEDIA_TYPE`(415), `INTERNAL_ERROR`(500).

---

### 5. Troubleshooting

* **안드로이드 실기기 - 로컬 서버 간 네트워크 통신 에러 해결**
   * **상황:** 에뮬레이터에서는 서버 통신이 정상 작동했으나, 실제 스마트폰 앱 테스트 시 `ConnectException` 발생.
   * **원인:** 에뮬레이터 전용 루프백 주소(`10.0.2.2`)와 실제 로컬 네트워크망 간의 통신 규약 차이 발생.
   * **해결:** 안드로이드 Retrofit Base URL을 서버 PC가 할당받은 내부망 IP(`192.168.x.x`)로 바인딩하고, 서버는 `SERVER_ADDRESS`를 그 사설 IP로 지정해 실행. Windows 방화벽 8080 인바운드 규칙은 **개인(사설) 네트워크 프로필 + 폰 IP만 허용**으로 제한(아래 6절).

---

### 6. 실행 방법 (환경 변수)

> **비밀(비밀번호·키)은 파일에 쓰지 않는다.** 환경 변수로만 넘긴다. `.env`, `application-local*.properties`는 Git에서 제외되어 있다.

| 환경 변수 | 필수 | 설명 |
| :--- | :--- | :--- |
| `DB_USERNAME` | 필수 | DB 전용 계정 이름 (root 사용 금지) |
| `DB_PASSWORD` | 필수 | 위 계정의 비밀번호. 없으면 서버가 기동하지 않는다 |
| `DB_URL` | 선택 | 기본값 `jdbc:mysql://localhost:3306/timetable?serverTimezone=Asia/Seoul` |
| `SERVER_ADDRESS` | 선택 | 서버가 받을 주소. 기본값 `127.0.0.1`(이 PC만) |

**권장: IntelliJ 실행 구성**. Run Configuration의 Environment variables에 위 이름으로 넣는다.

PowerShell 예시 (비밀번호는 명령줄에 직접 쓰지 않는다):

```powershell
$env:DB_USERNAME = "timetable_app"
$env:DB_PASSWORD = [System.Net.NetworkCredential]::new("", (Read-Host -AsSecureString "DB 비밀번호")).Password
.\gradlew.bat bootRun
```

* `$env:DB_PASSWORD = "실제값"`처럼 명령줄에 직접 쓰면 PowerShell 기록 파일(`ConsoleHost_history.txt`)에 평문으로 남는다. 위 방법은 입력 창에서 받으므로 기록에 남지 않는다.
* 환경 변수는 그 PowerShell 창에서만 유효하다. 창을 닫으면 사라진다.

**로그 공유 주의**: 서버 오류(500) 로그에는 예외 원문·스택(테이블·열 이름 등 내부 정보)이 남을 수 있다. 로그를 다른 사람에게 보여 줄 때는 확인하고 공유한다.

**DB 전용 계정**: MySQL에 앱 전용 계정(예: `timetable_app`)을 만들고 `timetable` DB에만 `SELECT, INSERT, UPDATE, DELETE` 권한을 준다. 테이블 생성·변경(DDL)은 관리자 계정으로 직접 실행한다. 앱은 `ddl-auto=validate`로 테이블을 고치지 않고 검사만 한다.

**서버 접근 범위**
* 기본은 `127.0.0.1`(이 PC 자신)만 받는다. 에뮬레이터의 `10.0.2.2`는 PC의 `127.0.0.1`로 연결된다.
* 실제 폰으로 쓸 때만 `SERVER_ADDRESS`를 PC 사설 IP(예: `192.168.x.x`)로 지정한다.
* 이때 Windows 방화벽 8080 인바운드 규칙은 **개인(사설) 네트워크 프로필**에만, **원격 주소는 폰 IP만** 허용한다. 공용 네트워크에서는 열지 않는다.
* MySQL(3306)은 외부에서 접속되지 않게 막아 둔다.

**테스트**: `.\gradlew.bat test`는 `test` 프로필(H2 메모리 DB)로 돌아서 MySQL·환경 변수가 필요 없다.