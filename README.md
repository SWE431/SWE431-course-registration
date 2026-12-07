# SWE431-course-registration
SWE431 group project — a Java course registration system with JUnit 5 tests for student ID and course code validation, enrollment eligibility, prerequisites, capacity limits, duplicate enrollment, withdrawals, and waitlist promotion.

## Run the tests

With JDK 17 and Maven installed, run `mvn test` from the repository root. Maven prints the summary in the terminal. Surefire writes detailed text and XML reports to `target/surefire-reports/`.

## Member 1 · Faris

`RegistrationInputValidator` in `edu.swe431.registration` provides `validateStudentId(String)` and `validateCourseCode(String)`. Call both methods before changing registration state when adding the registration entry point.

- Student ID must be exactly nine ASCII digits. The first two digits are the last two digits of the university entry year. In the synthetic ID `230000000`, `23` represents 2023. The validator checks only the format and accepts any two-digit prefix.
- The provisional course code syntax is `[A-Z0-9]+(?:[.-][A-Z0-9]+)*`. Each nonempty group contains uppercase ASCII letters, ASCII digits, or both. A single period or hyphen may separate groups. This check validates syntax only. Course existence is a separate catalog check.
- Both methods throw `IllegalArgumentException` for null, empty, malformed, or padded input.

### Test design

Student ID examples are synthetic. The valid course code cases include eight observed codes and two synthetic one-character codes.

| Group | Student ID examples | Course code examples | Expected result and reason |
| --- | --- | --- | --- |
| Valid format | `230000000`, `000000000`, `990000000` | `DA529`, `CSR207`, `ECON301`, `IAED402`, `MED150-C4`, `METIK296`, `PREPB2-TR-16`, `PREPA1-GER.1`, `A`, `0` | Pass because each input matches its field's syntax. |
| One digit short or long | `23000000`, `2300000000` | | Throw because student IDs require exactly nine digits. |
| Invalid characters | `23000A000`, `23000000٧` | `da529`, `SWÉ431`, `SWE43١`, `MED150_C4` | Throw because the input contains characters outside the field's syntax. |
| Misplaced separators | | `-DA529`, `DA529.`, `MED150--C4`, `PREPA1..GER`, `MED150-.C4` | Throw because separators must appear individually between nonempty groups. |
| Missing or empty | `null`, `""` | `null`, `""` | Throw because both fields require a value. |
| Whitespace | `" 230000000"`, `"230000000 "`, `" "` | `" DA529"`, `"DA529 "`, `" "` | Throw because spaces are outside the allowed formats. |

## Member 2 · Ahmed

`EligibilityChecker` in `edu.swe431.registration` provides `checkEligibility(Student, Course, Semester, int currentCredits)`. It decides whether a student may enroll and changes no state. The caller adds up the credits of the student's current enrollments and passes the total as `currentCredits`. Waitlisted courses do not count.

The rules run in this order. The check stops at the first broken rule and returns only that reason.

| Rule | Passes when | Reason when broken |
| --- | --- | --- |
| C1 | The course code is in the curriculum of the student's department. | `NOT_IN_CURRICULUM` |
| C2 | The course is offered in the current semester. | `NOT_OFFERED_THIS_SEMESTER` |
| C3 | The course is for the student's year or an earlier year. | `FUTURE_YEAR_COURSE` |
| C4 | The student has not taken the course, or their best grade is below BB. | `ALREADY_PASSED` |
| C5 | The student's best grade in every prerequisite is DD or better. | `MISSING_PREREQUISITES` |
| C6 | `currentCredits` plus the course credits is 30 or less. | `CREDIT_LIMIT_EXCEEDED` |

An ineligible student is a normal result, not an exception. The method throws `IllegalArgumentException` for a null student, course, or semester, and for negative `currentCredits`.

### Enrollment decision table

A dash means the rule is not evaluated because an earlier one failed.

| | R1 | R2 | R3 | R4 | R5 | R6 | R7 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| C1 in curriculum | N | Y | Y | Y | Y | Y | Y |
| C2 offered this semester | – | N | Y | Y | Y | Y | Y |
| C3 current or earlier year | – | – | N | Y | Y | Y | Y |
| C4 allowed to take it | – | – | – | N | Y | Y | Y |
| C5 prerequisites passed | – | – | – | – | N | Y | Y |
| C6 credits ≤ 30 | – | – | – | – | – | N | Y |
| **Eligible** | No | No | No | No | No | No | Yes |

### Eligibility test design

| Group | Examples | Expected result and reason |
| --- | --- | --- |
| Decision table | One case for each of R1 to R7 | The reason for the broken rule, or eligible for R7. |
| Credit boundary | 24 + 6, 25 + 6 | 30 passes because the limit is inclusive. 31 breaks C6. |
| Retake boundary | Best grade `BB`, `CB` | `BB` breaks C4. `CB` is the next grade down and may be retaken. |
| Prerequisite boundary | Grade `DD`, `FD` | `DD` is the lowest passing grade. `FD` breaks C5. |
| Year boundary | First-year and third-year courses for a second-year student | The earlier year passes. The next year breaks C3. |
| Rule order | Requests that break two rules: each neighbouring pair from C1 to C6, plus C1 with C5 | Only the earlier rule is reported because checking stops there. |
| Invalid input | Null student, course, or semester; `-1` credits | Throw because the request itself is invalid. |
| Lowest valid credits | `0` credits | Eligible because a student may have no current enrollments. |

### Valid courses and students

`Course` and `Student` throw `IllegalArgumentException` when they are created with values outside these ranges, so the eligibility rules only ever see valid data.

| Field | Valid range | Reason |
| --- | --- | --- |
| `Course.credits` | 0 to 10 | 0 allows courses such as orientation. 10 is the most a single course may be worth. |
| `Course.year` | 1 to 4 | The curriculum covers four years. |
| `Student.year` | 1 to 7 | Four curriculum years plus time for students who finish late. 7 is the maximum study period. |

| Group | Examples | Expected result and reason |
| --- | --- | --- |
| Course credit boundaries | `-1`, `0`, `10`, `11` | `0` and `10` are created. `-1` and `11` throw because they are outside 0 to 10. |
| Course year boundaries | `0`, `1`, `4`, `5` | `1` and `4` are created. `0` and `5` throw because they are outside the four curriculum years. |
| Student year boundaries | `0`, `1`, `7`, `8` | `1` and `7` are created. `0` and `8` throw because they are outside the study period. |

### Regression test

A teammate found two defects in the first version, where `Course` accepted any values:

- A course worth `-1` credits made a student already at 31 credits eligible, because 31 + (−1) = 30 passed the credit limit.
- A course for year `0` passed the year rule (C3) for every student.

`CourseTest.rejectsNegativeCreditCourseThatBypassedCreditLimit` and `CourseTest.rejectsYearZeroCourse` reproduce them. They were written before the fix and failed against commit `cd9a613` with `Expected java.lang.IllegalArgumentException to be thrown, but nothing was thrown.` After the fix, they pass. The JUnit output from both runs is in [`docs/regression/`](docs/regression/).
