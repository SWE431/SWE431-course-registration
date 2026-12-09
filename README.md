# SWE431-course-registration
SWE431 group project — a Java course registration system with JUnit 5 tests for student ID and course code validation, enrollment eligibility, prerequisites, capacity limits, duplicate enrollment, withdrawals, and waitlist promotion.

## Run the tests

With JDK 17 and Maven installed, run `mvn test` from the repository root. Maven prints the summary in the terminal. Surefire writes detailed text and XML reports to `target/surefire-reports/`. JaCoCo writes a coverage report: open `target/site/jacoco/index.html` in a browser.

## Member 1 · Faris

`RegistrationInputValidator` in `edu.swe431.registration` provides `validateStudentId(String)` and `validateCourseCode(String)`. The course and student records, withdrawal, and waitlist operations share these validators.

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
| `Course.code` | Member 1's course code syntax | Checked with `RegistrationInputValidator.validateCourseCode`. |
| `Student.id` | Nine ASCII digits | Checked with `RegistrationInputValidator.validateStudentId`. |
| `Course.credits` | 0 to 10 | 0 allows courses such as orientation. 10 is the most a single course may be worth. |
| `Course.year` | 1 to 4 | The curriculum covers four years. |
| `Student.year` | 1 to 7 | Four curriculum years plus time for students who finish late. 7 is the maximum study period. |

| Group | Examples | Expected result and reason |
| --- | --- | --- |
| Course credit boundaries | `-1`, `0`, `10`, `11` | `0` and `10` are created. `-1` and `11` throw because they are outside 0 to 10. |
| Course year boundaries | `0`, `1`, `4`, `5` | `1` and `4` are created. `0` and `5` throw because they are outside the four curriculum years. |
| Student year boundaries | `0`, `1`, `7`, `8` | `1` and `7` are created. `0` and `8` throw because they are outside the study period. |
| Malformed code or ID | `null`, `""`, `swe201`, `23000000` | Throw because Member 1's validator rejects them. |

### Regression test

A teammate found two defects in the first version, where `Course` accepted any values:

- A course worth `-1` credits made a student already at 31 credits eligible, because 31 + (−1) = 30 passed the credit limit.
- A course for year `0` passed the year rule (C3) for every student.

`CourseTest.rejectsNegativeCreditCourseThatBypassedCreditLimit` and `CourseTest.rejectsYearZeroCourse` reproduce them. They were written before the fix and failed against commit `cd9a613` with `Expected java.lang.IllegalArgumentException to be thrown, but nothing was thrown.` After the fix, they pass. The JUnit output from both runs is in [`docs/regression/`](docs/regression/).

## Member 3 · Mahmoud

`EnrollmentService` in `edu.swe431.registration` enrolls students for one semester, given when the service is created: `new EnrollmentService(Semester.FALL)`. It keeps every course's roster as a map from course code to the IDs of its enrolled students, so it can add up a student's current credits for Member 2's credit rule.

`enroll(Student, Course)` returns an `EnrollmentResult(Outcome, Reason)`. A refusal is a normal result, not an exception. The checks run in this order and stop at the first failure.

| Check | Outcome when it fails |
| --- | --- |
| The student is not already enrolled in the course. | `DUPLICATE_ENROLLMENT` |
| `EligibilityChecker` finds the student eligible, using their current credits. | `NOT_ELIGIBLE`, with Member 2's `Reason` |
| The course has fewer than 50 students. | `COURSE_FULL`; an eligible student is added to the waitlist. |
| The waitlist is empty or the student is first. | `WAITLISTED`; the student joins or retains their position. |

If every check passes, the student is added to the roster and the outcome is `ENROLLED`. Every course has 50 seats (`EnrollmentService.CAPACITY`). A null student or course throws `IllegalArgumentException`, and so does a null semester when the service is created.

For non-duplicate requests, once a course code has been used for enrollment, its recorded
definition is fixed for the service. Enrollment and promotion reject conflicting definitions
before eligibility checks or any roster or waitlist change. Pass the same catalog course to
both operations so the credit check and roster always use the same values.

### Enrollment decision table

Conditions: A = already enrolled, E = eligible, F = course full, W = another student heads the waitlist. A dash means the condition is not evaluated because an earlier check decided the result.

| | R1 | R2 | R3 | R4 | R5 |
| --- | --- | --- | --- | --- | --- |
| A already enrolled | Y | N | N | N | N |
| E eligible | – | N | Y | Y | Y |
| F course full | – | – | Y | N | N |
| W another student heads the waitlist | – | – | – | Y | N |
| **Outcome** | `DUPLICATE_ENROLLMENT` | `NOT_ELIGIBLE` | `COURSE_FULL` | `WAITLISTED` | `ENROLLED` |

