package edu.swe431.registration;

/** Why a student may not enroll, in the order the rules are checked. */
public enum Reason {
    NOT_IN_CURRICULUM,
    NOT_OFFERED_THIS_SEMESTER,
    FUTURE_YEAR_COURSE,
    ALREADY_PASSED,
    MISSING_PREREQUISITES,
    CREDIT_LIMIT_EXCEEDED
}
