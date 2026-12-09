package edu.swe431.registration;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static edu.swe431.registration.EnrollmentResult.Outcome.COURSE_FULL;
import static edu.swe431.registration.EnrollmentResult.Outcome.ENROLLED;
import static edu.swe431.registration.EnrollmentResult.Outcome.NOT_ELIGIBLE;
import static edu.swe431.registration.EnrollmentResult.Outcome.WAITLISTED;
import static edu.swe431.registration.WithdrawalService.Outcome.NOT_ENROLLED;
import static edu.swe431.registration.WithdrawalService.Outcome.WITHDRAWN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Member 4: course withdrawal. Paths P1 to P4 are in the README. */
class WithdrawalTest {
    private static final Department SOFTWARE = new Department("Software Engineering",
            Set.of("SWE431", "SWE101", "SWE102", "SWE103", "SWE104", "SWE105"));
    private static final Course SWE431 = sixCreditCourse("SWE431");
    private static final String TARGET_ID = "239999999";

    private EnrollmentService enrollments;
    private WithdrawalService withdrawals;

    @BeforeEach
    void setUp() {
        enrollments = new EnrollmentService(Semester.FALL);
        withdrawals = new WithdrawalService(enrollments);
    }

    private static Course sixCreditCourse(String code) {
        return new Course(code, 1, Semester.FALL, 6, Set.of());
    }

    private static Student student(String id) {
        return new Student(id, SOFTWARE, 2, Map.of());
    }

    private static String fillerId(int number) {
        return String.format(Locale.ROOT, "23%07d", number);
    }

    private void fillSwe431() {
        for (int i = 0; i < EnrollmentService.CAPACITY; i++) {
            assertEquals(ENROLLED, enrollments.enroll(student(fillerId(i)), SWE431).outcome());
        }
    }

    // T1 (path P4): an enrolled student withdraws. The seat and the course's credits are released.
    @Test
    void enrolledStudentWithdraws_releasesSeatAndCredits() {
        enrollments.enroll(student(TARGET_ID), SWE431);

        assertEquals(WITHDRAWN, withdrawals.withdraw(TARGET_ID, "SWE431"));
        assertFalse(enrollments.isEnrolled(TARGET_ID, "SWE431"));
        assertEquals(0, enrollments.getEnrolledCount("SWE431"));
        assertEquals(0, enrollments.currentCredits(TARGET_ID));
    }

    // T2 (path P3): the student is not in the roster, so nothing changes.
    @Test
    void studentNotEnrolled_isRejectedAndNothingChanges() {
        enrollments.enroll(student(fillerId(0)), SWE431);

        assertEquals(NOT_ENROLLED, withdrawals.withdraw(TARGET_ID, "SWE431"));
        assertEquals(1, enrollments.getEnrolledCount("SWE431"));
        assertTrue(enrollments.isEnrolled(fillerId(0), "SWE431"));
    }

    // T3 (path P3): nobody has ever enrolled in the course, so it has no roster yet.
    @Test
    void courseWithNoRoster_isNotEnrolled() {
        assertEquals(NOT_ENROLLED, withdrawals.withdraw(TARGET_ID, "SWE431"));
        assertEquals(0, enrollments.getEnrolledCount("SWE431"));
    }

    // T4 (regression, path P3): withdrawing twice. The second request finds no seat to release.
    // Fails if withdraw ignores releaseSeat's result and always reports WITHDRAWN (see README).
    @Test
    void regression_secondWithdrawalMustReportNotEnrolled() {
        enrollments.enroll(student(TARGET_ID), SWE431);

        assertEquals(WITHDRAWN, withdrawals.withdraw(TARGET_ID, "SWE431"));
        assertEquals(NOT_ENROLLED, withdrawals.withdraw(TARGET_ID, "SWE431"));
        assertEquals(0, enrollments.getEnrolledCount("SWE431"));
    }

    // T5: a student who is only waitlisted holds no seat. They keep their waitlist position.
    @Test
    void waitlistedOnlyStudent_isNotEnrolledAndKeepsQueuePosition() {
        fillSwe431();
        assertEquals(COURSE_FULL, enrollments.enroll(student(TARGET_ID), SWE431).outcome());

        assertEquals(NOT_ENROLLED, withdrawals.withdraw(TARGET_ID, "SWE431"));
        assertEquals(TARGET_ID, enrollments.nextWaitlistedStudent("SWE431").orElseThrow());
        assertEquals(EnrollmentService.CAPACITY, enrollments.getEnrolledCount("SWE431"));
    }

