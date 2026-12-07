public final class AttemptBudget {
    private final int limit;
    private /*@ spec_public @*/ int remaining;
    /*@ private invariant
    @     limit > 0 && remaining >= 0 && remaining <= limit;
    @*/
    public AttemptBudget(int limit) {
        if(limit<=0) {
            throw new IllegalArgumentException("Limit must be positive.");
        }
        this.limit=limit;
        this.remaining=limit;
    }
    /*@ public normal_behavior
    @ requires remaining > 0;
    @ assignable remaining;
    @ ensures remaining == \old(remaining) - 1;
    @ also
    @ public exceptional_behavior
    @ requires remaining == 0;
    @ assignable \nothing;
    @ signals_only IllegalStateException;
    @ signals (IllegalStateException ex)
    @     remaining == \old(remaining);
    @*/

    public void consume(){
        if (remaining==0) {
            throw new IllegalStateException("No attempts remaining.");
        }
        remaining--;
    }
    public int remaining() {
        return remaining;
    }
    public int limit() {
        return limit;
    }
    public int used() {
        return limit-remaining;
    }
}