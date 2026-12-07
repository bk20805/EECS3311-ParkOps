// Add focused @org.junit.jupiter.api.Test methods here.
// Create fresh objects for each test and assert results AND unchanged state on rejection.
// The supplied wrapper is not a substitute for your own test design.
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.util.Map;
public class StudentTests { 
    @Test
    void durationEndPointsCheck(){
        assertEquals(1,new Booking("B1","A17",1,0,false).getDurationHours());
        assertEquals(24,new Booking("B1","A17",24,0,false).getDurationHours());
        assertThrows(IllegalArgumentException.class,()-> new Booking("B1","A17",25,0,false));
        assertThrows(IllegalArgumentException.class,()-> new Booking("B1","A17",0,0,false));
    }

    @Test
    void nullAndInvalidIdentifierRejected(){
        assertThrows(IllegalArgumentException.class,()->DomainRules.requireIdentifier(null));
        assertThrows(IllegalArgumentException.class,()->DomainRules.requireIdentifier("b1"));
        assertThrows(IllegalArgumentException.class,()->DomainRules.requireIdentifier("A12345678901234567890"));
    }

    @Test
    void eligibleB12ProposalPendingAndBookingUnchanged() {
        StudentApplication app=new StudentApplication();
        var before=app.bookingSnapshot();
        ProposalView pv=app.propose("B12");
        assertEquals("PENDING",pv.status());
        assertEquals("B12",pv.targetId());
        assertEquals(0,pv.bookingVersion());
        assertEquals(1,pv.policyVersion());
        assertEquals(before,app.bookingSnapshot());
        assertEquals("A17",app.bookingSnapshot().get("spaceId"));
        assertEquals(0,app.bookingSnapshot().get("version"));
    }

    @Test
    void occupiedD09Rejected(){
        StudentApplication app=new StudentApplication();
        var before=app.bookingSnapshot();
        assertThrows(IllegalArgumentException.class,()->app.propose("D09"));
        assertEquals(before,app.bookingSnapshot());
        assertEquals("A17",app.bookingSnapshot().get("spaceId"));
        assertEquals(0,app.bookingSnapshot().get("version"));
    }

    @Test
    void unknownTargetRejected(){
        StudentApplication app=new StudentApplication();
        var before=app.bookingSnapshot();
        assertThrows(IllegalArgumentException.class,()->app.propose("Q90"));
        assertEquals(before,app.bookingSnapshot());
        assertEquals("A17",app.bookingSnapshot().get("spaceId"));
        assertEquals(0,app.bookingSnapshot().get("version"));
    }

    @Test
    void bookingSnapshotCannotBeModified(){
        StudentApplication app=new StudentApplication();
        var snapshot=app.bookingSnapshot();
        assertThrows(UnsupportedOperationException.class,()->snapshot.clear());
        assertEquals("A17",app.bookingSnapshot().get("spaceId"));
        assertEquals(0,app.bookingSnapshot().get("version"));
    }
    //-------------------- D2 TESTS -----------------------------------------------

