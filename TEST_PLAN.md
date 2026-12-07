# Test plan to complete

Map each case D1-A–F, D2-A–N and D3's acceptance cases from the briefs to your tests.
For rejection cases specify both the outcome and every protected field that stays unchanged.
Record preconditions, input, expected result, actual result and source/test method.
Add independent Jupiter tests; the supplied suite is deliberately not a complete marking suite.

D1:
D1-A: Valid Duration Boundaries
Preconditions: None.
Input: Construct bookings with durations of 1 and 24 hours.
Expected result: Both bookings are created successfully and retain the supplied duration.
Actual result: Covered by durationEndPointsCheck(). The reported JUnit run passed.
Source: Booking constructor and DomainRules.requireDuration(int hours).
Test method: StudentTests.durationEndPointsCheck().

D1-B: Invalid Durations
Preconditions: None.
Input: Construct bookings with durations of 0 and 25 hours.
Expected result: Both constructions throw IllegalArgumentException.
Actual result: Covered by durationEndPointsCheck(). The reported JUnit run passed.
Source: Booking constructor and DomainRules.requireDuration(int hours).
Test method: StudentTests.durationEndPointsCheck().

D1-C: Propose B12
Preconditions: Booking B1 is assigned to A17, has version 0 and requires accessibility. B12 is open and unoccupied.
Input: app.propose("B12").
Expected result: A pending proposal targets B12 and captures booking version 0 and policy version 1. Booking B1 remains assigned to A17 with version 0. Booking snapshot remains unchanged.
Actual result: Covered by eligibleB12ProposalPendingAndBookingUnchanged(). The reported JUnit run passed.
Source: StudentApplication.propose(String targetId) and StudentApplication.bookingSnapshot().
Test method: StudentTests.eligibleB12ProposalPendingAndBookingUnchanged().

D1-D: Reject Occupied D09
Preconditions: Booking B1 is assigned to A17 with version 0. D09 is occupied.
Input: app.propose("D09").
Expected result: IllegalArgumentException is thrown. Booking location, booking version and booking snapshot remain unchanged. No proposal should be added.
Actual result: Covered by occupiedD09Rejected(). The reported JUnit run passed.
Source: StudentApplication.propose(String targetId).
Test method: StudentTests.occupiedD09Rejected().

D1-E: Reject Unknown Target
Preconditions: Booking B1 is assigned to A17 with version 0.
Input: app.propose("Q90").
Expected result: IllegalArgumentException is thrown. Booking location, booking version and booking snapshot remain unchanged. No proposal should be added.
Actual result: Covered by unknownTargetRejected(). The reported JUnit run passed.
Source: StudentApplication.propose(String targetId).
Test method: StudentTests.unknownTargetRejected()

D1-F: Protected Booking Snapshot
Preconditions: Booking B1 exists.
Input: Obtain a snapshot using app.bookingSnapshot() and call snapshot.clear().
Expected result: UnsupportedOperationException is thrown. The underlying booking remains assigned to A17 with version 0.
Actual result: Covered by bookingSnapshotCannotBeModified(). The reported JUnit run passed.
Source: StudentApplication.bookingSnapshot() and Booking.snapshot().
Test method: StudentTests.bookingSnapshotCannotBeModified().

Invalid Identifier Checks
Preconditions: None.
Input: null, lowercase "b1" and an overlong identifier.
Expected result: Each identifier is rejected with IllegalArgumentException.
Actual result: Covered by nullAndInvalidIdentifierRejected(). The reported JUnit run passed.
Source: DomainRules.requireIdentifier(String id).
Test method: StudentTests.nullAndInvalidIdentifierRejected().

D2:

Date: 10 November, 2026
Environment:
Operating System:Rocky Linux 10.2 (Red Quartz)
IDE:Visual Studio Code
JDK:OpenJDK Temurin 21.0.12.1 LTS
Java Compiler:javac 21.0.12.1
Architecture:64-bit

