package edu.swe431.registration;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Enrolls students in courses for one semester and keeps every course's roster. */
public final class EnrollmentService {
    public static final int CAPACITY = 50;

    private final Semester currentSemester;
    private final EligibilityChecker eligibilityChecker = new EligibilityChecker();
    // Course code to the IDs of its enrolled students, in enrollment order.
    private final Map<String, Set<String>> rosters = new HashMap<>();
    // Course code to the course, so a student's credits can be added up.
    private final Map<String, Course> courses = new HashMap<>();

    public EnrollmentService(Semester currentSemester) {
        if (currentSemester == null) {
            throw new IllegalArgumentException("Current semester must not be null.");
        }
        this.currentSemester = currentSemester;
    }

    /**
     * Enrolls a student, stopping at the first check that fails. Decisions (for the control-flow graph):
     * D1 student == null, D2 course == null, D3 already enrolled, D4 not eligible, D5 course full.
     */
    public EnrollmentResult enroll(Student student, Course course) {
        if (student == null) {                                                   // D1
            throw new IllegalArgumentException("Student must not be null.");
        }
        if (course == null) {                                                    // D2
            throw new IllegalArgumentException("Course must not be null.");
        }
        if (isEnrolled(student.id(), course.code())) {                           // D3
            return EnrollmentResult.of(EnrollmentResult.Outcome.DUPLICATE_ENROLLMENT);
        }
        EligibilityResult eligibility = eligibilityChecker.checkEligibility(
                student, course, currentSemester, currentCredits(student.id()));
        if (!eligibility.eligible()) {                                           // D4
            return EnrollmentResult.notEligible(eligibility.reason());
        }
        if (isFull(course.code())) {                                             // D5
            return EnrollmentResult.of(EnrollmentResult.Outcome.COURSE_FULL);
        }
        courses.putIfAbsent(course.code(), course);
        rosters.computeIfAbsent(course.code(), code -> new LinkedHashSet<>()).add(student.id());
        return EnrollmentResult.of(EnrollmentResult.Outcome.ENROLLED);
    }

    public boolean isEnrolled(String studentId, String courseCode) {
        return rosters.getOrDefault(courseCode, Set.of()).contains(studentId);
    }

    public boolean isFull(String courseCode) {
        return getEnrolledCount(courseCode) >= CAPACITY;
    }

    public int getEnrolledCount(String courseCode) {
        return rosters.getOrDefault(courseCode, Set.of()).size();
    }

    public List<String> getEnrolledIds(String courseCode) {
        return List.copyOf(rosters.getOrDefault(courseCode, Set.of()));
    }

    /** Total credits of the courses the student is enrolled in. Waitlisted courses do not count. */
    public int currentCredits(String studentId) {
        int total = 0;
        for (Map.Entry<String, Set<String>> roster : rosters.entrySet()) {
            if (roster.getValue().contains(studentId)) {
                total += courses.get(roster.getKey()).credits();
            }
        }
        return total;
    }
}