    // T6: capacity boundary 50 -> 49. The freed seat goes to the waitlist head, not to a newcomer,
    // and withdrawal itself promotes nobody.
    @Test
    void withdrawalFromFullCourse_freedSeatGoesToWaitlistHead() {
        fillSwe431();
        assertEquals(COURSE_FULL, enrollments.enroll(student(TARGET_ID), SWE431).outcome());

        assertEquals(WITHDRAWN, withdrawals.withdraw(fillerId(0), "SWE431"));
        assertEquals(EnrollmentService.CAPACITY - 1, enrollments.getEnrolledCount("SWE431"));
        assertFalse(enrollments.isFull("SWE431"));
        assertFalse(enrollments.isEnrolled(TARGET_ID, "SWE431"));
        assertEquals(TARGET_ID, enrollments.nextWaitlistedStudent("SWE431").orElseThrow());

        assertEquals(WAITLISTED, enrollments.enroll(student("238888888"), SWE431).outcome());
        assertEquals(ENROLLED, enrollments.promoteNext(student(TARGET_ID), SWE431).orElseThrow().outcome());
        assertTrue(enrollments.isFull("SWE431"));
    }

    // T7: credits released by a withdrawal let a request through that the credit limit refused before.
    @Test
    void withdrawalFreesCreditsForAnotherCourse() {
        Student target = student(TARGET_ID);
        for (String code : new String[] {"SWE431", "SWE101", "SWE102", "SWE103", "SWE104"}) {
            assertEquals(ENROLLED, enrollments.enroll(target, sixCreditCourse(code)).outcome());
        }
        EnrollmentResult refused = enrollments.enroll(target, sixCreditCourse("SWE105"));
        assertEquals(NOT_ELIGIBLE, refused.outcome());
        assertEquals(Reason.CREDIT_LIMIT_EXCEEDED, refused.reason());

        assertEquals(WITHDRAWN, withdrawals.withdraw(TARGET_ID, "SWE101"));
        assertEquals(24, enrollments.currentCredits(TARGET_ID));
        assertEquals(ENROLLED, enrollments.enroll(target, sixCreditCourse("SWE105")).outcome());
        assertEquals(30, enrollments.currentCredits(TARGET_ID));
    }

    // T8: withdrawal affects only the named course.
    @Test
    void withdrawalLeavesOtherEnrollmentsUntouched() {
        enrollments.enroll(student(TARGET_ID), SWE431);
        enrollments.enroll(student(TARGET_ID), sixCreditCourse("SWE101"));

        assertEquals(WITHDRAWN, withdrawals.withdraw(TARGET_ID, "SWE431"));
        assertTrue(enrollments.isEnrolled(TARGET_ID, "SWE101"));
        assertEquals(6, enrollments.currentCredits(TARGET_ID));
    }

    // T9: a student who withdrew may enroll again through the normal checks.
    @Test
    void studentMayReEnrollAfterWithdrawal() {
        enrollments.enroll(student(TARGET_ID), SWE431);
        assertEquals(WITHDRAWN, withdrawals.withdraw(TARGET_ID, "SWE431"));

        assertEquals(ENROLLED, enrollments.enroll(student(TARGET_ID), SWE431).outcome());
        assertEquals(6, enrollments.currentCredits(TARGET_ID));
    }

    // T10 (path P1): a missing or malformed student ID is rejected and no seat is released.
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"23000000", "2300000000", "23000A000", " 239999999"})
    void invalidStudentId_throws(String studentId) {
        enrollments.enroll(student(TARGET_ID), SWE431);

        assertThrows(IllegalArgumentException.class, () -> withdrawals.withdraw(studentId, "SWE431"));
        assertTrue(enrollments.isEnrolled(TARGET_ID, "SWE431"));
    }

    // T11 (path P2): a missing or malformed course code is rejected and no seat is released.
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"swe431", "SWE431 ", "-SWE431"})
    void invalidCourseCode_throws(String courseCode) {
        enrollments.enroll(student(TARGET_ID), SWE431);

        assertThrows(IllegalArgumentException.class, () -> withdrawals.withdraw(TARGET_ID, courseCode));
        assertTrue(enrollments.isEnrolled(TARGET_ID, "SWE431"));
    }

    // T12: the service cannot be created without an enrollment service.
    @Test
    void nullEnrollmentService_throws() {
        assertThrows(IllegalArgumentException.class, () -> new WithdrawalService(null));
    }
}
