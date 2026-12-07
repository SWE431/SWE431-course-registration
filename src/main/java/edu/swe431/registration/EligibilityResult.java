package edu.swe431.registration;

/** The outcome of an eligibility check. {@code reason} is null when the student is eligible. */
public record EligibilityResult(boolean eligible, Reason reason) {
    static EligibilityResult pass() {
        return new EligibilityResult(true, null);
    }

    static EligibilityResult fail(Reason reason) {
        return new EligibilityResult(false, reason);
    }
}
