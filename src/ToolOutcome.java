record ToolOutcome(String observation,AgentOutcome terminal,String proposalId) {
    static ToolOutcome observe(String observation) { 
    return new ToolOutcome(observation,null,null); 
    }
}