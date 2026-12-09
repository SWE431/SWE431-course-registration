package edu.swe431.registration;

/** Letter grades, declared from best to worst. {@link #isAtLeast} depends on this order. */
public enum Grade {
    AA, BA, BB, CB, CC, DC, DD, FD, FF;

    public boolean isAtLeast(Grade other) {
        return compareTo(other) <= 0;
    }
}
