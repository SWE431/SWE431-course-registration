package edu.swe431.registration;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class WaitlistAndPromotionTest {

    private WaitlistService waitlistService;

    @BeforeEach
    void setUp() {
        waitlistService = new WaitlistService();
    }

    @Test
    void addsStudentToWaitlist() {
        assertTrue(waitlistService.addToWaitlist("CS101", "230000001"));
        assertTrue(waitlistService.isWaiting("CS101", "230000001"));
    }

    @Test
    void rejectsDuplicateStudent() {
        waitlistService.addToWaitlist("CS101", "230000001");

        assertFalse(waitlistService.addToWaitlist("CS101", "230000001"));
        assertEquals(1, waitlistService.getWaitlistSize("CS101"));
    }

    @Test
    void preservesFifoOrder() {
        waitlistService.addToWaitlist("CS101", "230000001");
        waitlistService.addToWaitlist("CS101", "230000002");
        waitlistService.addToWaitlist("CS101", "230000003");

        assertEquals(
                List.of("230000001", "230000002", "230000003"),
                waitlistService.getWaitlist("CS101")
        );
    }

    @Test
    void returnsFirstStudentWithoutRemovingThem() {
        waitlistService.addToWaitlist("CS101", "230000001");

        assertEquals(
                Optional.of("230000001"),
                waitlistService.getNextStudent("CS101")
        );

        assertEquals(1, waitlistService.getWaitlistSize("CS101"));
    }

    @Test
    void removingFirstStudentKeepsTheNextStudentAtTheHead() {
        waitlistService.addToWaitlist("CS101", "230000001");
        waitlistService.addToWaitlist("CS101", "230000002");

        assertTrue(waitlistService.removeFromWaitlist("CS101", "230000001"));

        assertEquals(
                Optional.of("230000002"),
                waitlistService.getNextStudent("CS101")
        );
    }

    @Test
    void returnsEmptyWhenWaitlistIsEmpty() {
        assertEquals(Optional.empty(),
                waitlistService.getNextStudent("CS101"));
    }

    @Test
    void removesStudentFromWaitlist() {
        waitlistService.addToWaitlist("CS101", "230000001");

        assertTrue(waitlistService.removeFromWaitlist(
                "CS101", "230000001"));

        assertFalse(waitlistService.isWaiting(
                "CS101", "230000001"));
    }

    @Test
    void returnsFalseWhenRemovingUnknownStudent() {
        assertFalse(waitlistService.removeFromWaitlist(
                "CS101", "230000001"));
    }

    @Test
    void maintainsSeparateWaitlistsForDifferentCourses() {
        waitlistService.addToWaitlist("CS101", "230000001");
        waitlistService.addToWaitlist("CS102", "230000002");

        assertEquals(1, waitlistService.getWaitlistSize("CS101"));
        assertEquals(1, waitlistService.getWaitlistSize("CS102"));
    }

    @Test
    void returnsEmptyListForUnknownCourse() {
        assertEquals(List.of(),
                waitlistService.getWaitlist("CS999"));
    }

    @Test
    void returnsCorrectWaitlistSize() {
        waitlistService.addToWaitlist("CS101", "230000001");
        waitlistService.addToWaitlist("CS101", "230000002");

        assertEquals(2, waitlistService.getWaitlistSize("CS101"));
    }

    @Test
    void rejectsNullStudentId() {
        assertThrows(IllegalArgumentException.class,
                () -> waitlistService.addToWaitlist("CS101", null));
    }

    @Test
    void rejectsBlankCourseCode() {
        assertThrows(IllegalArgumentException.class,
                () -> waitlistService.addToWaitlist(" ", "230000001"));
    }

    @Test
    void rejectsMalformedInputsWithoutChangingExistingQueue() {
        waitlistService.addToWaitlist("MED150-C4", "230000001");
        assertThrows(IllegalArgumentException.class,
                () -> waitlistService.addToWaitlist(" MED150-C4 ", "230000002"));
        assertThrows(IllegalArgumentException.class,
                () -> waitlistService.addToWaitlist("MED150-C4", "23000000"));
        assertThrows(IllegalArgumentException.class,
                () -> waitlistService.getNextStudent("med150-c4"));
        assertEquals(List.of("230000001"), waitlistService.getWaitlist("MED150-C4"));
    }
}
