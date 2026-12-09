package edu.swe431.registration;

import edu.swe431.registration.EnrollmentResult.Outcome;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Member 3: course capacity (50 seats) and duplicate enrollment. Paths P1 to P6 are in the README. */
class CapacityAndDuplicateTest {
    private static final Department SOFTWARE = new Department("Software Engineering",
            Set.of("SWE431", "SWE101", "SWE102", "SWE103", "SWE104", "SWE105"));
    private static final Course SWE431 = sixCreditCourse("SWE431");
    private static final String TARGET_ID = "239999999";

    private EnrollmentService service;

    @BeforeEach
    void setUp() {
        service = new EnrollmentService(Semester.FALL);
    }

    private static Course sixCreditCourse(String code) {
        return new Course(code, 1, Semester.FALL, 6, Set.of());
    }

    private static Student student(String id) {
        return new Student(id, SOFTWARE, 2, Map.of());
    }

    // Eligibility rule C4 refuses a student who already passed the course with BB or better.
    private static Student studentWhoPassed(String id, String courseCode) {
        return new Student(id, SOFTWARE, 2, Map.of(courseCode, Grade.AA));
    }

    private static String fillerId(int number) {
        return String.format("23%07d", number);
    }

    private void enrollOthers(int count) {
        for (int i = 0; i < count; i++) {
            assertEquals(Outcome.ENROLLED, service.enroll(student(fillerId(i)), SWE431).outcome());
        }
    }

    // T1 (path P6): valid input. The student is enrolled, the count goes up by 1 and their credits by 6.
    @Test
    void enrollInCourseWithSpace_succeeds() {
        EnrollmentResult result = service.enroll(student(TARGET_ID), SWE431);

        assertEquals(EnrollmentResult.of(Outcome.ENROLLED), result);
        assertEquals(1, service.getEnrolledCount("SWE431"));
        assertTrue(service.isEnrolled(TARGET_ID, "SWE431"));
        assertEquals(6, service.currentCredits(TARGET_ID));
    }

    // T2: boundary. With 49 enrolled, the 50th and last seat can still be taken.
    @Test
    void enrollIntoLastSeat_succeeds() {
        enrollOthers(49);

        assertEquals(Outcome.ENROLLED, service.enroll(student(TARGET_ID), SWE431).outcome());
        assertEquals(50, service.getEnrolledCount("SWE431"));
        assertTrue(service.isFull("SWE431"));
    }

    // T3 (path P5): boundary. The course is exactly full, so the next student is refused
    // and nothing changes for the course or the student.
    @Test
    void enrollIntoFullCourse_isRejected() {
        enrollOthers(50);

        assertEquals(Outcome.COURSE_FULL, service.enroll(student(TARGET_ID), SWE431).outcome());
        assertEquals(50, service.getEnrolledCount("SWE431"));
        assertFalse(service.isEnrolled(TARGET_ID, "SWE431"));
        assertEquals(0, service.currentCredits(TARGET_ID));
    }

    // T4 (path P3): invalid. The same student twice is refused, and neither the count nor their credits grow.
    @Test
    void duplicateEnrollment_isRejected() {
        service.enroll(student(TARGET_ID), SWE431);

        assertEquals(Outcome.DUPLICATE_ENROLLMENT, service.enroll(student(TARGET_ID), SWE431).outcome());
        assertEquals(1, service.getEnrolledCount("SWE431"));
        assertEquals(6, service.currentCredits(TARGET_ID));
    }

    // T5 (path P1): exception assertion. A null student must throw.
    @Test
    void nullStudent_throwsException() {
        assertThrows(IllegalArgumentException.class, () -> service.enroll(null, SWE431));
    }

    // T6 (path P2): exception assertion. A null course must throw.
    @Test
    void nullCourse_throwsException() {
        assertThrows(IllegalArgumentException.class, () -> service.enroll(student(TARGET_ID), null));
    }

