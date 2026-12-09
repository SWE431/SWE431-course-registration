package edu.swe431.registration;

import java.util.Set;

/**
 * A course for year 1 to 4, worth 0 to 10 credits, offered in one semester.
 * {@code code} must match the course code syntax. {@code prerequisites} holds course codes.
 */
public record Course(String code, int year, Semester semester, int credits, Set<String> prerequisites) {
    public Course {
        RegistrationInputValidator.validateCourseCode(code);
        if (year < 1 || year > 4) {
            throw new IllegalArgumentException("Course year must be between 1 and 4.");
        }
        if (credits < 0 || credits > 10) {
            throw new IllegalArgumentException("Course credits must be between 0 and 10.");
        }
        prerequisites = Set.copyOf(prerequisites);
    }
}
