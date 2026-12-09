package edu.swe431.registration;

/** The outcome of an enrollment request. {@code reason} is set only when the outcome is {@code NOT_ELIGIBLE}. */
public record EnrollmentResult(Outcome outcome, Reason reason) {
    public enum Outcome {
        ENROLLED,
        DUPLICATE_ENROLLMENT,
        NOT_ELIGIBLE,
        COURSE_FULL,
        WAITLISTED
    }

    public EnrollmentResult {
        if ((outcome == Outcome.NOT_ELIGIBLE) != (reason != null)) {
            throw new IllegalArgumentException("A reason is required for NOT_ELIGIBLE and only for NOT_ELIGIBLE.");
        }
    }

    static EnrollmentResult of(Outcome outcome) {
        return new EnrollmentResult(outcome, null);
    }

    static EnrollmentResult notEligible(Reason reason) {
        return new EnrollmentResult(Outcome.NOT_ELIGIBLE, reason);
    }
}