    // T7: exception assertion. The service cannot check eligibility rule C2 without a semester.
    @Test
    void nullSemester_throwsException() {
        assertThrows(IllegalArgumentException.class, () -> new EnrollmentService(null));
    }

    // T8 (path P4): an ineligible student is refused with the eligibility reason and takes no seat.
    @Test
    void ineligibleStudent_isRejectedWithReason() {
        EnrollmentResult result = service.enroll(studentWhoPassed(TARGET_ID, "SWE431"), SWE431);

        assertEquals(EnrollmentResult.notEligible(Reason.ALREADY_PASSED), result);
        assertEquals(0, service.getEnrolledCount("SWE431"));
    }

    // T9: enroll adds up the credits of earlier enrollments for rule C6.
    // Five 6-credit courses make 30, so a sixth would make 36 and is refused.
    @Test
    void earlierEnrollmentsCountTowardCreditLimit() {
        for (String code : new String[] {"SWE101", "SWE102", "SWE103", "SWE104", "SWE105"}) {
            assertEquals(Outcome.ENROLLED, service.enroll(student(TARGET_ID), sixCreditCourse(code)).outcome());
        }

        assertEquals(30, service.currentCredits(TARGET_ID));
        assertEquals(EnrollmentResult.notEligible(Reason.CREDIT_LIMIT_EXCEEDED),
                service.enroll(student(TARGET_ID), SWE431));
    }

    // T10: parameterized boundary test around the 50 seats. 0 is an empty course,
    // 49 leaves the last seat and 50 is exactly full. The count never passes 50.
    @ParameterizedTest(name = "alreadyEnrolled={0} -> {1}, count {2}")
    @CsvSource({
            "0,  ENROLLED,    1",
            "49, ENROLLED,    50",
            "50, COURSE_FULL, 50"
    })
    void capacityBoundaries(int alreadyEnrolled, Outcome expected, int countAfter) {
        enrollOthers(alreadyEnrolled);

        assertEquals(expected, service.enroll(student(TARGET_ID), SWE431).outcome());
        assertEquals(countAfter, service.getEnrolledCount("SWE431"));
    }

    // T11: enrollment decision table. Conditions: A already enrolled, E eligible, F course full.
    // Checks stop at the first failure, so later conditions do not matter once one fails.
    @ParameterizedTest(name = "alreadyEnrolled={0}, eligible={1}, full={2} -> {3}")
    @CsvSource({
            "true,  true,  false, DUPLICATE_ENROLLMENT",
            "true,  true,  true,  DUPLICATE_ENROLLMENT",
            "false, false, false, NOT_ELIGIBLE",
            "false, false, true,  NOT_ELIGIBLE",
            "false, true,  true,  COURSE_FULL",
            "false, true,  false, ENROLLED"
    })
    void decisionTable(boolean alreadyEnrolled, boolean eligible, boolean full, Outcome expected) {
        Student target = eligible ? student(TARGET_ID) : studentWhoPassed(TARGET_ID, "SWE431");
        if (alreadyEnrolled) {
            service.enroll(target, SWE431);
        }
        int filler = 0;
        while (full && !service.isFull("SWE431")) {
            service.enroll(student(fillerId(filler++)), SWE431);
        }

        assertEquals(expected, service.enroll(target, SWE431).outcome());
    }

    // T12: REGRESSION TEST. Defect found earlier: isFull() used ">" instead of ">=",
    // so a full course accepted one extra student (the 51st in a 50-seat course).
    // With the defect this test FAILS (the result is ENROLLED and the count is 51).
    // After the fix (">=") it PASSES. Keep it in the suite.
    @Test
    void regression_fullCourseMustNotAcceptExtraStudent() {
        enrollOthers(50);

        assertEquals(Outcome.COURSE_FULL, service.enroll(student(TARGET_ID), SWE431).outcome());
        assertEquals(50, service.getEnrolledCount("SWE431"));
    }
}