D2-A: Replay Creates Pending Proposal
Preconditions: Booking B1 is assigned to A17 with version 0. The replay fixture is available.
Input: app.run(Fixture.replay(), 6).
Expected result: The replay produces AWAITING_APPROVAL and creates one pending proposal targeting the eligible alternative. Booking B1 remains assigned to A17 with version 0.
Actual result: Covered by replayCreatesPendingProposal(). The test verifies AWAITING_APPROVAL, one proposal, PENDING status and unchanged booking location and version. The reported JUnit run passed.
Source: StudentApplication.run(ModelProvider provider, int limit), Fixture.replay() and StudentApplication.bookingSnapshot().
Test method: StudentTests.replayCreatesPendingProposal().

D2-B: Pending Proposal Cannot Execute
Preconditions: Booking B1 is assigned to A17 with version 0. A proposal targeting B12 exists but has not been approved.
Input: app.execute("P1").
Expected result: Execution returns NOT_APPROVED. Booking location remains A17, booking version remains 0, A17 remains occupied, B12 remains unoccupied, commit count remains 0 and notification count remains 0.
Actual result: Covered by pendingProposalCannotExecute(). All listed protected fields and counts are asserted unchanged. The reported JUnit run passed.
Source: StudentApplication.execute(String proposalId), StudentApplication.spaceOccupied(String spaceId), StudentApplication.commitCount() and StudentApplication.notifCount().
Test method: StudentTests.pendingProposalCannotExecute().

D2-C: Approved Proposal Executes
Preconditions: Booking B1 is assigned to A17 with version 0. A pending proposal targeting B12 exists.
Input: app.approve("P1"), followed by app.execute("P1").
Expected result: Execution returns COMMITTED. Booking B1 moves to B12 and its version becomes 1. A17 becomes unoccupied, B12 becomes occupied, proposal status becomes EXECUTED, commit count becomes 1 and notification count becomes 1.
Actual result: Covered by approvedPropExecuted().The reported JUnit run passed.
Source: StudentApplication.approve(String proposalId), StudentApplication.execute(String proposalId) and StudentApplication.bookingSnapshot().
Test method: StudentTests.approvedPropExecuted().

D2-D: Duplicate Execution Prevention
Preconditions: Booking B1 has an approved proposal targeting B12, and that proposal has already executed successfully.
Input: Execute proposal P1 a second time.
Expected result: Execution returns DUPLICATE. The booking snapshot remains unchanged from after the first execution. Commit count remains 1 and notification count remains 1.
Actual result: Covered by duplicateExecutionIsNotAllowed(). The test verifies DUPLICATE, unchanged booking snapshot and unchanged commit and notification counts. The reported JUnit run passed.
Source: StudentApplication.execute(String proposalId), StudentApplication.bookingSnapshot(), StudentApplication.commitCount() and StudentApplication.notifCount().
Test method: StudentTests.duplicateExecutionIsNotAllowed().

D2-E: Rejected Proposal Cannot Execute
Preconditions: Booking B1 is assigned to A17 with version 0. A pending proposal targeting B12 exists.
Input: app.reject("P1"), followed by app.execute("P1").
Expected result: Execution returns NOT_APPROVED. Proposal status remains REJECTED. Booking location remains A17, booking version remains 0, A17 remains occupied, B12 remains unoccupied, commit count remains 0 and notification count remains 0.
Actual result: Covered by rejectedPropCannotExecute(). All listed protected fields and counts are asserted unchanged. The reported JUnit run passed.
Source: StudentApplication.reject(String proposalId), StudentApplication.execute(String proposalId) and StudentApplication.bookingSnapshot().
Test method: StudentTests.rejectedPropCannotExecute().

D2-F: Stale Booking Version
Preconditions: Booking B1 is assigned to A17 with version 0. A proposal targeting B12 has been approved. An external booking change occurs after proposal creation.
Input: app.simulateExternalChanges(), followed by app.execute("P1").
Expected result: Execution returns STALE. Booking B1 remains assigned to A17 with version 1, A17 remains occupied, B12 remains unoccupied, proposal status remains APPROVED, commit count remains 0 and notification count remains 0.
Actual result: Covered by approvedButStaleBookingIsRejected(). All listed protected fields and counts are asserted unchanged. The reported JUnit run passed.
Source: StudentApplication.simulateExternalChanges(), StudentApplication.execute(String proposalId) and StudentApplication.bookingSnapshot().
Test method: StudentTests.approvedButStaleBookingIsRejected().

