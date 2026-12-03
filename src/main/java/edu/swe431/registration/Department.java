package edu.swe431.registration;

import java.util.Set;

/** A department and the codes of every course in its curriculum. Departments may share courses. */
public record Department(String name, Set<String> curriculum) {
    public Department {
        curriculum = Set.copyOf(curriculum);
    }
}
