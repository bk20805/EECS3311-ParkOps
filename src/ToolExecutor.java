@FunctionalInterface
interface ToolExecutor {
    ToolOutcome execute(ToolRequest request);
}