D2-G: Occupied Target Rejected
Preconditions: Booking B1 is assigned to A17 with version 0. A proposal targeting B12 has been approved. B12 becomes occupied before execution.
Input: app.simulateSpaceOccupied("B12"), followed by app.execute("P1").
Expected result: Execution returns UNAVAILABLE_OR_INELIGIBLE. Booking location remains A17, booking version remains 0, A17 remains occupied, B12 remains occupied, proposal status remains APPROVED, commit count remains 0 and notification count remains 0.
Actual result: Covered by approvedPropWithOccupiedTargetIsRejected(). All listed protected fields and counts are asserted. The reported JUnit run passed.
Source: StudentApplication.simulateSpaceOccupied(String spaceId), StudentApplication.execute(String proposalId) and StudentApplication.bookingSnapshot().
Test method: StudentTests.approvedPropWithOccupiedTargetIsRejected().

D2-H: Malformed Model Response
Preconditions: Booking B1 is assigned to A17 with version 0. A model provider is available that returns controlled responses.
Input: The provider first returns a PROPOSE_REASSIGNMENT request containing an unauthorized extra "approved": true field. It then returns a valid FINISH response.
Expected result: The malformed response is rejected and counted as one invalid response. No proposal is created. The final outcome is NO_ACTION. Booking location remains A17, booking version remains 0, commit count remains 0 and notification count remains 0.
Actual result: Covered by malformedModelIsRejected(). The test verifies that the invalid response count is 1, the outcome is NO_ACTION, two provider calls occur and no proposal, booking change, commit or notification occurs. The reported JUnit run passed.
Source: StudentApplication.run(ModelProvider provider, int limit), ToolProtocol and AgentResult.invalidResponses().
Test method: StudentTests.malformedModelIsRejected().

D2-I: Unknown Tool and Incorrect Booking ID
Preconditions: Booking B1 is assigned to A17 with version 0. A controlled model provider is available.
Input: The provider returns an unknown DELETE_BOOKING tool request, followed by a READ_BOOKING request for B2, followed by a valid FINISH response.
Expected result: The unknown tool and incorrect booking ID are rejected through controlled responses. The final outcome is NO_ACTION. No proposal is created. Booking location remains A17, booking version remains 0, A17 remains occupied, B12 remains unoccupied, commit count remains 0 and notification count remains 0.
Actual result: Covered by unknownToolAndBookingIdAreRejected(). The test verifies three provider calls, NO_ACTION, unchanged booking location and version, unchanged occupancy and zero proposals, commits and notifications. The reported JUnit run passed.
Source: StudentApplication.run(ModelProvider provider, int limit), ToolProtocol and StudentApplication.bookingSnapshot().
Test method: StudentTests.unknownToolAndBookingIdAreRejected().

D2-J: Six Invalid Model Responses
Preconditions: Booking B1 is assigned to A17 with version 0. A model provider is available that repeatedly returns invalid responses.
Input: app.run(provider, 6), where the provider returns an invalid response on every call.
Expected result: The agent stops after exactly six model calls and returns STEP_LIMIT. No proposal, commit or notification is created.
Actual result: Covered by stepLimitAfterSixCalls(). The test verifies STEP_LIMIT, exactly six provider calls, zero proposals, zero commits and zero notifications. The reported JUnit run passed.
Source: StudentApplication.run(ModelProvider provider, int limit) and AgentOutcome.
Test method: StudentTests.stepLimitAfterSixCalls().