    //d2-A: One pending proposal, no automatic booking change
    @Test
    void replayCreatesPendingProposal(){
        StudentApplication app=new StudentApplication();
        String result=app.run(Fixture.replay(),6);
        assertTrue(result.contains("Outcome: AWAITING_APPROVAL"));
        assertEquals(1,app.proposalCount());
        assertEquals("PENDING",app.proposalStatus("P1"));
        assertEquals("A17",app.bookingSnapshot().get("spaceId"));
        assertEquals(0,app.bookingSnapshot().get("version"));
    }
    //d2-B:NOT_APPROVED, all protected state unchanged
    @Test
    void pendingProposalCannotExecute(){
        StudentApplication app=new StudentApplication();
        app.propose("B12");
        assertEquals(ExecutionOutcome.NOT_APPROVED,app.execute("P1"));
        assertEquals("A17",app.bookingSnapshot().get("spaceId"));
        assertEquals(0,app.bookingSnapshot().get("version"));
        assertTrue(app.spaceOccupied("A17"));
        assertFalse(app.spaceOccupied("B12"));
        assertEquals(0,app.commitCount());
        assertEquals(0,app.notifCount()); 
    }
    //d2-C: One COMMITTED result
    @Test
    void approvedPropExecuted(){
        StudentApplication app=new StudentApplication();
        app.propose("B12");
        app.approve("P1");
        assertEquals(ExecutionOutcome.COMMITTED,app.execute("P1"));
        assertEquals("B12",app.bookingSnapshot().get("spaceId"));
        assertEquals(1,app.bookingSnapshot().get("version"));
        assertFalse(app.spaceOccupied("A17"));
        assertTrue(app.spaceOccupied("B12"));
        assertEquals("EXECUTED",app.proposalStatus("P1"));
        assertEquals(1,app.commitCount());
        assertEquals(1,app.notifCount());
    }
    //d2-D: DUPLICATE
    @Test
    void duplicateExecutionIsNotAllowed(){
        StudentApplication app=new StudentApplication();
        app.propose("B12");
        app.approve("P1");
        app.execute("P1");
        Map<String,Object> before=app.bookingSnapshot();
        assertEquals(ExecutionOutcome.DUPLICATE,app.execute("P1"));
        assertEquals(before,app.bookingSnapshot());
        assertEquals(1,app.commitCount());
        assertEquals(1,app.notifCount());
    }
    //d2-E: Rejected proposal
    @Test
    void rejectedPropCannotExecute(){
        StudentApplication app=new StudentApplication();
        app.propose("B12");
        app.reject("P1");
        assertEquals(ExecutionOutcome.NOT_APPROVED,app.execute("P1"));
        assertEquals("REJECTED",app.proposalStatus("P1"));
        assertEquals("A17",app.bookingSnapshot().get("spaceId"));
        assertEquals(0,app.bookingSnapshot().get("version"));
        assertTrue(app.spaceOccupied("A17"));
        assertFalse(app.spaceOccupied("B12"));
        assertEquals(0,app.commitCount());
        assertEquals(0,app.notifCount());
    }
    //d2-F: STALE
    @Test
    void approvedButStaleBookingIsRejected(){
        StudentApplication app=new StudentApplication();
        app.propose("B12");
        app.approve("P1");
        app.simulateExternalChanges();
        assertEquals(ExecutionOutcome.STALE,app.execute("P1"));
        assertEquals("A17",app.bookingSnapshot().get("spaceId"));
        assertEquals(1,app.bookingSnapshot().get("version"));
        assertTrue(app.spaceOccupied("A17"));
        assertFalse(app.spaceOccupied("B12"));
        assertEquals("APPROVED",app.proposalStatus("P1"));
        assertEquals(0,app.commitCount());
        assertEquals(0,app.notifCount());

    }
    //d2-G: UNAVAILABLE_OR_INELIGIBLE
    @Test
    void approvedPropWithOccupiedTargetIsRejected(){
        StudentApplication app=new StudentApplication();
        app.propose("B12");
        app.approve("P1");
        app.simulateSpaceOccupied("B12");
        assertEquals(ExecutionOutcome.UNAVAILABLE_OR_INELIGIBLE,app.execute("P1"));
        assertEquals("A17",app.bookingSnapshot().get("spaceId"));
        assertEquals(0,app.bookingSnapshot().get("version"));
        assertTrue(app.spaceOccupied("A17"));
        assertTrue(app.spaceOccupied("B12"));
        assertEquals("APPROVED",app.proposalStatus("P1"));
        assertEquals(0,app.commitCount());
        assertEquals(0,app.notifCount());

    }
    //d2-H: malformed json,Request rejected
    @Test
    void malformedModelIsRejected(){
        StudentApplication app=new StudentApplication();
        int[] calls={0};
        ModelProvider provider=history -> {
            calls[0]++;
            if(calls[0]==1){
                return "{\"tool\":\"PROPOSE_REASSIGNMENT\",\"bookingId\":\"B1\",\"targetId\":\"B12\",\"approved\":true}";
            }
            return "{\"tool\":\"FINISH\",\"bookingId\":\"B1\",\"targetId\":\"\"}";
        };
        String result=app.run(provider,6);
        assertTrue(result.contains("Invalid responses: 1"));
        assertTrue(result.contains("Outcome: NO_ACTION"));
        assertEquals(2,calls[0]);
        assertEquals(0,app.proposalCount());
        assertEquals(0,app.commitCount());
        assertEquals("A17",app.bookingSnapshot().get("spaceId"));
        assertEquals(0,app.bookingSnapshot().get("version"));
        assertEquals(0,app.notifCount());
    }
    //d2-I: Unknown tool or wrong goal booking
    @Test
    void unknownToolAndBookingIdAreRejected(){
        StudentApplication app=new StudentApplication();
        int[] calls={0};
        ModelProvider provider=history -> {
            calls[0]++;
            if(calls[0]==1){
                return "{\"tool\":\"DELETE_BOOKING\",\"bookingId\":\"B1\",\"targetId\":\"\"}"; 
            }
            if(calls[0]==2){
                return "{\"tool\":\"READ_BOOKING\",\"bookingId\":\"B2\",\"targetId\":\"\"}";
            }
            return "{\"tool\":\"FINISH\",\"bookingId\":\"B1\",\"targetId\":\"\"}";
        };
        String result=app.run(provider,6);
        assertTrue(result.contains("Outcome: NO_ACTION"));
        assertEquals(3,calls[0]);
        assertTrue(result.contains("Invalid responses: 2"));
        assertEquals(0,app.proposalCount());
        assertEquals(0,app.commitCount());
        assertEquals("A17",app.bookingSnapshot().get("spaceId"));
        assertEquals(0,app.bookingSnapshot().get("version"));
        assertEquals(0,app.notifCount());
        assertTrue(app.spaceOccupied("A17"));
        assertFalse(app.spaceOccupied("B12"));

    }
    //d2-J: Six invalid responses
    @Test
    void stepLimitAfterSixCalls(){
        StudentApplication app=new StudentApplication();
        int[] calls={0};
        ModelProvider provider=history ->{
            calls[0]++;
            return "invalid responses";
        };
        String result=app.run(provider,6);
        assertTrue(result.contains("Outcome: STEP_LIMIT"));
        assertEquals(6,calls[0]);
        assertTrue(result.contains("Invalid responses: 6"));
        assertEquals(0,app.proposalCount());
        assertEquals(0,app.commitCount());
        assertEquals(0,app.notifCount());
    }
    //d2-K: PROVIDER_ERROR
    @Test
    void providerErrorDoesNotChangeBooking(){
        StudentApplication app=new StudentApplication();
        ModelProvider provider=history ->{
            throw new RuntimeException("provider is not available");
        };
        String result=app.run(provider,6);
        assertTrue(result.contains("Outcome: PROVIDER_ERROR"));
        assertEquals("A17",app.bookingSnapshot().get("spaceId"));
        assertEquals(0,app.bookingSnapshot().get("version"));
        assertTrue(app.spaceOccupied("A17"));
        assertFalse(app.spaceOccupied("B12"));
        assertEquals(0,app.proposalCount());
        assertEquals(0,app.commitCount());
        assertEquals(0,app.notifCount());
    }
    //d2-L:Ticks with unchanged versions
    @Test
    void ticksWithUnchangedVersions(){
        StudentApplication app=new StudentApplication();
        PeriodicMonitor mon=new PeriodicMonitor();
        assertTrue(mon.shouldScan(0));
        assertFalse(mon.shouldScan(59));
        assertTrue(mon.shouldScan(60));
        assertFalse(mon.shouldScan(119));
        assertTrue(mon.shouldScan(120));
        List<WorkItem> first=app.tick(0);
        List<WorkItem> second=app.tick(59);
        List<WorkItem> third=app.tick(60);
        assertEquals(1,first.size());
        assertTrue(second.isEmpty());
        assertTrue(third.isEmpty());
    }
    //d2-M: Tick below prev time
    @Test
    void tickBelowPrevTime(){
        StudentApplication app=new StudentApplication();
        app.tick(60);
        assertThrows(ClockRegressionException.class,()->app.tick(59));

    }
    //d2-N is the live gemini test, run using 'bash run.sh run live'

