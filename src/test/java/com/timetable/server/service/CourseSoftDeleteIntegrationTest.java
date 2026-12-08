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
import org.springframework.test.web.servlet.ResultActions;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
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
class CourseSoftDeleteIntegrationTest {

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
    void deletedCourse_returns404OnUpdateDeleteAndGradeUpdate() throws Exception {
        Long courseId = createCourse("1학년 1학기", "자료구조");

        mockMvc.perform(delete("/api/courses/{id}", courseId))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        expectCourseNotFound(
                mockMvc.perform(patch("/api/courses/{id}", courseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(courseJson("1학년 1학기", "수정된 과목")))
        );

        expectCourseNotFound(
                mockMvc.perform(delete("/api/courses/{id}", courseId))
        );

        expectCourseNotFound(
                mockMvc.perform(patch("/api/courses/{id}/grade", courseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "letterGrade": "A+",
                                  "credit": 3,
                                  "isMajor": true
                                }
                                """))
        );
    }

    @Test
    void deletedCourse_isExcludedFromCourseListResponse() throws Exception {
        Long activeId = createCourse("1학년 1학기", "운영체제");
        Long deletedId = createCourse("1학년 1학기", "자료구조");

        mockMvc.perform(delete("/api/courses/{id}", deletedId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/courses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(activeId))
                .andExpect(jsonPath("$[0].title").value("운영체제"));
    }

    @Test
    void repositoryFindByIdAndIsDeletedFalse_returnsActiveAndExcludesDeletedOrMissing() throws Exception {
        Long activeId = createCourse("1학년 1학기", "알고리즘");
        Long deletedId = createCourse("1학년 1학기", "컴퓨터구조");

        mockMvc.perform(delete("/api/courses/{id}", deletedId))
                .andExpect(status().isNoContent());

        Optional<Course> activeCourse = courseRepository.findByIdAndIsDeletedFalse(activeId);
        Optional<Course> deletedCourse = courseRepository.findByIdAndIsDeletedFalse(deletedId);
        Optional<Course> missingCourse = courseRepository.findByIdAndIsDeletedFalse(999_999L);

        assertThat(activeCourse).isPresent();
        assertThat(activeCourse.get().getTitle()).isEqualTo("알고리즘");
        assertThat(deletedCourse).isEmpty();
        assertThat(missingCourse).isEmpty();
    }

    @Test
    void repositoryFindAllByIsDeletedFalse_excludesDeletedCoursesAndReturnsEmptyWhenAllDeleted() throws Exception {
        Long firstId = createCourse("1학년 1학기", "자료구조");
        Long secondId = createCourse("1학년 2학기", "데이터베이스");

        mockMvc.perform(delete("/api/courses/{id}", firstId))
                .andExpect(status().isNoContent());

        List<Course> remaining = courseRepository.findAllByIsDeletedFalse();
        assertThat(remaining).extracting(Course::getId).containsExactly(secondId);

        mockMvc.perform(delete("/api/courses/{id}", secondId))
                .andExpect(status().isNoContent());

        assertThat(courseRepository.findAllByIsDeletedFalse()).isEmpty();
    }

    @Test
    void repositoryFindBySemesterAndIsDeletedFalse_excludesDeletedCoursesInSemester() throws Exception {
        Long activeId = createCourse("2학년 1학기", "네트워크");
        Long deletedId = createCourse("2학년 1학기", "소프트웨어공학");
        createCourse("2학년 2학기", "컴파일러");

        mockMvc.perform(delete("/api/courses/{id}", deletedId))
                .andExpect(status().isNoContent());

        List<Course> semesterCourses = courseRepository.findBySemesterAndIsDeletedFalse("2학년 1학기");
        assertThat(semesterCourses).extracting(Course::getId).containsExactly(activeId);

        mockMvc.perform(delete("/api/courses/{id}", activeId))
                .andExpect(status().isNoContent());

        assertThat(courseRepository.findBySemesterAndIsDeletedFalse("2학년 1학기")).isEmpty();
    }

    private Long createCourse(String semester, String title) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/courses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(courseJson(semester, title)))
                .andExpect(status().isCreated())
                .andReturn();

        String body = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        Matcher matcher = ID_FIELD_PATTERN.matcher(body);
        assertThat(matcher.find()).as("생성 응답에 id 필드가 있어야 합니다: %s", body).isTrue();
        return Long.parseLong(matcher.group(1));
    }

    private String courseJson(String semester, String title) {
        return """
                {
                  "semester": "%s",
                  "title": "%s",
                  "professor": "홍길동",
                  "room": "공학관 101",
                  "isOnline": false,
                  "credit": 3,
                  "times": [
                    { "dayOfWeek": 0, "timeStart": 1, "timeEnd": 2 }
                  ]
                }
                """.formatted(semester, title);
    }

    private void expectCourseNotFound(ResultActions actions) throws Exception {
        actions
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("COURSE_NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("과목을 찾을 수 없습니다."))
                .andExpect(jsonPath("$.*", hasSize(2)));
    }
}