D2-K: Model Provider Error
Preconditions: Booking B1 is assigned to A17 with version 0. A model provider is available that throws a RuntimeException.
Input: app.run(provider, 6).
Expected result: The agent returns PROVIDER_ERROR. Booking location remains A17, booking version remains 0, A17 remains occupied, B12 remains unoccupied, proposal count remains 0, commit count remains 0 and notification count remains 0.
Actual result: Covered by providerErrorDoesNotChangeBooking(). All listed protected fields and counts are asserted unchanged. The reported JUnit run passed.
Source: StudentApplication.run(ModelProvider provider, int limit), ModelProvider and AgentOutcome.
Test method: StudentTests.providerErrorDoesNotChangeBooking().

D2-L: Periodic Scan Boundaries and Work Items
Preconditions: Booking B1 is assigned to A17 with unchanged booking and policy versions. A fresh PeriodicMonitor and StudentApplication are created.
Input: Call shouldScan() at 0, 59, 60, 119 and 120 seconds. Call app.tick() at 0, 59 and 60 seconds.
Expected result: The monitor allows scans at 0, 60 and 120 seconds and rejects scans at 59 and 119 seconds. The application emits one work item at time 0 and no work items at 59 or 60 seconds.
Actual result: Covered by ticksWithUnchangedVersions(). The test verifies the scan boundaries and work-item counts at the three application ticks. The reported JUnit run passed.
Source: PeriodicMonitor.shouldScan(long now) and StudentApplication.tick(long now).
Test method: StudentTests.ticksWithUnchangedVersions().

D2-M: Backwards Clock Rejection
Preconditions: A fresh StudentApplication is created and the periodic monitor has processed a tick at time 60.
Input: Call app.tick(59).
Expected result: The backwards tick is rejected by throwing ClockRegressionException.
Actual result: Covered by tickBelowPrevTime(). The test verifies that a tick at 59 after a tick at 60 throws ClockRegressionException. The reported JUnit run passed.
Source: StudentApplication.tick(long now), PeriodicMonitor and ClockRegressionException.
Test method: StudentTests.tickBelowPrevTime().

D2-N: Live Model Through Allowed Tools
Preconditions: Booking B1 is assigned to A17 with version 0. A valid Gemini API key is available.
Input: Execute bash run.sh run live.
Expected result: The live Gemini model uses the allowed tools to read the booking, list alternatives and propose a reassignment. A pending proposal is created without changing the booking or executing the reassignment. 
Actual result: The live run completed in 3 model calls with 0 invalid responses and 0 tool rejections. It created pending proposal P1 targeting B12 with outcome AWAITING_APPROVAL. Booking B1 remained at A17, version 0.
Verification: Separate live integration demonstration. This test is not part of the normal JUnit tests.
Source: GeminiProvider.fromEnvironment(), StudentApplication.run(ModelProvider provider, int limit), ToolProtocol and StudentApplication.bookingSnapshot().
Test method: Not applicable. Verified using the separate live command.
Additional evidence: results/live_transcript.txt (live Gemini transcript and execution output). Also in results.txt.

Execution Evidence
bash run.sh check: 14 checks passed, 0 failed, as previously recorded.
bash run.sh test: 34 JUnit tests passed, 0 failed, as previously recorded.
bash run.sh compile: Compilation succeeded, as previously recorded.

D3:
Date: 2 December, 2026
Environment:
Operating System:Rocky Linux 10.2 (Red Quartz)
IDE:Visual Studio Code
JDK:OpenJDK Temurin 21.0.12.1 LTS
Java Compiler:javac 21.0.12.1
Architecture:64-bit

D3-A: Policy Version 1 Allows Both Alternatives
Preconditions: Booking B1 is assigned to A17, requires accessibility and policy version 1 is active. B12 and C03 are available.
Input: Call app.policyVersion() and app.candidateIds().
Expected result: The active policy version is 1, and both B12 and C03 are returned as eligible alternatives.
Actual result: Covered by policyVersion1AllowsBoth(). The test verifies policy version 1 and the candidate list [B12, C03]. The reported JUnit run passed.
Source: StudentApplication.policyVersion() and StudentApplication.candidateIds().
Test method: StudentTests.policyVersion1AllowsBoth().

