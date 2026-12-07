import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
public final class ToolProtocol {
    public static final class ProtocolException extends Exception {
        private static final long serialVersionUID=1L;
        public ProtocolException(String message) {
            super(message); 
        }
    }
    private static final Set<String> KEYS=Set.of("tool","bookingId","targetId");
    static final int MAX_RESPONSE_CHARS=4096;

    private ToolProtocol() {

    }

    public static String systemPrompt(String goalBookingId) {
        return "You are a parking operations agent. Your Goal is to resolve booking "+goalBookingId
            +" affected by the closure of space A17. Reply with exactly one JSON object and nothing else, with exactly three "
            +"string properties: {\"tool\":\"<TOOL>\",\"bookingId\":\"" + goalBookingId + "\",\"targetId\":\"\"}. "
            +"Allowed tools: READ_BOOKING, LIST_ALTERNATIVES, PROPOSE_REASSIGNMENT, FINISH. Call READ_BOOKING first, then "
            +"LIST_ALTERNATIVES, then PROPOSE_REASSIGNMENT with targetId set to a listed space (targetId is empty for every "
            +"other tool). FINISH means no action. You cannot approve anything: a human operator decides. "
            +"Tool results arrive as messages starting with OBSERVATION.";
    }
    
    public static ToolRequest parse(String response,String goalBookingId) throws ProtocolException {
        if(response==null) {
            throw new ProtocolException("empty response");
        }
        if(response.length()>MAX_RESPONSE_CHARS) {
            throw new ProtocolException("response too long");
        }
        Map<String, Object> obj;
        try {
            obj=MiniJson.object(MiniJson.parse(response));
        } catch (IllegalArgumentException ex) {
            throw new ProtocolException("malformed JSON: "+ex.getMessage());
        }
        if(!obj.keySet().equals(KEYS)) {
            throw new ProtocolException("exactly the properties tool,bookingId,targetId are required; got "+obj.keySet());
        }
        for(Map.Entry<String,Object> e:obj.entrySet()) {
            if(!(e.getValue() instanceof String)) {
                throw new ProtocolException("property "+e.getKey()+" must be a string");
            }
        }
        Tool tool;
        try {
            tool=Tool.valueOf((String) obj.get("tool"));
        } catch (IllegalArgumentException ex) {
            throw new ProtocolException("unknown tool");
        }
        String bookingId=(String) obj.get("bookingId");
        String targetId=(String) obj.get("targetId");
        if(!goalBookingId.equals(bookingId)) {
            throw new ProtocolException("bookingId must be the assigned goal booking "+goalBookingId);
        }
        if(tool==Tool.PROPOSE_REASSIGNMENT) {
            try{
                DomainRules.requireIdentifier(targetId);
                } catch(IllegalArgumentException ex){
                    throw new ProtocolException("targetId must be a valid identifier for PROPOSE_REASSIGNMENT");
                
            }
        } else if (!targetId.isEmpty()) {
            throw new ProtocolException("targetId must be empty for "+tool);
        }
        return new ToolRequest(tool,bookingId,targetId);
    }

    public static String observation(boolean ok, Map<String,Object> fields) {
        Map<String, Object> body=new LinkedHashMap<>();
        body.putAll(fields);
        body.put("ok",ok);
        return "OBSERVATION "+MiniJson.stringify(body);
    }
    public static String errorObservation(String message) {
        return observation(false,Map.of("error",message));
    }
    static List<ChatMessage> initial(String goalBookingId) {
        return List.of(new ChatMessage("system",systemPrompt(goalBookingId)),new ChatMessage("user","Resolve the booking affected by the closure of A17."));
    }
}
