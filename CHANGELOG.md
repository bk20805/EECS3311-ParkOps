# Change log

## Starter 2026-09-15
Supplied infrastructure and unfinished exercise boundary.

## Student changes
Record D1 implementation, D1 feedback fixes, D2 additions and D3 changes here.
D1:
1. Implemented Booking, Space and Proposal domain classes.
2. Added DomainRules for identifier and booking duration validation.
3. Implemented StudentApplication.propose(targetId) to validate requests and create pending proposals.
4. Added ProposalView (toView()) to return proposal details.
5. Used fixture data for booking B1 and parking spaces.
6. Tested valid and invalid durations, invalid identifiers, occupied and unknown parking spaces, pending proposal creation and unchanged booking state.

## Changes made after D1 feedback
1. Separated proposal creation and execution into two separate contracts in Design.pdf.
2. Clarified under limitations that baseline policy 1 deliberately ignores accessibility requirements in Design.pdf.
3. Added execution date and the environment used to run the tests to results.txt and results/d1_output.txt. 

## D2
1. Added isEligible() to DomainRules to validate parking-space eligibility under the active policy.
2. Added AgentRunner, AgentTools, AgentResult, AgentOutcome and supporting classes to implement the supervised agent workflow.
3. Added ToolProtocol, Tool, ToolRequest, ToolOutcome and ToolExecutor to handle and validate model tool requests.
4. Modified Main and added GeminiProvider and GeminiCredentials to support scripted testing and live Gemini interaction.
5. Added WorkItem, PeriodicMonitor and ClockRegressionException to support periodic monitoring, duplicate-processing prevention and clock regression handling.
6. Added new methods to StudentApplication to support agent execution, booking snapshots, proposal management, execution and periodic monitoring.
7. Added tests for agent behaviour, tool validation, proposal approval and execution, and periodic monitoring.

## D3
1. Added policy version 2 to enforce accessibility requirements when evaluating eligible parking space alternatives.
2. Added activatePolicyVersion2() to support switching from policy version 1 to policy version 2.
3. Added AttemptBudget to enforce the maximum number of allowed agent attempts and prevent the remaining budget from falling below zero.
4. Recorded D3 execution evidence, including 14 successful checks, 44 passing JUnit tests and successful compilation in results.txt.
5. Updated proposal validation and execution to account for policy versions, ensuring proposals created under an outdated policy are rejected as stale.

