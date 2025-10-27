/**
 * Vote request message (RequestVote RPC in Raft)
 */
public class VoteRequest {
    private final int term;
    private final int candidateId;
    
    public VoteRequest(int term, int candidateId) {
        this.term = term;
        this.candidateId = candidateId;
    }
    
    public int getTerm() {
        return term;
    }
    
    public int getCandidateId() {
        return candidateId;
    }
    
    @Override
    public String toString() {
        return String.format("VoteRequest[term=%d, candidate=%d]", term, candidateId);
    }
}
