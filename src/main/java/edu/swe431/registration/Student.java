package edu.swe431.registration;

import java.util.Map;

/** A student in year 1 to 4. {@code completedCourses} maps each course code to the student's best grade. */
public record Student(Department department, int year, Map<String, Grade> completedCourses) {
    public Student {
        completedCourses = Map.copyOf(completedCourses);
    }
}
