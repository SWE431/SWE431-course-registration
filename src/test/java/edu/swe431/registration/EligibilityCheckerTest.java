package edu.swe431.registration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.params.provider.Arguments.arguments;

/** Expected results cite rules C1 to C6 and decision table columns R1 to R7 in the README. */
class EligibilityCheckerTest {
    private static final Department SOFTWARE =
            new Department("Software Engineering", Set.of("SWE101", "SWE201", "SWE301", "SWE401"));
    private static final Student SECOND_YEAR = secondYearWith(Map.of("SWE101", Grade.CC));
    private static final Course SWE201 = new Course("SWE201", 2, Semester.FALL, 6, Set.of("SWE101"));
    private static final EligibilityResult ELIGIBLE = new EligibilityResult(true, null);

    private final EligibilityChecker checker = new EligibilityChecker();

    private static Student secondYearWith(Map<String, Grade> completedCourses) {
        return new Student("230000001", SOFTWARE, 2, completedCourses);
    }

    private static EligibilityResult refused(Reason reason) {
        return new EligibilityResult(false, reason);
    }

    static Stream<Arguments> decisionTable() {
        Course outsideCurriculum = new Course("MED150", 2, Semester.FALL, 6, Set.of());
        Course springCourse = new Course("SWE201", 2, Semester.SPRING, 6, Set.of("SWE101"));
        Course fourthYearCourse = new Course("SWE401", 4, Semester.FALL, 6, Set.of());
        Student alreadyPassed = secondYearWith(Map.of("SWE101", Grade.CC, "SWE201", Grade.AA));
        Student noCompletedCourses = secondYearWith(Map.of());

        return Stream.of(
                arguments("R1", SECOND_YEAR, outsideCurriculum, 0, refused(Reason.NOT_IN_CURRICULUM)),
                arguments("R2", SECOND_YEAR, springCourse, 0, refused(Reason.NOT_OFFERED_THIS_SEMESTER)),
                arguments("R3", SECOND_YEAR, fourthYearCourse, 0, refused(Reason.FUTURE_YEAR_COURSE)),
                arguments("R4", alreadyPassed, SWE201, 0, refused(Reason.ALREADY_PASSED)),
                arguments("R5", noCompletedCourses, SWE201, 0, refused(Reason.MISSING_PREREQUISITES)),
                arguments("R6", SECOND_YEAR, SWE201, 30, refused(Reason.CREDIT_LIMIT_EXCEEDED)),
                arguments("R7", SECOND_YEAR, SWE201, 12, ELIGIBLE));
    }

    @ParameterizedTest(name = "{0}: {4}")
    @MethodSource("decisionTable")
    void followsEachDecisionTableColumn(
            String column, Student student, Course course, int currentCredits, EligibilityResult expected) {
        assertEquals(expected, checker.checkEligibility(student, course, Semester.FALL, currentCredits));
    }

    // C6: the limit is inclusive, so 24 + 6 = 30 is allowed.
    @Test
    void allowsExactlyThirtyCredits() {
        assertEquals(ELIGIBLE, checker.checkEligibility(SECOND_YEAR, SWE201, Semester.FALL, 24));
    }

    // C6: 25 + 6 = 31 is the first total over the limit.
    @Test
    void refusesThirtyOneCredits() {
        assertEquals(refused(Reason.CREDIT_LIMIT_EXCEEDED),
                checker.checkEligibility(SECOND_YEAR, SWE201, Semester.FALL, 25));
    }

    // C4: BB is the lowest grade that blocks a retake. CB is the next grade down.
    @ParameterizedTest
    @CsvSource({"BB, false, ALREADY_PASSED", "CB, true,"})
    void allowsRetakeOnlyBelowBb(Grade previousGrade, boolean eligible, Reason reason) {
        Student student = secondYearWith(Map.of("SWE101", Grade.CC, "SWE201", previousGrade));

        assertEquals(new EligibilityResult(eligible, reason),
                checker.checkEligibility(student, SWE201, Semester.FALL, 0));
    }

