# TimeTable App
## 프로젝트 개요
- 한 줄 소개: LearningX처럼 대학교 수업 시간표와 성적 계산,그리고 캘린터를 통해 일정을 관리할 수 있는 프로그램

- 개발 인원: 1인 풀스택 개발 (DB, Backend, Frontend 전체 설계 및 구현)
## 기술 스택
- Frontend (Android): Java, Android SDK (API 36), RecyclerView, DiffUtil

- Network / 통신: Retrofit2 (REST API), Gson

- Backend (Server): Spring Boot, Spring Web, Spring Data JPA

- Database: MySQL, Hibernate

## 핵심 기술 및 아키텍처 (Key Features & Architecture)

1. 하이브리드 네트워크 통신 설계 (REST API + WebSocket)

    - ```초기 로딩 최적화 (REST API)```: 앱 실행 시, 수많은 과거 데이터는 HTTP GET 요청을 통해 한 번에 대량으로 로드하여 네트워크 비용을 최소화함. (비동기 콜백 enqueue 활용으로 메인 UI 스레드 멈춤 방지)

2. 스마트 UI 렌더링 (DiffUtil 도입)

    - 데이터가 추가될 때마다 전체 리스트를 다시 그리는 notifyDataSetChanged()의 성능 저하 문제를 해결하기 위해 ```DiffUtil```과 ```ListAdapter```를 도입.

    - 메모리 상의 이전 리스트와 서버에서 새로 받은 리스트를 비교하여, *정확히 변경된 아이템에만 부드러운 삽입 애니메이션을 적용*해 사용자 경험(UX) 극대화.

3. 백엔드 세션 관리 및 브로드캐스팅

    - 클라이언트로부터 수신된 JSON 데이터를 JPA 엔티티로 변환하여 MySQL에 영속화한 후, 다시 JSON으로 직렬화하여 클라이언트에게 뿌려주는 데이터 파이프라인 구축.

# API

|Method | URI | 설명 |
| :--- | :--- | :--- |
|POST | `/api/courses` | 과목 등록 |
|GET|`/api/courses`| 과목 정보 조회|

|상태 코드 (HTTP Status) | 설명 | JSON 예시 |
| :--- | :--- | :--- |
|200 OK|등록 성공|{ "credit": 3, "grade": NULL, "isMajor": 1, "isOnline" : 0","professor": "김교수", "semester" : "2026-1", "title" : "소프트웨어 공학"  }|
|409 Conflict|	예매 실패 (이미 팔린 좌석)|	{ "success": false, "message": "이미 예매된 좌석입니다.", "data": null }|
|400 Bad Request|	예매 실패 (유저/좌석 없음)|	{ "success": false, "message": "존재하지 않는 좌석입니다.", "data": null }|
|500 Internal Error|서버 내부 오류|{ "success": false, "message": "서버 내부 오류: ...", "data": null }|


# DB ERD

| Course(과목) |
| :--- | 
|```id(PK,Long)``` : PK | 
| ```semester(Varchar)``` : 수강학기|
|```title(Varchar)``` : 과목명|
|```professor(VarChar)``` : 교수명|
|```credit(INT)``` : 이수 학점|
|```isMajor(Boolean)``` : 전공 여부|
|```isOnline(Boolean)``` : 비대면 여부|
|```grade(Double)``` : 성적|

| CourseTime(수업 시간) |
| :--- | 
|```id(PK,Long)``` : PK | 
| ```course_id(BiGINT)``` : FK,해당 과목|
|```room(Varchar)``` : 강의실|
|```day_of_week(INT)``` : 요일|
|```time_start(TIME)``` : 시작 시간|
|```time_end(TIME)``` : 종료 시간|