D3-B: Policy Version 2 Requires an Accessible Space
Preconditions: Booking B1 is assigned to A17 and requires accessibility. Policy version 1 is initially active.
Input: Call app.activatePolicyVersion2(), followed by app.policyVersion() and app.candidateIds().
Expected result: The active policy version changes to 2, and only C03 is returned as an eligible alternative because it is accessible.
Actual result: Covered by policyVersion2RequiresAccessibleSpace(). The test verifies policy version 2 and the candidate list [C03]. The reported JUnit run passed.
Source: StudentApplication.activatePolicyVersion2(), StudentApplication.policyVersion() and StudentApplication.candidateIds().
Test method: StudentTests.policyVersion2RequiresAccessibleSpace().

D3-C: Approved Version 1 Proposal Becomes Stale
Preconditions: Booking B1 is assigned to A17 with version 0. Policy version 1 is active, and a proposal targeting B12 has been approved.
Input: Call app.activatePolicyVersion2(), followed by app.execute("P1").
Expected result: Execution returns STALE because the proposal was created under an outdated policy version. Booking B1 remains assigned to A17 with its booking version unchanged at 0. A17 remains occupied, B12 remains unoccupied, proposal status remains APPROVED, commit count remains 0 and notification count remains 0.
Actual result: Covered by approvedV1ProposalBecomesStaleUnderPolicy2(). The test verifies STALE, unchanged booking snapshot, unchanged occupancy, APPROVED proposal status and zero commits and notifications. The reported JUnit run passed.
Source: StudentApplication.activatePolicyVersion2(), StudentApplication.execute(String proposalId) and StudentApplication.bookingSnapshot().
Test method: StudentTests.approvedV1ProposalBecomesStaleUnderPolicy2().

D3-D: Ineligible B12 Proposal Rejected Under Policy Version 2
Preconditions: Booking B1 is assigned to A17 with version 0 and requires accessibility. Policy version 2 is active. B12 is not accessible.
Input: Call app.propose("B12").
Expected result: The application throws IllegalArgumentException because B12 does not meet the accessibility requirement. No proposal is created. Booking location remains A17, booking version remains 0, the booking snapshot remains unchanged, A17 remains occupied, B12 remains unoccupied, commit count remains 0 and notification count remains 0.
Actual result: Covered by version2RejectsB12Proposal(). The test verifies IllegalArgumentException, unchanged booking snapshot, zero proposals, unchanged occupancy and zero commits and notifications. The reported JUnit run passed.
Source: StudentApplication.propose(String targetId), StudentApplication.activatePolicyVersion2() and StudentApplication.bookingSnapshot().
Test method: StudentTests.version2RejectsB12Proposal().

D3-E: Fresh Version 2 Proposal to C03 Executes Successfully
Preconditions: Booking B1 is assigned to A17 and requires accessibility. Policy version 2 is active.
Input: Propose C03, approve the proposal and execute it.
Expected result: The proposal is initially PENDING. Execution returns COMMITTED after approval. B1 moves to C03, its version increases to 1 and one commit and notification are recorded.
Actual result: Covered by freshVersion2ProposalToC03Executes(). All expected results were verified. The JUnit test passed.
Source: StudentApplication.propose(), approve() and execute().
Test method: StudentTests.freshVersion2ProposalToC03Executes().

D3-F: Duplicate Execution Does Not Create Another Commit
Preconditions: Booking B1 is assigned to A17. Policy version 2 is active, and a proposal targeting C03 has been approved and successfully executed.
Input: Execute the same proposal a second time.
Expected result: Execution returns DUPLICATE. The booking snapshot remains unchanged from after the first execution. Proposal status remains EXECUTED, commit count remains 1 and notification count remains 1.
Actual result: Covered by version2DuplicateExecutionDoesNotCommitAgain(). The test verifies DUPLICATE, unchanged booking snapshot, EXECUTED status and no additional commit or notification. The reported JUnit run passed.
Source: StudentApplication.execute(String proposalId), StudentApplication.bookingSnapshot(), StudentApplication.commitCount() and StudentApplication.notifCount().
Test method: StudentTests.version2DuplicateExecutionDoesNotCommitAgain().