    // C5: DD is the lowest passing grade. FD is the next grade down and counts as failed.
    @ParameterizedTest
    @CsvSource({"DD, true,", "FD, false, MISSING_PREREQUISITES"})
    void requiresPassingGradeInPrerequisite(Grade prerequisiteGrade, boolean eligible, Reason reason) {
        Student student = secondYearWith(Map.of("SWE101", prerequisiteGrade));

        assertEquals(new EligibilityResult(eligible, reason),
                checker.checkEligibility(student, SWE201, Semester.FALL, 0));
    }

    // C3: a second-year student may take a first-year course but not a third-year one.
    @ParameterizedTest
    @CsvSource({"SWE101, 1, true,", "SWE301, 3, false, FUTURE_YEAR_COURSE"})
    void allowsEarlierYearsButNotTheNextYear(String code, int courseYear, boolean eligible, Reason reason) {
        Course course = new Course(code, courseYear, Semester.FALL, 6, Set.of());

        assertEquals(new EligibilityResult(eligible, reason),
                checker.checkEligibility(SECOND_YEAR, course, Semester.FALL, 0));
    }

    // Each request breaks two rules. The earlier rule is reported because checking stops there.
    // Covering every neighbouring pair fixes the whole order from C1 to C6.
    static Stream<Arguments> requestsBreakingTwoRules() {
        Course outsideCurriculumInSpring = new Course("MED150", 2, Semester.SPRING, 6, Set.of());
        Course fourthYearInSpring = new Course("SWE401", 4, Semester.SPRING, 6, Set.of());
        Course thirdYearCourse = new Course("SWE301", 3, Semester.FALL, 6, Set.of());
        Course outsideCurriculumWithPrerequisite = new Course("MED150", 2, Semester.FALL, 6, Set.of("MED100"));
        Student passedThirdYearCourse = secondYearWith(Map.of("SWE301", Grade.AA));
        Student passedWithoutPrerequisite = secondYearWith(Map.of("SWE201", Grade.AA));
        Student noCompletedCourses = secondYearWith(Map.of());

        return Stream.of(
                arguments("C1 and C2", SECOND_YEAR, outsideCurriculumInSpring, 0, Reason.NOT_IN_CURRICULUM),
                arguments("C2 and C3", SECOND_YEAR, fourthYearInSpring, 0, Reason.NOT_OFFERED_THIS_SEMESTER),
                arguments("C3 and C4", passedThirdYearCourse, thirdYearCourse, 0, Reason.FUTURE_YEAR_COURSE),
                arguments("C4 and C5", passedWithoutPrerequisite, SWE201, 0, Reason.ALREADY_PASSED),
                arguments("C5 and C6", noCompletedCourses, SWE201, 30, Reason.MISSING_PREREQUISITES),
                arguments("C1 and C5", SECOND_YEAR, outsideCurriculumWithPrerequisite, 0, Reason.NOT_IN_CURRICULUM));
    }

    @ParameterizedTest(name = "{0}: {4}")
    @MethodSource("requestsBreakingTwoRules")
    void reportsOnlyTheFirstBrokenRule(
            String brokenRules, Student student, Course course, int currentCredits, Reason expected) {
        assertEquals(refused(expected),
                checker.checkEligibility(student, course, Semester.FALL, currentCredits));
    }

    // Contract: a missing object is invalid input, not an ineligible student.
    static Stream<Arguments> nullInputs() {
        return Stream.of(
                arguments(null, SWE201, Semester.FALL, "Student must not be null."),
                arguments(SECOND_YEAR, null, Semester.FALL, "Course must not be null."),
                arguments(SECOND_YEAR, SWE201, null, "Current semester must not be null."));
    }

    @ParameterizedTest(name = "{3}")
    @MethodSource("nullInputs")
    void rejectsNullInputs(Student student, Course course, Semester semester, String message) {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> checker.checkEligibility(student, course, semester, 0));
        assertEquals(message, exception.getMessage());
    }

    // Contract: -1 is the first invalid total.
    @Test
    void rejectsNegativeCurrentCredits() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> checker.checkEligibility(SECOND_YEAR, SWE201, Semester.FALL, -1));
        assertEquals("Current credits must not be negative.", exception.getMessage());
    }

    // Contract: 0 is valid because a student may have no current enrollments.
    @Test
    void acceptsZeroCurrentCredits() {
        assertEquals(ELIGIBLE, checker.checkEligibility(SECOND_YEAR, SWE201, Semester.FALL, 0));
    }
}