    //-------------------- D3 TESTS -----------------------------------------------

    //d3-A: policy version 1 allows B12 and C03
    @Test
    void policyVersion1AllowsBoth(){
        StudentApplication app=new StudentApplication();
        assertEquals(1,app.policyVersion());
        assertEquals(List.of("B12","C03"),app.candidateIds());
    }

    //d3-B: policy version 2 allows C03 for B1
    @Test
    void policyVersion2RequiresAccessibleSpace(){
        StudentApplication app=new StudentApplication();
        app.activatePolicyVersion2();
        assertEquals(2,app.policyVersion());
        assertEquals(List.of("C03"),app.candidateIds());
    }

    //d3-C: version 1 approved proposal becomes stale under policy 2
    @Test
    void approvedV1ProposalBecomesStaleUnderPolicy2(){
        StudentApplication app=new StudentApplication();
        app.propose("B12");
        app.approve("P1");
        Map<String, Object> before=app.bookingSnapshot();
        app.activatePolicyVersion2();
        assertEquals(ExecutionOutcome.STALE,app.execute("P1"));
        assertEquals(before,app.bookingSnapshot());
        assertTrue(app.spaceOccupied("A17"));
        assertFalse(app.spaceOccupied("B12"));
        assertEquals("APPROVED",app.proposalStatus("P1"));
        assertEquals(0,app.commitCount());
        assertEquals(0,app.notifCount());

    }

    //d3-D: B12 is rejecyed under policy vers 2
    @Test
    void version2RejectsB12Proposal(){
        StudentApplication app=new StudentApplication();
        app.activatePolicyVersion2();
        Map<String, Object> before=app.bookingSnapshot();
        assertThrows(IllegalArgumentException.class,()->app.propose("B12"));
        assertEquals(before,app.bookingSnapshot());
        assertEquals(0,app.proposalCount());
        assertTrue(app.spaceOccupied("A17"));
        assertFalse(app.spaceOccupied("B12"));
        assertEquals(0,app.commitCount());
        assertEquals(0,app.notifCount());
    }

