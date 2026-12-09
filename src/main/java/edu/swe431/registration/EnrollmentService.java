package edu.swe431.registration;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Enrolls students in courses for one semester and keeps every course's roster. */
public final class EnrollmentService {
    public static final int CAPACITY = 50;

    private final Semester currentSemester;
    private final EligibilityChecker eligibilityChecker = new EligibilityChecker();
    private final WaitlistService waitlists = new WaitlistService();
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
     * D1 null student, D2 null course, D3 duplicate, D4 ineligible, D5 full,
     * D6 another student is first in the waitlist.
     * @throws IllegalArgumentException if an argument is null or its course definition conflicts
     *         with the one already recorded for that code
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
        requireConsistentCourse(course);
        EligibilityResult eligibility = eligibilityChecker.checkEligibility(
                student, course, currentSemester, currentCredits(student.id()));
        if (!eligibility.eligible()) {                                           // D4
            return EnrollmentResult.notEligible(eligibility.reason());
        }
        if (isFull(course.code())) {                                             // D5
            waitlists.addToWaitlist(course.code(), student.id());
            return EnrollmentResult.of(EnrollmentResult.Outcome.COURSE_FULL);
        }
        if (nextWaitlistedStudent(course.code()).filter(id -> !id.equals(student.id())).isPresent()) {
            waitlists.addToWaitlist(course.code(), student.id());
            return EnrollmentResult.of(EnrollmentResult.Outcome.WAITLISTED);
        }
        courses.putIfAbsent(course.code(), course);
        rosters.computeIfAbsent(course.code(), code -> new LinkedHashSet<>()).add(student.id());
        waitlists.removeFromWaitlist(course.code(), student.id());
        return EnrollmentResult.of(EnrollmentResult.Outcome.ENROLLED);
    }

    private void requireConsistentCourse(Course course) {
        Course registered = courses.get(course.code());
        if (registered != null && !registered.equals(course)) {
            throw new IllegalArgumentException("Conflicting definition for course " + course.code() + ".");
        }
    }

    /** Read the queue head without changing the roster or waitlist. */
    public Optional<String> nextWaitlistedStudent(String courseCode) {
        return waitlists.getNextStudent(courseCode);
    }

    /**
     * Try enrolling the current queue head with their current student record.
     * Empty means the supplied student is not the current head. A refused
     * enrollment leaves the queue unchanged; it never skips the head.
     */
    public Optional<EnrollmentResult> promoteNext(Student student, Course course) {
        if (student == null || course == null) {
            throw new IllegalArgumentException("Student and course must not be null.");
        }
        return nextWaitlistedStudent(course.code())
                .filter(student.id()::equals)
                .map(id -> enroll(student, course));
    }

    /** Cancel a queued entry without modifying the roster. */
    public boolean cancelWaitlistEntry(String studentId, String courseCode) {
        return waitlists.removeFromWaitlist(courseCode, studentId);
    }

    /** Roster operation for the withdrawal workflow, which owns withdrawal policy. */
    boolean releaseSeat(String studentId, String courseCode) {
        RegistrationInputValidator.validateStudentId(studentId);
        RegistrationInputValidator.validateCourseCode(courseCode);
        Set<String> roster = rosters.get(courseCode);
        return roster != null && roster.remove(studentId);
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
