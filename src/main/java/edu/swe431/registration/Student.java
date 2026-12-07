package edu.swe431.registration;

import java.util.Map;

/**
 * A student in year 1 to 7: the four curriculum years plus time for students who finish late.
 * {@code completedCourses} maps each course code to the student's best grade.
 */
public record Student(Department department, int year, Map<String, Grade> completedCourses) {
    public Student {
        if (year < 1 || year > 7) {
            throw new IllegalArgumentException("Student year must be between 1 and 7.");
        }
        completedCourses = Map.copyOf(completedCourses);
    }
}