`CapacityAndDuplicateTest.decisionTable` covers each rule, and two more rows check the order: a duplicate in a full course, and an ineligible student in a full course.

### Control-flow graph and basis paths for `enroll`

Decisions: D1 `student == null`, D2 `course == null`, D3 already enrolled, D4 not eligible, D5 course full, D6 another student heads the waitlist.

```mermaid
flowchart TD
    S([Start]) --> D1{D1: student == null?}
    D1 -- yes --> N1[throw IllegalArgumentException] --> E([End])
    D1 -- no --> D2{D2: course == null?}
    D2 -- yes --> N2[throw IllegalArgumentException] --> E
    D2 -- no --> D3{D3: already enrolled?}
    D3 -- yes --> N3[return DUPLICATE_ENROLLMENT] --> E
    D3 -- no --> C[check eligibility] --> D4{D4: not eligible?}
    D4 -- yes --> N4[return NOT_ELIGIBLE with reason] --> E
    D4 -- no --> D5{D5: course full?}
    D5 -- yes --> N5[queue and return COURSE_FULL] --> E
    D5 -- no --> D6{D6: another student first?}
    D6 -- yes --> N8[queue and return WAITLISTED] --> E
    D6 -- no --> N6[add to roster and remove from queue] --> N7[return ENROLLED] --> E
```

Cyclomatic complexity V(G) = number of decisions + 1 = 6 + 1 = **7**, so there are 7 independent basis paths. The loop that adds up current credits is in its own method, `currentCredits`, and is not counted here.

| Path | Route | Feasible | Test |
| --- | --- | --- | --- |
| P1 | D1 yes | Yes | `nullStudent_throwsException` |
| P2 | D1 no, D2 yes | Yes | `nullCourse_throwsException` |
| P3 | D1–D2 no, D3 yes | Yes | `duplicateEnrollment_isRejected` |
| P4 | D1–D3 no, D4 yes | Yes | `ineligibleStudent_isRejectedWithReason` |
| P5 | D1–D4 no, D5 yes | Yes | `enrollIntoFullCourse_isRejected` |
| P6 | D1–D6 no | Yes | `enrollInCourseWithSpace_succeeds` |
| P7 | D1–D5 no, D6 yes | Yes | `fullCourseQueuesOnceAndPromotesInOrderAfterASeatOpens` |

All 7 basis paths for the decisions shown are feasible and covered. The separate course-definition guard is covered by `RegistrationWorkflowTest`.

### Capacity and duplicate test design

| Group | Examples | Expected result and reason |
| --- | --- | --- |
| Valid enrollment | A new student in an empty course | `ENROLLED`. The count goes up by 1 and the student's credits by the course's credits. |
| Capacity boundaries | 0, 49 and 50 students already enrolled | 0 and 49 give `ENROLLED`. 50 gives `COURSE_FULL` because the course is exactly full. The count never passes 50. |
| Duplicate | The same student twice | `DUPLICATE_ENROLLMENT`. The count and the student's credits do not change. |
| Not eligible | A student who already passed the course with AA | `NOT_ELIGIBLE` with `ALREADY_PASSED`, and no seat is taken. |
| Credits from earlier enrollments | Five 6-credit courses, then a sixth | The sixth gives `NOT_ELIGIBLE` with `CREDIT_LIMIT_EXCEEDED`, because 30 + 6 is over the limit. |
| Invalid input | Null student, course or semester | Throw because the request itself is invalid. |

### Regression test

- **Defect:** `isFull` was written as `getEnrolledCount(courseCode) > CAPACITY`, so a course with 50 students accepted a 51st.
- **Test:** `regression_fullCourseMustNotAcceptExtraStudent` fills 50 seats, then expects the 51st student to get `COURSE_FULL` and the count to stay 50.
- **With the defect:** the test fails, because the result is `ENROLLED` and the count is 51.
- **After the fix** (`>=`): the test passes. It stays in the final suite.
- **To demonstrate:** change `>=` to `>` in `EnrollmentService.isFull`, run `mvn test` and see the regression test fail, then change it back and run again.

## Member 4 · Course withdrawal

`WithdrawalService` in `edu.swe431.registration` withdraws students from courses. It is created from the semester's enrollment service, `new WithdrawalService(enrollments)`, and keeps no state of its own. It releases seats with the package-private `EnrollmentService.releaseSeat`.

`withdraw(String studentId, String courseCode)` returns a `WithdrawalService.Outcome`. A refusal is a normal result, not an exception.

