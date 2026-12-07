package edu.swe431.registration;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** A student may be in year 1 to 7: four curriculum years plus time for students who finish late. */
class StudentTest {
    private static final Department SOFTWARE = new Department("Software Engineering", Set.of("SWE201"));

    // 7 is the maximum study period, so 1 and 7 are the lowest and highest years.
    @ParameterizedTest
    @ValueSource(ints = {1, 7})
    void acceptsYearBoundaries(int year) {
        assertDoesNotThrow(() -> new Student(SOFTWARE, year, Map.of()));
    }

    // 0 is below the first year and 8 is past the maximum study period.
    @ParameterizedTest
    @ValueSource(ints = {0, 8})
    void rejectsYearsOutsideStudyPeriod(int year) {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new Student(SOFTWARE, year, Map.of()));
        assertEquals("Student year must be between 1 and 7.", exception.getMessage());
    }
}
