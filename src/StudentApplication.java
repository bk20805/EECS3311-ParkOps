import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;
import java.util.ArrayList;

enum ExecutionOutcome{NOT_APPROVED,STALE,UNAVAILABLE_OR_INELIGIBLE,COMMITTED,DUPLICATE}

enum ProposalStatus {PENDING,APPROVED,REJECTED,EXECUTED}

record NotificationRecord(String proposalId,String bookingId,String fromSpaceId,String toSpaceId) {}

public final class StudentApplication {
    private final Booking booking;
    private final List<Space> spaces=new ArrayList<>();
    private final List<Proposal> proposals=new ArrayList<>();
    private final List<ChatMessage> history=new ArrayList<>();
    private int nextPropNum=1;
    private int policyVersion=1;
    private String currentSpaceId;
    private int currentBookingVersion;
    private int currentDurationHours;
    private final Map<String,ProposalStatus> propStat=new LinkedHashMap<>();
    private final List<String> commit=new ArrayList<>();
    private final List<NotificationRecord> notifs=new ArrayList<>();
    private final PeriodicMonitor monitor=new PeriodicMonitor();
    private AgentResult lastRes;
    private Map<String,Object> bookingBeforeRun=Map.of();

    public StudentApplication(){
        this(true);
    }
    public StudentApplication(boolean requiresAccessible){
        Map<String,Object> bookingData=Fixture.booking(requiresAccessible);
        booking=new Booking((String) bookingData.get("id"),(String) bookingData.get("spaceId"),(Integer) bookingData.get("durationHours"),(Integer) bookingData.get("version"),(Boolean) bookingData.get("requiresAccessible"));
        currentSpaceId=booking.spaceId();
        currentBookingVersion=booking.getVersion();
        currentDurationHours=booking.getDurationHours();

        for (Map<String, Object> spaceData:Fixture.spaces()){
            Space space = new Space((String) spaceData.get("id"),(Boolean) spaceData.get("open"),(Boolean) spaceData.get("occupied"),(Boolean) spaceData.get("accessible"));
            spaces.add(space);
        }
        
    }
    // Raw fixture storage only. Replace or wrap it with your protected domain objects.
    // AMENDED 2026-09-18: You may create/initialise bookings here or in your own
    // domain classes. An approved client route uses the mapped equivalent entity.
    // See PROJECT_AMENDMENT_2026-09-18.md; this is deliberately unfinished starter code.
    private Booking currentBookingState(){
        return new Booking(booking.getId(),currentSpaceId,currentDurationHours,currentBookingVersion,booking.requiresAccess());
    }
    public Map<String,Object> bookingSnapshot() { return Map.copyOf(currentBookingState().snapshot()); }
    public ProposalView propose(String targetId) {
        // TODO D1: validate target and baseline eligibility, generate an ID, capture
        // versions, create PENDING proposal. "Here" means this propose method:
        // preserve the complete current booking and occupancy state, including its
        // location and version. For B12, B1 stays at A17/version 0; do not free A17,
        // occupy B12, or replace B1 with a new booking at B12. Rejections also leave
        // state unchanged. Initialising the fixture is allowed; applying a move is
        // a later D2 operation after human approval and current-state revalidation.
        // This starter API reports a rejected target using IllegalArgumentException.
        DomainRules.requireIdentifier(targetId);
        Space target=findSpace(targetId);


        if(target==null){
            throw new IllegalArgumentException("Unknown Parking Space");
        }
        
        if (targetId.equals(currentSpaceId)){
            throw new IllegalArgumentException("Target must be different from current space");

        }
        if (!DomainRules.isEligible(policyVersion,currentBookingState(),target)) {
        throw new IllegalArgumentException("Parking space is unavailable or ineligible");
        }
        if (!target.isOpen()){
            throw new IllegalArgumentException("Parking space not open");
        }
        if (target.isOccupied()){
            throw new IllegalArgumentException("Parking space is occupied");
        }
        String proposalId="P"+nextPropNum++;
        Proposal proposal = new Proposal(proposalId,booking.getId(),target.getId(),currentBookingVersion,policyVersion,"PENDING");
        proposals.add(proposal);
        propStat.put(proposalId,ProposalStatus.PENDING);
        return proposal.toView();
        
    }
    public String run(ModelProvider provider,int limit) {
        // TODO D2: validate protocol, dispatch tools, retain observation history,
        // bound invocations and stop at pending approval. No automatic commit.
        // Add separate operator approve/reject/execute operations and tick(time).
        AgentRunner runner=new AgentRunner(provider,booking.getId(),new AgentTools(this));
        AgentResult result=runner.run(limit);
        history.clear();
        history.addAll(result.script());
        StringBuilder sb=new StringBuilder();
        sb.append("Outcome: ").append(result.outcome());
        sb.append("\nModel calls: ").append(result.modelCalls());
        sb.append("\nInvalid responses: ").append(result.invalidResponses());
        sb.append("\nTool rejections: ").append(result.toolRejections());
        if (result.proposalId()!=null) {
            sb.append("\nProposal ID: ").append(result.proposalId());
        }
        if (!result.detail().isBlank()) {
            sb.append("\nDetail: ").append(result.detail());
        }
        sb.append("\n\n--- Conversation History ---");
        for (ChatMessage message:history) {
            sb.append("\n").append(message.role()).append(": ").append(message.content());
        }
        return sb.toString();
    }
    Booking currentBooking(){
        return currentBookingState();
    }
    int policyVersion(){
        return policyVersion;
    }
    List <String> candidateIds(){
        List<String> ids=new ArrayList<>();
        for(Space space:spaces){
            if (!space.getId().equals(currentSpaceId) && DomainRules.isEligible(policyVersion,currentBookingState(),space)){
                ids.add(space.getId());
            }
        }
        return List.copyOf(ids);
    }
    Proposal createProposal(String targetId,int observedBookingVers,int observedPolicyVers){
        if (observedBookingVers!=currentBookingVersion || observedPolicyVers!=policyVersion){
            throw new IllegalArgumentException("STALE_READ");
        }
        propose(targetId);
        return proposals.get(proposals.size()-1);

    }
    public ProposalView approve(String proposalId) {
        Proposal proposal=findProposal(proposalId);
        if(propStat.get(proposalId)!=ProposalStatus.PENDING) {
            throw new IllegalArgumentException("Approval only for Pending proposals");
        }
        propStat.put(proposalId,ProposalStatus.APPROVED);
        return proposalView(proposal);
    }
    public ProposalView reject(String proposalId){
        Proposal proposal=findProposal(proposalId);
        if(propStat.get(proposalId)!=ProposalStatus.PENDING) {
            throw new IllegalArgumentException("Rejection only for Pending proposals");
        }
        propStat.put(proposalId,ProposalStatus.REJECTED);
        return proposalView(proposal);
    }
    public ExecutionOutcome execute(String proposalId) {
        Proposal proposal=findProposal(proposalId);
        ProposalStatus status=propStat.get(proposalId);
        if(status==ProposalStatus.EXECUTED) {
            return ExecutionOutcome.DUPLICATE;
        }
        if(status!=ProposalStatus.APPROVED) {
            return ExecutionOutcome.NOT_APPROVED;
        }
        if(!proposal.getBookingId().equals(booking.getId()) || proposal.getBookingVersion()!=currentBookingVersion || proposal.getPolicyVersion()!=policyVersion){
            return ExecutionOutcome.STALE;
        }
        Space target=findSpace(proposal.getTargetId());
         if (target==null || !DomainRules.isEligible(policyVersion,currentBookingState(),target)) {
            return ExecutionOutcome.UNAVAILABLE_OR_INELIGIBLE;
    }
    Space oldSpace=findSpace(currentSpaceId);
    if(oldSpace==null) {
        return ExecutionOutcome.STALE;
    }
    String fromSpaceId=currentSpaceId;
    replaceSpace(new Space(oldSpace.getId(),oldSpace.isOpen(),false,oldSpace.isAccessible()));
    replaceSpace(new Space(target.getId(),target.isOpen(),true,target.isAccessible()));
    currentSpaceId=target.getId();
    currentBookingVersion++;
    propStat.put(proposalId,ProposalStatus.EXECUTED);
    commit.add(proposalId);

    notifs.add(new NotificationRecord(proposalId,booking.getId(),fromSpaceId,target.getId()));
    return ExecutionOutcome.COMMITTED;

    }
    public List<WorkItem> tick(long nowSeconds) {
        if(!monitor.shouldScan(nowSeconds)) {
            return List.of();
        }
        Space currentSpace=findSpace(currentSpaceId);
        if(currentSpace==null || currentSpace.isOpen()) {
            return List.of();
        }
        WorkItem item=new WorkItem(booking.getId(),currentSpaceId,currentBookingVersion,policyVersion);
        if(monitor.wasProcessed(item) || hasActiveProp(item)) {
            return List.of();

        }
        monitor.markProcessed(item);
        return List.of(item);

    }
    /*@ private normal_behavior
    @ requires id != null;
    @ assignable \nothing;
    @ ensures (\result == null) <==>
    @     (\forall int j; 0 <= j && j < spaces.size();
    @         !spaces.get(j).getId().equals(id));
    @ ensures \result != null ==>
    @     \result.getId().equals(id);
    @ ensures \result != null ==>
    @     (\exists int j; 0 <= j && j < spaces.size();
    @         \result == spaces.get(j));
    @*/
    private Space findSpace(String id) {
        int i = 0;
        /*@ loop_invariant 0 <= i && i <= spaces.size();
        @ loop_invariant (\forall int j; 0 <= j && j < i;
        @     !spaces.get(j).getId().equals(id));
        @ decreases spaces.size() - i;
        @*/
        while (i < spaces.size()) {
            Space space = spaces.get(i);
            if (space.getId().equals(id)) {
                return space;
            }
            i++;
        }
        return null;
    }
    private void replaceSpace(Space replacement){
        for(int i=0;i<spaces.size();i++){
            if(spaces.get(i).getId().equals(replacement.getId())){
                spaces.set(i,replacement);
                return;
            }
        }
    }
    private Proposal findProposal(String proposalId) {
        for(Proposal proposal:proposals){
            if(proposal.getProposalId().equals(proposalId)){
                return proposal;
            }
        }
        throw new IllegalArgumentException("Unknown Proposal");
    }
    private boolean hasActiveProp(WorkItem item){
        for(Proposal proposal:proposals){
            ProposalStatus status=propStat.get(proposal.getProposalId());
            if((status==ProposalStatus.PENDING||status==ProposalStatus.APPROVED)&&proposal.getBookingId().equals(item.bookingId())&&proposal.getBookingVersion()==item.bookingVersion()&&proposal.getPolicyVersion()==item.policyVersion()){
                return true;
            }
        }
        return false;
    }
    private ProposalView proposalView(Proposal proposal) {
        return new ProposalView(proposal.getProposalId(),proposal.getBookingId(),proposal.getTargetId(),proposal.getBookingVersion(),proposal.getPolicyVersion(),propStat.get(proposal.getProposalId()).name());

    }
    int proposalCount(){
        return proposals.size();
    }
    int commitCount(){
        return commit.size();
    }
    int notifCount(){
        return notifs.size();
    }
    String proposalStatus(String proposalId){
        return propStat.get(proposalId).name();
    }
    boolean spaceOccupied(String spaceId){
        Space space=findSpace(spaceId);
        if(space==null) {
            throw new IllegalArgumentException("unknown space");
        }
        return space.isOccupied();

    }
    void simulateExternalChanges(){
        currentBookingVersion++;
    }
    void simulateSpaceOccupied(String spaceId){
        Space space=findSpace(spaceId);
        if(space==null){
            throw new IllegalArgumentException("unknown space");
        }
        replaceSpace(new Space(space.getId(),space.isOpen(),true,space.isAccessible()));
    }
    String proposalTarget(String proposalId){
        return findProposal(proposalId).getTargetId();
    }


    // TODO D3: evolve policy, preserve regressions, refactor and specify contracts.
    void activatePolicyVersion2(){
        if(policyVersion!=1){
            throw new IllegalStateException("Policy version 2 can be activated only from version 1");

        }
        policyVersion=2;
    }


}