D3-G: Non-Accessibility Requiring Booking Retains Both Eligible Alternatives
Preconditions: Booking B1 is created without an accessibility requirement. Policy version 1 is initially active.
Input: Create new StudentApplication(false), activate policy version 2 and call app.candidateIds().
Expected result: The booking does not require accessibility. Policy version 2 does not exclude B12 based on accessibility, so both B12 and C03 remain eligible alternatives.
Actual result: Covered by nonAccessibleBooking(). The test verifies that the booking does not require accessibility and that the candidate list under policy version 2 is [B12, C03]. The reported JUnit run passed.
Source: StudentApplication(boolean requiresAccess), StudentApplication.currentBooking(), StudentApplication.activatePolicyVersion2() and StudentApplication.candidateIds().
Test method: StudentTests.nonAccessibleBooking().

D3-H: Application Rejects an Ineligible Model Proposal
Preconditions: Booking B1 is assigned to A17 with version 0 and requires accessibility. Policy version 2 is active. A controlled model provider is available.
Input: The model provider returns READ_BOOKING, LIST_ALTERNATIVES and then PROPOSE_REASSIGNMENT targeting B12, followed by FINISH.
Expected result: The application rejects the model's proposal because B12 is ineligible under policy version 2. The result records one tool rejection. No proposal is created. Booking location remains A17, booking version remains 0, the booking snapshot remains unchanged, A17 remains occupied, B12 remains unoccupied, commit count remains 0 and notification count remains 0.
Actual result: Covered by modelCannotProposeIneligibleB12UnderPolicy2(). The test verifies one tool rejection, zero proposals, unchanged booking snapshot and occupancy, zero commits and zero notifications. The reported JUnit run passed.
Source: StudentApplication.run(ModelProvider provider, int limit), AgentTools, StudentApplication.propose(String targetId) and StudentApplication.bookingSnapshot().
Test method: StudentTests.modelCannotProposeIneligibleB12UnderPolicy2().

D3-I: Periodic Checker Detects a Policy Version Change
Preconditions: Booking B1 is assigned to A17 with unchanged booking version. Policy version 1 is initially active. A fresh StudentApplication is created.
Input: Call app.tick(0), activate policy version 2, call app.tick(60) and then app.tick(120).
Expected result: The first tick emits one work item under policy version 1. After the policy changes, the tick at 60 seconds emits one new work item under policy version 2 with a different key. The tick at 120 seconds emits no additional work because the same booking/policy version pair has already been processed.
Actual result: Covered by periodicCheckerRecognizesPolicyVersChange(). The test verifies one work item under policy version 1, one new work item under policy version 2, different work-item keys and no duplicate work at 120 seconds. The reported JUnit run passed.
Source: StudentApplication.tick(long now), StudentApplication.activatePolicyVersion2() and WorkItem.
Test method: StudentTests.periodicCheckerRecognizesPolicyVersChange().

D3-J: Attempt Budget Cannot Go Below Zero
Preconditions: A new AttemptBudget is created with a limit of 3.
Input: Call budget.consume() three times, followed by one additional consume attempt.
Expected result: The remaining budget decreases from 3 to 0. The additional attempt throws IllegalStateException. The remaining budget stays at 0 and the used count stays at 3.
Actual result: Covered by attemptBudgetCannotGoBelowZero(). The test verifies the remaining count after each successful call, the exception on the additional attempt, the unchanged remaining count and the final used count of 3. The reported JUnit run passed.
Source: AttemptBudget constructor, AttemptBudget.consume(), AttemptBudget.remaining() and AttemptBudget.used().
Test method: StudentTests.attemptBudgetCannotGoBelowZero().

Execution Evidence
bash run.sh check: 14 checks passed, 0 failed, as previously recorded.
bash run.sh test: 44 JUnit tests passed, 0 failed, as previously recorded.
bash run.sh compile: Compilation succeeded, as previously recorded.
