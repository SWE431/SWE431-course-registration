package edu.swe431.registration;

import java.util.Set;

/** A course for year 1 to 4, offered in one semester. {@code prerequisites} holds course codes. */
public record Course(String code, int year, Semester semester, int credits, Set<String> prerequisites) {
    public Course {
        prerequisites = Set.copyOf(prerequisites);
    }
}
