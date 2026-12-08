package com.timetable.server.service;

import com.timetable.server.entity.Course;
import com.timetable.server.repository.CourseRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class GradeSummaryIntegrationTest {

    private static final Pattern ID_FIELD_PATTERN = Pattern.compile("\"id\"\\s*:\\s*(\\d+)");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CourseRepository courseRepository;

    @BeforeEach
    void setUp() {
        courseRepository.deleteAll();
    }

    @Test
    void summary_excludesFailGradeFromEarnedCreditsWhileKeepingInGpa() throws Exception {
        String semester = "요약-F제외";
        Long failCourseId = createCourse(semester, "이산수학", 3);
        Long passCourseId = createCourse(semester, "자료구조", 3);

        updateGrade(failCourseId, "F", 3, true);
        updateGrade(passCourseId, "A0", 3, true);

        expectSummary(semester, 2.0, 3.0);
    }

    @Test
    void updateCourseSemester_savesNewSemesterAndReturnsItInCourseList() throws Exception {
        String oldSemester = "학기수정-이전";
        String newSemester = "학기수정-이후";
        Long courseId = createCourse(oldSemester, "알고리즘", 3);

        mockMvc.perform(patch("/api/courses/{id}", courseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "semester": "%s" }
                                """.formatted(newSemester)))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(courseId))
                .andExpect(jsonPath("$.semester").value(newSemester))
                .andExpect(jsonPath("$.title").value("알고리즘"))
                .andExpect(jsonPath("$.credit").value(3));

        mockMvc.perform(get("/api/courses"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(courseId))
                .andExpect(jsonPath("$[0].semester").value(newSemester));

        Course updated = courseRepository.findByIdAndIsDeletedFalse(courseId).orElseThrow();
        assertThat(updated.getSemester()).isEqualTo(newSemester);
    }

    @Test
    void updateCourseSemester_immediatelyUpdatesBothOldAndNewSemesterSummaries() throws Exception {
        String oldSemester = "요약-이동전";
        String newSemester = "요약-이동후";

        Long stayingCourseId = createCourse(oldSemester, "운영체제", 3);
        Long movingCourseId = createCourse(oldSemester, "컴퓨터구조", 3);
        Long existingNewSemesterCourseId = createCourse(newSemester, "네트워크", 3);

        updateGrade(stayingCourseId, "A+", 3, true);
        updateGrade(movingCourseId, "B0", 3, false);
        updateGrade(existingNewSemesterCourseId, "A0", 3, true);

        expectSummary(oldSemester, 3.75, 6.0);
        expectSummary(newSemester, 4.0, 3.0);

        mockMvc.perform(patch("/api/courses/{id}", movingCourseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "semester": "%s" }
                                """.formatted(newSemester)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.semester").value(newSemester));

        expectSummary(oldSemester, 4.5, 3.0);
        expectSummary(newSemester, 3.5, 6.0);
    }

    @Test
    void updateCourseGrade_immediatelyReflectsChangedGradeInSemesterSummary() throws Exception {
        String semester = "요약-성적변경";
        Long firstCourseId = createCourse(semester, "데이터베이스", 3);
        Long secondCourseId = createCourse(semester, "웹프로그래밍", 3);

        updateGrade(firstCourseId, "A0", 3, true);
        updateGrade(secondCourseId, "C0", 3, false);
        expectSummary(semester, 3.0, 6.0);

        updateGrade(secondCourseId, "A+", 3, false);
        expectSummary(semester, 4.25, 6.0);

        updateGrade(secondCourseId, "F", 3, false);
        expectSummary(semester, 2.0, 3.0);
    }

    @Test
    void updateCourseCredit_immediatelyReflectsChangedCreditInSemesterSummary() throws Exception {
        String semester = "요약-학점변경";
        Long firstCourseId = createCourse(semester, "컴파일러", 3);
        Long secondCourseId = createCourse(semester, "소프트웨어공학", 3);

        updateGrade(firstCourseId, "A0", 3, true);
        updateGrade(secondCourseId, "B0", 3, false);
        expectSummary(semester, 3.5, 6.0);

        mockMvc.perform(patch("/api/courses/{id}", secondCourseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "credit": 1 }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.credit").value(1));

        expectSummary(semester, 3.75, 4.0);

        updateGrade(firstCourseId, "A0", 2, true);
        expectSummary(semester, 3.67, 3.0);
    }

    @Test
    void deleteCourse_immediatelyExcludesDeletedCourseFromSemesterSummary() throws Exception {
        String semester = "요약-삭제반영";
        Long firstCourseId = createCourse(semester, "인공지능", 3);
        Long secondCourseId = createCourse(semester, "기계학습", 3);

        updateGrade(firstCourseId, "A+", 3, true);
        updateGrade(secondCourseId, "B0", 3, false);
        expectSummary(semester, 3.75, 6.0);

        mockMvc.perform(delete("/api/courses/{id}", secondCourseId))
                .andExpect(status().isNoContent());

        expectSummary(semester, 4.5, 3.0);

        mockMvc.perform(delete("/api/courses/{id}", firstCourseId))
                .andExpect(status().isNoContent());

        expectSummary(semester, 0.0, 0.0);
    }

    @Test
    void summary_countsPassEarnedCreditsAndExcludesNonPassFromGpaAndCredits() throws Exception {
        String semester = "요약-PN혼합";
        Long passCourseId = createCourse(semester, "세미나", 2);
        Long nonPassCourseId = createCourse(semester, "현장실습", 1);
        Long gradedCourseId = createCourse(semester, "캡스톤디자인", 3);

        updateGrade(passCourseId, "P", 2, false);
        updateGrade(nonPassCourseId, "NP", 1, false);
        updateGrade(gradedCourseId, "A+", 3, true);

        expectSummary(semester, 4.5, 5.0);
    }

    @Test
    void summary_whenSemesterHasNoCourses_returnsZeroGpaAndZeroCredits() throws Exception {
        expectSummary("요약-빈학기", 0.0, 0.0);
    }

    private void expectSummary(String semester, double expectedGpa, double expectedEarnedCredits) throws Exception {
        mockMvc.perform(get("/api/grades/summary").param("semester", semester))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.semester").value(semester))
                .andExpect(jsonPath("$.totalGpa").value(expectedGpa))
                .andExpect(jsonPath("$.totalEarnedCredits").value(expectedEarnedCredits));
    }

    private Long createCourse(String semester, String title, int credit) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/courses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(courseCreateJson(semester, title, credit)))
                .andExpect(status().isCreated())
                .andReturn();
        return extractId(result);
    }

    private void updateGrade(Long courseId, String letterGrade, int credit, boolean isMajor) throws Exception {
        mockMvc.perform(patch("/api/courses/{id}/grade", courseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "letterGrade": "%s", "credit": %d, "isMajor": %s }
                                """.formatted(letterGrade, credit, isMajor)))
                .andExpect(status().isOk());
    }

    private Long extractId(MvcResult result) throws Exception {
        String body = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        Matcher matcher = ID_FIELD_PATTERN.matcher(body);
        assertThat(matcher.find()).as("생성 응답에 id 필드가 있어야 합니다: %s", body).isTrue();
        return Long.parseLong(matcher.group(1));
    }

    private String courseCreateJson(String semester, String title, int credit) {
        return """
                {
                  "semester": "%s",
                  "title": "%s",
                  "professor": "홍길동",
                  "room": "공학관 101",
                  "isOnline": false,
                  "credit": %d,
                  "times": [
                    { "dayOfWeek": 0, "timeStart": 1, "timeEnd": 2 }
                  ]
                }
                """.formatted(semester, title, credit);
    }
}
