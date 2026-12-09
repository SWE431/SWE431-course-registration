package edu.swe431.registration;

import org.junit.jupiter.api.Test;

import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static edu.swe431.registration.EnrollmentResult.Outcome.*;
import static org.junit.jupiter.api.Assertions.*;

class WaitlistEnrollmentTest {
    private static final Course COURSE = new Course("CS101", 1, Semester.FALL, 3, Set.of());
    private static final Department DEPARTMENT = new Department("CS", Set.of(COURSE.code()));

    private final EnrollmentService service = new EnrollmentService(Semester.FALL);
    private final Student first = student(101);
    private final Student second = student(102);

    private static Student student(int n) {
        return new Student(String.format(Locale.ROOT, "230%06d", n), DEPARTMENT, 1, Map.of());
    }

    private void fillCourse() {
        for (int i = 0; i < EnrollmentService.CAPACITY; i++) {
            assertEquals(ENROLLED, service.enroll(student(i), COURSE).outcome());
        }
    }

    @Test
    void fullCourseQueuesOnceAndPromotesInOrderAfterASeatOpens() {
        fillCourse();
        assertEquals(COURSE_FULL, service.enroll(first, COURSE).outcome());
        assertEquals(COURSE_FULL, service.enroll(first, COURSE).outcome());
        assertEquals(COURSE_FULL, service.enroll(second, COURSE).outcome());
        assertEquals(0, service.currentCredits(first.id()));
        assertEquals(COURSE_FULL, service.promoteNext(first, COURSE).orElseThrow().outcome());
        assertEquals(first.id(), service.nextWaitlistedStudent(COURSE.code()).orElseThrow());

        assertTrue(service.releaseSeat(student(0).id(), COURSE.code()));
        assertEquals(WAITLISTED, service.enroll(student(103), COURSE).outcome());
        assertTrue(service.promoteNext(second, COURSE).isEmpty());
        assertEquals(ENROLLED, service.promoteNext(first, COURSE).orElseThrow().outcome());
        assertEquals(second.id(), service.nextWaitlistedStudent(COURSE.code()).orElseThrow());
        assertTrue(service.isEnrolled(first.id(), COURSE.code()));
        assertTrue(service.isFull(COURSE.code()));
        assertEquals(3, service.currentCredits(first.id()));
    }

    @Test
    void rechecksEligibilityAndDoesNotDropAnIneligibleHead() {
        fillCourse();
        service.enroll(first, COURSE);
        service.enroll(second, COURSE);
        assertTrue(service.releaseSeat(student(0).id(), COURSE.code()));

        Student nowIneligible = new Student(first.id(), DEPARTMENT, 1, Map.of(COURSE.code(), Grade.BB));
        EnrollmentResult outcome = service.promoteNext(nowIneligible, COURSE).orElseThrow();
        assertEquals(NOT_ELIGIBLE, outcome.outcome());
        assertEquals(Reason.ALREADY_PASSED, outcome.reason());
        assertFalse(service.isFull(COURSE.code()));
        assertEquals(first.id(), service.nextWaitlistedStudent(COURSE.code()).orElseThrow());
        assertTrue(service.cancelWaitlistEntry(first.id(), COURSE.code()));
        assertEquals(ENROLLED, service.promoteNext(second, COURSE).orElseThrow().outcome());
        assertTrue(service.nextWaitlistedStudent(COURSE.code()).isEmpty());
    }

    @Test
    void ineligibleStudentNeverEntersFullCourseQueue() {
        fillCourse();
        Student ineligible = new Student(first.id(), DEPARTMENT, 1, Map.of(COURSE.code(), Grade.AA));
        assertEquals(NOT_ELIGIBLE, service.enroll(ineligible, COURSE).outcome());
        assertTrue(service.nextWaitlistedStudent(COURSE.code()).isEmpty());
    }
}