| Check | Result when it fails |
| --- | --- |
| The student ID is nine ASCII digits. | Throws `IllegalArgumentException` (Member 1's validator). |
| The course code matches the course code syntax. | Throws `IllegalArgumentException` (Member 1's validator). |
| The student holds a seat in the course. | `NOT_ENROLLED`. Nothing changes. |

If every check passes, the student leaves the roster and the outcome is `WITHDRAWN`. Their credits drop at once, because `currentCredits` adds them up from the rosters. A null enrollment service throws `IllegalArgumentException`.

### Withdrawal, enrollment and the waitlist

- A student who is only waitlisted holds no seat, so they get `NOT_ENROLLED`, and their waitlist position is kept. Leaving the waitlist is `cancelWaitlistEntry` (Member 5).
- Withdrawal never promotes anyone. Promotion needs the waitlisted student's current record to recheck eligibility, and the system stores only IDs. After a withdrawal, the caller fills the seat with `nextWaitlistedStudent` and `promoteNext`.
- While students are waiting, a new request for the freed seat gets `WAITLISTED`, so nobody can jump the queue.
- A student who withdrew may enroll again through the normal `enroll` checks.

`RegistrationWorkflowTest` covers the full sequence with a changed student credit load:
withdraw, reject an ineligible queue head without skipping them, cancel that entry explicitly,
and promote the next eligible student to restore capacity.

### Withdrawal decision table

| | R1 | R2 | R3 | R4 |
| --- | --- | --- | --- | --- |
| V1 student ID valid | N | Y | Y | Y |
| V2 course code valid | – | N | Y | Y |
| S student holds a seat | – | – | N | Y |
| **Result** | throws | throws | `NOT_ENROLLED` | `WITHDRAWN` |

### Control-flow graph and basis paths for `withdraw`

D1 and D2 are the input checks that `releaseSeat` runs first. D3 is whether a seat was released.

```mermaid
flowchart TD
    S([Start]) --> D1{D1: student ID invalid?}
    D1 -- yes --> N1[throw IllegalArgumentException] --> E([End])
    D1 -- no --> D2{D2: course code invalid?}
    D2 -- yes --> N2[throw IllegalArgumentException] --> E
    D2 -- no --> D3{D3: seat released?}
    D3 -- no --> N3[return NOT_ENROLLED] --> E
    D3 -- yes --> N4[return WITHDRAWN] --> E
```

Cyclomatic complexity V(G) = 3 + 1 = **4**.

| Path | Route | Feasible | Test |
| --- | --- | --- | --- |
| P1 | D1 yes | Yes | `invalidStudentId_throws` |
| P2 | D1 no, D2 yes | Yes | `invalidCourseCode_throws` |
| P3 | D1–D2 no, D3 no | Yes | `studentNotEnrolled_isRejectedAndNothingChanges` |
| P4 | D1–D2 no, D3 yes | Yes | `enrolledStudentWithdraws_releasesSeatAndCredits` |

### Withdrawal test design

| Group | Examples | Expected result and reason |
| --- | --- | --- |
| Valid withdrawal | An enrolled student | `WITHDRAWN`. The count and the student's credits go down. |
| Not enrolled | Another student's course; a course nobody has enrolled in; withdrawing twice | `NOT_ENROLLED`, because there is no seat to release. |
| Waitlisted only | A student queued for a full course | `NOT_ENROLLED`. They stay at the head of the waitlist. |
| Capacity boundary | Withdrawal from a course with 50 students | 49 remain. A newcomer is `WAITLISTED`; the waitlist head is promoted to 50. |
| Credits | Withdrawal at 30 credits | Credits drop to 24, so a course refused with `CREDIT_LIMIT_EXCEEDED` is now accepted. |
| Isolation and re-enrollment | Two enrollments; withdrawal then enroll again | Only the named course changes. Re-enrolling gives `ENROLLED`. |
| Invalid input | Null, empty or malformed ID or code; null enrollment service | Throws, and no seat is released. |

## Member 5 · Waitlist and promotion

An eligible student who requests a full course joins its FIFO waitlist once.
Waitlisted courses do not count toward credits. When a seat opens, a new
enrollment request cannot jump ahead of the queue.

Use `nextWaitlistedStudent(courseCode)` to find the next student, then call
`promoteNext(student, course)` with their current student record. It rechecks
eligibility, duplicate enrollment and capacity; the student is removed from
the waitlist only after enrollment succeeds. If the head is no longer eligible,
the caller can resolve the issue or cancel that entry explicitly. Withdrawal
policy remains separate; the package-private `releaseSeat` roster operation
does not automatically promote anyone.
