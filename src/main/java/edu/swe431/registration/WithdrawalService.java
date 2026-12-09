package edu.swe431.registration;

/**
 * Member 4: withdraws a student from a course they are enrolled in, using the
 * enrollment service's rosters. Withdrawal never promotes anyone: the caller
 * fills the freed seat with nextWaitlistedStudent and promoteNext.
 */
public final class WithdrawalService {
    /**
     * WITHDRAWN when the student's seat was released. NOT_ENROLLED when the
     * student held no seat in the course, including a student who is only
     * waitlisted; their waitlist position is kept.
     */
    public enum Outcome {
        WITHDRAWN,
        NOT_ENROLLED
    }

    private final EnrollmentService enrollments;

    public WithdrawalService(EnrollmentService enrollments) {
        if (enrollments == null) {
            throw new IllegalArgumentException("Enrollment service must not be null.");
        }
        this.enrollments = enrollments;
    }

    /**
     * Releases the student's seat in the course. Credits drop at once because
     * EnrollmentService adds them up from the rosters.
     *
     * @throws IllegalArgumentException if the student ID or course code is null or malformed
     */
    public Outcome withdraw(String studentId, String courseCode) {
        // releaseSeat validates the student ID (D1) and course code (D2) first.
        if (enrollments.releaseSeat(studentId, courseCode)) {                    // D3
            return Outcome.WITHDRAWN;
        }
        return Outcome.NOT_ENROLLED;
    }
}
