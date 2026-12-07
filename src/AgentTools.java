import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
final class AgentTools implements ToolExecutor {
    private final StudentApplication app;
    private Integer readBookingVersion;     
    private Integer readPolicyVersion;
    private boolean listed;

    AgentTools(StudentApplication app) { 
        this.app = app;
    }
     @Override
    public ToolOutcome execute(ToolRequest r) {
        if(r.tool()==Tool.READ_BOOKING) {
            return read();
        }
        if(r.tool()==Tool.LIST_ALTERNATIVES) {
            return list();
        }
        if(r.tool()==Tool.PROPOSE_REASSIGNMENT) {
            return propose(r.targetId());
        }
        return new ToolOutcome(ToolProtocol.observation(true,Map.of("status","NO_ACTION")),AgentOutcome.NO_ACTION,null);
    }
    private ToolOutcome read() {
        Booking b=app.currentBooking();
        readBookingVersion=b.getVersion();
        readPolicyVersion=app.policyVersion();
        listed=false;
        Map<String,Object> f=new LinkedHashMap<>();
        f.put("tool","READ_BOOKING");
        f.put("booking",b.snapshot());
        f.put("policyVersion",app.policyVersion());
        return ToolOutcome.observe(ToolProtocol.observation(true,f));
    }
    private ToolOutcome list() {
        if (readBookingVersion==null) {
            return ToolOutcome.observe(ToolProtocol.errorObservation("LIST_ALTERNATIVES requires a READ_BOOKING before"));
        }
        if (stale()) {
            return ToolOutcome.observe(ToolProtocol.errorObservation("STALE_READ! booking or policy version changed so call READ_BOOKING again"));
        }
        listed = true;
        List<String> ids=app.candidateIds();
        Map<String, Object> f=new LinkedHashMap<>();
        f.put("tool","LIST_ALTERNATIVES");
        f.put("candidates",ids);
        f.put("bookingVersion",readBookingVersion);
        f.put("policyVersion",readPolicyVersion);
        return ToolOutcome.observe(ToolProtocol.observation(true,f));
    }

    private ToolOutcome propose(String targetId) {
        if(readBookingVersion == null) {
            return ToolOutcome.observe(ToolProtocol.errorObservation("PROPOSE_REASSIGNMENT requires READ_BOOKING and LIST_ALTERNATIVES first"));
        }
        if(!listed) {
            return ToolOutcome.observe(ToolProtocol.errorObservation("PROPOSE_REASSIGNMENT requires LIST_ALTERNATIVES first"));
        }
        if(stale()) {
            return ToolOutcome.observe(ToolProtocol.errorObservation("STALE_READ! booking or policy version changed so call READ_BOOKING again"));
        }  
        if(!app.candidateIds().contains(targetId)){
            return ToolOutcome.observe(ToolProtocol.errorObservation("Target was not in the available alternatives"));
        }      
        try {
            Proposal p=app.createProposal(targetId,readBookingVersion,readPolicyVersion);
            Map<String, Object> f=new LinkedHashMap<>();
            f.put("tool","PROPOSE_REASSIGNMENT");
            f.put("status","AWAITING_APPROVAL");
            f.put("proposalId",p.getProposalId());
            return new ToolOutcome(ToolProtocol.observation(true,f),AgentOutcome.AWAITING_APPROVAL,p.getProposalId());
        } catch(IllegalArgumentException ex) {
            return ToolOutcome.observe(ToolProtocol.errorObservation(ex.getMessage()));
        }
    }

    private boolean stale() {
        boolean stale=app.currentBooking().getVersion()!=readBookingVersion||app.policyVersion()!=readPolicyVersion;
        if (stale) {
            readBookingVersion=null; 
            readPolicyVersion=null; 
            listed=false; 
        }
        return stale;
    }
}
