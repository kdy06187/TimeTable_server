package com.timetable.server.entity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GradeTest {

    @Test
    void fromLetter_whenInvalidLetterGiven_throwsIllegalArgumentExceptionWithoutEchoingInput() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> Grade.fromLetter("ZZ")
        );

        assertNotNull(exception.getMessage());
        assertFalse(exception.getMessage().contains("ZZ"));
    }

    @Test
    void fromLetter_whenValidLetterAPlusGiven_returnsAPlusGrade() {
        assertEquals(Grade.A_PLUS, Grade.fromLetter("A+"));
    }
}
