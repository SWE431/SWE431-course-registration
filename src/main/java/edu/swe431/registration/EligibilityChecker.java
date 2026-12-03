package edu.swe431.registration;

/** Decides whether a student may enroll in a course. Changes no state. */
public final class EligibilityChecker {
    private static final int MAX_CREDITS = 30;

    /**
     * Checks rules C1 to C6 in order and reports only the first one that fails.
     *
     * @param currentCredits total credits of the student's current enrollments, excluding waitlisted courses
     * @throws IllegalArgumentException if an object is null or {@code currentCredits} is negative
     */
    public EligibilityResult checkEligibility(
            Student student, Course course, Semester currentSemester, int currentCredits) {
        if (student == null) {
            throw new IllegalArgumentException("Student must not be null.");
        }
        if (course == null) {
            throw new IllegalArgumentException("Course must not be null.");
        }
        if (currentSemester == null) {
            throw new IllegalArgumentException("Current semester must not be null.");
        }
        if (currentCredits < 0) {
            throw new IllegalArgumentException("Current credits must not be negative.");
        }

        // C1
        if (!student.department().curriculum().contains(course.code())) {
            return EligibilityResult.fail(Reason.NOT_IN_CURRICULUM);
        }
        // C2
        if (course.semester() != currentSemester) {
            return EligibilityResult.fail(Reason.NOT_OFFERED_THIS_SEMESTER);
        }
        // C3
        if (course.year() > student.year()) {
            return EligibilityResult.fail(Reason.FUTURE_YEAR_COURSE);
        }
        // C4
        if (hasGradeOrBetter(student, course.code(), Grade.BB)) {
            return EligibilityResult.fail(Reason.ALREADY_PASSED);
        }
        // C5
        if (!hasPassedPrerequisites(student, course)) {
            return EligibilityResult.fail(Reason.MISSING_PREREQUISITES);
        }
        // C6, written as a subtraction so a huge currentCredits cannot overflow
        if (course.credits() > MAX_CREDITS - currentCredits) {
            return EligibilityResult.fail(Reason.CREDIT_LIMIT_EXCEEDED);
        }
        return EligibilityResult.pass();
    }

    private static boolean hasPassedPrerequisites(Student student, Course course) {
        return course.prerequisites().stream().allMatch(code -> hasGradeOrBetter(student, code, Grade.DD));
    }

    private static boolean hasGradeOrBetter(Student student, String courseCode, Grade minimum) {
        Grade grade = student.completedCourses().get(courseCode);
        return grade != null && grade.isAtLeast(minimum);
    }
}
