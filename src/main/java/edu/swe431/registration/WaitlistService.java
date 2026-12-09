package edu.swe431.registration;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class WaitlistService {

    // Each course has its own FIFO waitlist.
    private final Map<String, Deque<String>> waitlists = new HashMap<>();

    // Add a student to a course waitlist.
    public boolean addToWaitlist(String courseCode, String studentId) {
        validateInput(courseCode, studentId);

        Deque<String> queue = waitlists.computeIfAbsent(
                courseCode, key -> new ArrayDeque<>()
        );

        if (queue.contains(studentId)) {
            return false;
        }

        queue.addLast(studentId);
        return true;
    }

    // Get the next student without removing them.
    public Optional<String> getNextStudent(String courseCode) {
        validateCourseCode(courseCode);

        Deque<String> queue = waitlists.get(courseCode);

        if (queue == null || queue.isEmpty()) {
            return Optional.empty();
        }

        return Optional.of(queue.peekFirst());
    }

    // Remove a specific student from a course waitlist.
    public boolean removeFromWaitlist(String courseCode, String studentId) {
        validateInput(courseCode, studentId);

        Deque<String> queue = waitlists.get(courseCode);

        if (queue == null) {
            return false;
        }

        boolean removed = queue.remove(studentId);

        if (queue.isEmpty()) {
            waitlists.remove(courseCode);
        }

        return removed;
    }

    // Check whether a student is waiting for a course.
    public boolean isWaiting(String courseCode, String studentId) {
        validateInput(courseCode, studentId);

        Deque<String> queue = waitlists.get(courseCode);

        return queue != null && queue.contains(studentId);
    }

    // Return an immutable snapshot of the waitlist.
    public List<String> getWaitlist(String courseCode) {
        validateCourseCode(courseCode);

        Deque<String> queue = waitlists.get(courseCode);

        if (queue == null) {
            return List.of();
        }

        return List.copyOf(queue);
    }

    // Get the number of waiting students.
    public int getWaitlistSize(String courseCode) {
        validateCourseCode(courseCode);

        Deque<String> queue = waitlists.get(courseCode);

        return queue == null ? 0 : queue.size();
    }

    private void validateInput(String courseCode, String studentId) {
        validateCourseCode(courseCode);
        RegistrationInputValidator.validateStudentId(studentId);
    }

    private void validateCourseCode(String courseCode) {
        RegistrationInputValidator.validateCourseCode(courseCode);
    }
}
