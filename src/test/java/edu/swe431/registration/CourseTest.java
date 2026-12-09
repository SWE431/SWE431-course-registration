package edu.swe431.registration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** A course is worth 0 to 10 credits and belongs to year 1 to 4 of the curriculum. */
class CourseTest {
    private static Course courseWith(int year, int credits) {
        return new Course("SWE201", year, Semester.FALL, credits, Set.of());
    }

    // Regression: a -1 credit course made a student already at 31 credits eligible,
    // because 31 + (-1) = 30 passed the 30-credit limit.
    @Test
    void rejectsNegativeCreditCourseThatBypassedCreditLimit() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> courseWith(2, -1));
        assertEquals("Course credits must be between 0 and 10.", exception.getMessage());
    }

    // Regression: a year 0 course passed the year rule for every student.
    @Test
    void rejectsYearZeroCourse() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> courseWith(0, 6));
        assertEquals("Course year must be between 1 and 4.", exception.getMessage());
    }

    // 0 allows courses such as orientation. 10 is the highest value a single course may have.
    @ParameterizedTest
    @ValueSource(ints = {0, 10})
    void acceptsCreditBoundaries(int credits) {
        assertDoesNotThrow(() -> courseWith(2, credits));
    }

    // 11 is the first value above the maximum.
    @Test
    void rejectsCreditsAboveTen() {
        assertThrows(IllegalArgumentException.class, () -> courseWith(2, 11));
    }

    // The curriculum covers four years, so 1 and 4 are the lowest and highest course years.
    @ParameterizedTest
    @ValueSource(ints = {1, 4})
    void acceptsYearBoundaries(int year) {
        assertDoesNotThrow(() -> courseWith(year, 6));
    }

    // 5 is the first year after the four-year curriculum.
    @Test
    void rejectsYearAfterCurriculum() {
        assertThrows(IllegalArgumentException.class, () -> courseWith(5, 6));
    }

    // The code is checked with Member 1's validator, so a missing or lowercase code is rejected.
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"swe201"})
    void rejectsMalformedCode(String code) {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new Course(code, 2, Semester.FALL, 6, Set.of()));
        assertEquals("Course code must contain uppercase ASCII letters or digits"
                + " with optional single periods or hyphens between groups.", exception.getMessage());
    }
}