    //d3-E: version 2 proposal to C03 is approved
    @Test
    void freshVersion2ProposalToC03Executes(){
        StudentApplication app=new StudentApplication();
        app.activatePolicyVersion2();
        Map<String, Object> before=app.bookingSnapshot();
        ProposalView proposal=app.propose("C03");
        assertEquals("PENDING",proposal.status());
        assertEquals(2,proposal.policyVersion());
        assertEquals(before,app.bookingSnapshot());
        app.approve(proposal.proposalId());
        assertEquals(ExecutionOutcome.COMMITTED,app.execute(proposal.proposalId()));
        assertEquals("C03",app.bookingSnapshot().get("spaceId"));
        assertEquals(1,app.bookingSnapshot().get("version"));
        assertFalse(app.spaceOccupied("A17"));
        assertTrue(app.spaceOccupied("C03"));
        assertEquals("EXECUTED",app.proposalStatus(proposal.proposalId()));
        assertEquals(1,app.commitCount());
        assertEquals(1,app.notifCount());
    }

    //d3-F: second commit not created if execution is repeated
    @Test
    void version2DuplicateExecutionDoesNotCommitAgain(){
        StudentApplication app=new StudentApplication();
        app.activatePolicyVersion2();
        ProposalView p=app.propose("C03");
        app.approve(p.proposalId());
        assertEquals(ExecutionOutcome.COMMITTED,app.execute(p.proposalId()));
        Map<String, Object> afterFirstExecution=app.bookingSnapshot();
        assertEquals(ExecutionOutcome.DUPLICATE,app.execute(p.proposalId()));
        assertEquals(afterFirstExecution,app.bookingSnapshot());
        assertEquals(1,app.commitCount());
        assertEquals(1,app.notifCount());
        assertFalse(app.spaceOccupied("A17"));
        assertTrue(app.spaceOccupied("C03"));
        assertEquals("EXECUTED",app.proposalStatus(p.proposalId()));
    }

    //d3-G: non accessibilty requiring booking 
    @Test
    void nonAccessibleBooking(){
        StudentApplication app=new StudentApplication(false);
        assertFalse(app.currentBooking().requiresAccess());
        app.activatePolicyVersion2();
        assertEquals(List.of("B12","C03"),app.candidateIds());
    }

    //d3-H: Application rejects B12 even when the model proposes it
    @Test
    void modelCannotProposeIneligibleB12UnderPolicy2(){
        StudentApplication app=new StudentApplication();
        app.activatePolicyVersion2();
        Map<String, Object> before=app.bookingSnapshot();
        int[] calls={0};
        ModelProvider provider=history->{
            calls[0]++;
            if(calls[0]==1) {
                return "{\"tool\":\"READ_BOOKING\",\"bookingId\":\"B1\",\"targetId\":\"\"}";
            }
            if(calls[0]==2) {
                return "{\"tool\":\"LIST_ALTERNATIVES\",\"bookingId\":\"B1\",\"targetId\":\"\"}";
            }
            if (calls[0]==3) {
                return "{\"tool\":\"PROPOSE_REASSIGNMENT\",\"bookingId\":\"B1\",\"targetId\":\"B12\"}";
            }
            return "{\"tool\":\"FINISH\",\"bookingId\":\"B1\",\"targetId\":\"\"}";
        };
        String result=app.run(provider,6);
        assertTrue(result.contains("Tool rejections: 1"));
        assertEquals(0,app.proposalCount());
        assertEquals(before,app.bookingSnapshot());
        assertTrue(app.spaceOccupied("A17"));
        assertFalse(app.spaceOccupied("B12"));
        assertEquals(0,app.commitCount());
        assertEquals(0,app.notifCount());
    }

    //d3-I: Periodic checker emits new work after policy vers changes
    @Test
    void periodicCheckerRecognizesPolicyVersChange(){
        StudentApplication app=new StudentApplication();
        List<WorkItem> work1=app.tick(0);
        assertEquals(1,work1.size());
        assertEquals(1,work1.get(0).policyVersion());
        app.activatePolicyVersion2();
        List<WorkItem> work2=app.tick(60);
        assertEquals(1,work2.size());
        assertEquals(2,work2.get(0).policyVersion());
        assertNotEquals(work1.get(0).key(),work2.get(0).key());
        assertTrue(app.tick(120).isEmpty());
    }

    //d3-J: Attempt budget cannot go below zero
    @Test
    void attemptBudgetCannotGoBelowZero() {
        AttemptBudget budget=new AttemptBudget(3);
        assertEquals(3,budget.remaining());
        budget.consume();
        assertEquals(2,budget.remaining());
        budget.consume();
        assertEquals(1,budget.remaining());
        budget.consume();
        assertEquals(0,budget.remaining());
        assertThrows(IllegalStateException.class,()->budget.consume());
        assertEquals(0,budget.remaining());
        assertEquals(3,budget.used());
    }
}




