/**
 * Heartbeat message from leader (AppendEntries RPC in Raft)
 */
public class Heartbeat {
    private final int term;
    private final int leaderId;
    
    public Heartbeat(int term, int leaderId) {
        this.term = term;
        this.leaderId = leaderId;
    }
    
    public int getTerm() {
        return term;
    }
    
    public int getLeaderId() {
        return leaderId;
    }
    
    @Override
    public String toString() {
        return String.format("Heartbeat[term=%d, leader=%d]", term, leaderId);
    }
}
