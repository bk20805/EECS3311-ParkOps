import java.util.List;
record AgentResult(AgentOutcome outcome,String proposalId,int modelCalls,int invalidResponses,int toolRejections,String detail,List<ChatMessage>script) {
    AgentResult{script=List.copyOf(script);}
}