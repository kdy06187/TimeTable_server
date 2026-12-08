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
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UngradedCourseIntegrationTest {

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
    void createCourseWithoutGrade_returnsNullGradeInCreateResponseAndCourseList() throws Exception {
        String semester = "미입력-생성";

        MvcResult createResult = mockMvc.perform(post("/api/courses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(courseCreateJson(semester, "자료구조", 3)))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.credit").value(3))
                .andExpect(jsonPath("$.grade", nullValue()))
                .andReturn();

        Long courseId = extractId(createResult);

        mockMvc.perform(get("/api/courses"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(courseId))
                .andExpect(jsonPath("$[0].credit").value(3))
                .andExpect(jsonPath("$[0].grade", nullValue()));

        Course saved = courseRepository.findByIdAndIsDeletedFalse(courseId).orElseThrow();
        assertThat(saved.getGrade()).isNull();
        assertThat(saved.getCredit()).isEqualTo(3);
    }

    @Test
    void semesterSummary_excludesUngradedCourseFromGpaAndEarnedCredits() throws Exception {
        String semester = "미입력-평점제외";
        Long gradedCourseId = createCourse(semester, "자료구조", 3);
        createCourse(semester, "운영체제", 3);

        updateGrade(gradedCourseId, """
                { "letterGrade": "A+", "credit": 3, "isMajor": true }
                """);

        mockMvc.perform(get("/api/grades/summary").param("semester", semester))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.semester").value(semester))
                .andExpect(jsonPath("$.totalGpa").value(4.5))
                .andExpect(jsonPath("$.totalEarnedCredits").value(3.0));
    }

    @Test
    void semesterSummary_whenOnlyUngradedCoursesExist_returnsZeroGpaAndZeroCredits() throws Exception {
        String semester = "미입력-단독요약";
        createCourse(semester, "알고리즘", 3);

        mockMvc.perform(get("/api/grades/summary").param("semester", semester))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.semester").value(semester))
                .andExpect(jsonPath("$.totalGpa").value(0.0))
                .andExpect(jsonPath("$.totalEarnedCredits").value(0.0));
    }

    @Test
    void updateGradeOnUngradedCourse_reflectsNewGradeInSemesterSummary() throws Exception {
        String semester = "미입력-성적입력";
        Long firstCourseId = createCourse(semester, "자료구조", 3);

        mockMvc.perform(get("/api/grades/summary").param("semester", semester))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalGpa").value(0.0))
                .andExpect(jsonPath("$.totalEarnedCredits").value(0.0));

        mockMvc.perform(patch("/api/courses/{id}/grade", firstCourseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "letterGrade": "B+", "credit": 3, "isMajor": true }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.grade").value("B+"));

        mockMvc.perform(get("/api/grades/summary").param("semester", semester))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalGpa").value(3.5))
                .andExpect(jsonPath("$.totalEarnedCredits").value(3.0));

        Long secondCourseId = createCourse(semester, "알고리즘", 3);

        mockMvc.perform(get("/api/grades/summary").param("semester", semester))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalGpa").value(3.5))
                .andExpect(jsonPath("$.totalEarnedCredits").value(3.0));

        mockMvc.perform(patch("/api/courses/{id}/grade", secondCourseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "letterGrade": "A+", "credit": 3, "isMajor": false }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.grade").value("A+"));

        mockMvc.perform(get("/api/grades/summary").param("semester", semester))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalGpa").value(4.0))
                .andExpect(jsonPath("$.totalEarnedCredits").value(6.0));
    }

    @Test
    void updateGradeWithNullLetterGrade_revertsToUngradedAndExcludesFromSummary() throws Exception {
        String semester = "미입력-null되돌림";
        Long firstCourseId = createCourse(semester, "자료구조", 3);
        Long secondCourseId = createCourse(semester, "네트워크", 3);

        updateGrade(firstCourseId, """
                { "letterGrade": "A+", "credit": 3, "isMajor": true }
                """);
        updateGrade(secondCourseId, """
                { "letterGrade": "B0", "credit": 3, "isMajor": false }
                """);

        mockMvc.perform(get("/api/grades/summary").param("semester", semester))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalGpa").value(3.75))
                .andExpect(jsonPath("$.totalEarnedCredits").value(6.0));

        mockMvc.perform(patch("/api/courses/{id}/grade", secondCourseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "letterGrade": null, "credit": 3, "isMajor": false }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(secondCourseId))
                .andExpect(jsonPath("$.grade", nullValue()));

        mockMvc.perform(get("/api/grades/summary").param("semester", semester))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalGpa").value(4.5))
                .andExpect(jsonPath("$.totalEarnedCredits").value(3.0));

        mockMvc.perform(patch("/api/courses/{id}/grade", firstCourseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "letterGrade": null, "credit": 3, "isMajor": true }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(firstCourseId))
                .andExpect(jsonPath("$.grade", nullValue()));

        mockMvc.perform(get("/api/grades/summary").param("semester", semester))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalGpa").value(0.0))
                .andExpect(jsonPath("$.totalEarnedCredits").value(0.0));

        mockMvc.perform(get("/api/courses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].grade", nullValue()))
                .andExpect(jsonPath("$[1].grade", nullValue()));
    }

    @Test
    void updateGradeWithOmittedLetterGrade_revertsToUngradedAndExcludesFromSummary() throws Exception {
        String semester = "미입력-생략되돌림";
        Long firstCourseId = createCourse(semester, "운영체제", 3);
        Long secondCourseId = createCourse(semester, "데이터베이스", 3);

        updateGrade(firstCourseId, """
                { "letterGrade": "A+", "credit": 3, "isMajor": true }
                """);
        updateGrade(secondCourseId, """
                { "letterGrade": "C0", "credit": 3, "isMajor": true }
                """);

        mockMvc.perform(get("/api/grades/summary").param("semester", semester))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalGpa").value(3.25))
                .andExpect(jsonPath("$.totalEarnedCredits").value(6.0));

        mockMvc.perform(patch("/api/courses/{id}/grade", secondCourseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "credit": 3, "isMajor": true }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(secondCourseId))
                .andExpect(jsonPath("$.grade", nullValue()));

        mockMvc.perform(get("/api/grades/summary").param("semester", semester))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalGpa").value(4.5))
                .andExpect(jsonPath("$.totalEarnedCredits").value(3.0));

        Course reverted = courseRepository.findByIdAndIsDeletedFalse(secondCourseId).orElseThrow();
        assertThat(reverted.getGrade()).isNull();
    }

    @Test
    void updateCourseCredit_reflectsChangedCreditAndPreservesWhenOmitted() throws Exception {
        String semester = "학점-수정반영";
        Long courseId = createCourse(semester, "소프트웨어공학", 3);

        mockMvc.perform(patch("/api/courses/{id}", courseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "credit": 2 }
                                """))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(courseId))
                .andExpect(jsonPath("$.title").value("소프트웨어공학"))
                .andExpect(jsonPath("$.credit").value(2))
                .andExpect(jsonPath("$.grade", nullValue()));

        mockMvc.perform(get("/api/courses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(courseId))
                .andExpect(jsonPath("$[0].credit").value(2));

        mockMvc.perform(patch("/api/courses/{id}", courseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "title": "소프트웨어공학개론" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("소프트웨어공학개론"))
                .andExpect(jsonPath("$.credit").value(2));
    }

    private Long createCourse(String semester, String title, int credit) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/courses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(courseCreateJson(semester, title, credit)))
                .andExpect(status().isCreated())
                .andReturn();
        return extractId(result);
    }

    private void updateGrade(Long courseId, String requestBody) throws Exception {
        mockMvc.perform(patch("/api/courses/{id}/grade", courseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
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
