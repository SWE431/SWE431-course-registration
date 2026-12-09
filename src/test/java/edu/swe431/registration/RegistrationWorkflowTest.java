package edu.swe431.registration;

import org.junit.jupiter.api.Test;

import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static edu.swe431.registration.EnrollmentResult.Outcome.COURSE_FULL;
import static edu.swe431.registration.EnrollmentResult.Outcome.ENROLLED;
import static edu.swe431.registration.EnrollmentResult.Outcome.NOT_ELIGIBLE;
import static edu.swe431.registration.WithdrawalService.Outcome.WITHDRAWN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegistrationWorkflowTest {
    private static final Course SWE431 = course("SWE431", 6);
    private static final Department SOFTWARE = new Department("Software Engineering",
            Set.of("SWE431", "SWE101", "SWE102", "SWE103"));
    private final EnrollmentService enrollments = new EnrollmentService(Semester.FALL);

    @Test
    void rejectsConflictingCourseCreditsBeforeChangingTheRoster() {
        Student target = student(900);
        assertEquals(ENROLLED, enrollments.enroll(student(1), SWE431).outcome());
        fillCreditLimit(target);

        assertThrows(IllegalArgumentException.class,
                () -> enrollments.enroll(target, course("SWE431", 0)));

        assertEquals(30, enrollments.currentCredits(target.id()));
        assertEquals(1, enrollments.getEnrolledCount("SWE431"));
        assertTrue(enrollments.nextWaitlistedStudent("SWE431").isEmpty());
    }

    @Test
    void withdrawalAndPromotionUseTheSameCourseAndCurrentCreditRules() {
        for (int i = 1; i <= EnrollmentService.CAPACITY; i++) {
            assertEquals(ENROLLED, enrollments.enroll(student(i), SWE431).outcome());
        }
        Student head = student(900);
        Student next = student(901);
        assertEquals(COURSE_FULL, enrollments.enroll(head, SWE431).outcome());
        assertEquals(COURSE_FULL, enrollments.enroll(next, SWE431).outcome());
        assertEquals(0, enrollments.currentCredits(head.id()));
        fillCreditLimit(head);

        WithdrawalService withdrawals = new WithdrawalService(enrollments);
        assertEquals(WITHDRAWN, withdrawals.withdraw(student(1).id(), "SWE431"));
        assertEquals(0, enrollments.currentCredits(student(1).id()));

        assertThrows(IllegalArgumentException.class,
                () -> enrollments.promoteNext(head, course("SWE431", 0)));
        EnrollmentResult refused = enrollments.promoteNext(head, SWE431).orElseThrow();
        assertEquals(NOT_ELIGIBLE, refused.outcome());
        assertEquals(Reason.CREDIT_LIMIT_EXCEEDED, refused.reason());
        assertFalse(enrollments.isEnrolled(head.id(), "SWE431"));
        assertEquals(head.id(), enrollments.nextWaitlistedStudent("SWE431").orElseThrow());
        assertTrue(enrollments.promoteNext(next, SWE431).isEmpty());
        assertEquals(EnrollmentService.CAPACITY - 1, enrollments.getEnrolledCount("SWE431"));

        assertTrue(enrollments.cancelWaitlistEntry(head.id(), "SWE431"));
        assertEquals(ENROLLED, enrollments.promoteNext(next, SWE431).orElseThrow().outcome());
        assertEquals(6, enrollments.currentCredits(next.id()));
        assertEquals(EnrollmentService.CAPACITY, enrollments.getEnrolledCount("SWE431"));
        assertTrue(enrollments.nextWaitlistedStudent("SWE431").isEmpty());
    }

    private void fillCreditLimit(Student student) {
        for (String code : Set.of("SWE101", "SWE102", "SWE103")) {
            assertEquals(ENROLLED, enrollments.enroll(student, course(code, 10)).outcome());
        }
    }

    private static Course course(String code, int credits) {
        return new Course(code, 1, Semester.FALL, credits, Set.of());
    }

    private static Student student(int suffix) {
        return new Student(String.format(Locale.ROOT, "23%07d", suffix), SOFTWARE, 2, Map.of());
    }
}
