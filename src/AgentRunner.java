import java.util.ArrayList;
import java.util.List;
public final class AgentRunner {
    public static final int MIN_LIMIT = 1;
    public static final int MAX_LIMIT = 6;
    private final ModelProvider provider;
    private final String goalBookingId;
    private final ToolExecutor tools;
    public AgentRunner(ModelProvider provider,String goalBookingId,ToolExecutor tools) {
        if (provider==null||tools==null) {
            throw new IllegalArgumentException("provider and tools are required");
        }
        DomainRules.requireIdentifier(goalBookingId);
        this.provider=provider;
        this.goalBookingId=goalBookingId;
        this.tools=tools;
    }
    public AgentResult run(int limit) {
        if (limit<MIN_LIMIT || limit>MAX_LIMIT) {
            throw new IllegalArgumentException("limit must be between 1 and 6");
        }
        List<ChatMessage> history=new ArrayList<>(ToolProtocol.initial(goalBookingId));
        AttemptBudget budget=new AttemptBudget(limit);
        int invalid=0,rejected=0;
        while(budget.remaining()>0){
            budget.consume();                             
            String response;
            try{
                response=provider.next(List.copyOf(history));
            }catch(InterruptedException ex) {
                Thread.currentThread().interrupt();
                return end(AgentOutcome.PROVIDER_ERROR,null,budget.used(),invalid,rejected,"interrupted",history);
            } catch(Exception ex){       
                return end(AgentOutcome.PROVIDER_ERROR,null,budget.used(),invalid,rejected,ex.getClass().getSimpleName()+": "+ex.getMessage(),history);
            }
            history.add(new ChatMessage("assistant",response==null?"":response));
            ToolRequest request;
            try {
                request=ToolProtocol.parse(response,goalBookingId);
            } catch(ToolProtocol.ProtocolException ex) {
                invalid++;
                history.add(new ChatMessage("user",ToolProtocol.errorObservation(ex.getMessage())));
                continue;
            }
            ToolOutcome outcome=tools.execute(request);
            history.add(new ChatMessage("user",outcome.observation()));
            if (outcome.terminal()!=null) {
                return end(outcome.terminal(),outcome.proposalId(),budget.used(),invalid,rejected,"",history);
            }
            if (outcome.observation().startsWith("OBSERVATION ") && outcome.observation().contains("\"ok\":false")){
                rejected++;
            }
        }
        return end(AgentOutcome.STEP_LIMIT,null,budget.used(),invalid,rejected,"no terminal outcome in "+limit+" calls",history);
    }

    private static AgentResult end(AgentOutcome outcomes,String proposalId,int calls,int invalid,int rejected,String detail,List<ChatMessage> history) {
        return new AgentResult(outcomes,proposalId,calls,invalid,rejected,detail,history);
    }
}