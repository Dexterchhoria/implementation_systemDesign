/**
 * Node in a distributed system
 * Can be a leader or follower
 */
public class Node {
    private final int id;
    private final String address;
    private NodeRole role;
    private int currentTerm;
    private Integer votedFor;
    private int voteCount;
    private long lastHeartbeat;
    
    public Node(int id, String address) {
        this.id = id;
        this.address = address;
        this.role = NodeRole.FOLLOWER;
        this.currentTerm = 0;
        this.votedFor = null;
        this.voteCount = 0;
        this.lastHeartbeat = System.currentTimeMillis();
    }
    
    public int getId() {
        return id;
    }
    
    public String getAddress() {
        return address;
    }
    
    public NodeRole getRole() {
        return role;
    }
    
    public void setRole(NodeRole role) {
        this.role = role;
    }
    
    public int getCurrentTerm() {
        return currentTerm;
    }
    
    public void setCurrentTerm(int term) {
        this.currentTerm = term;
    }
    
    public Integer getVotedFor() {
        return votedFor;
    }
    
    public void setVotedFor(Integer candidateId) {
        this.votedFor = candidateId;
    }
    
    public int getVoteCount() {
        return voteCount;
    }
    
    public void incrementVoteCount() {
        this.voteCount++;
    }
    
    public void resetVoteCount() {
        this.voteCount = 0;
    }
    
    public long getLastHeartbeat() {
        return lastHeartbeat;
    }
    
    public void updateHeartbeat() {
        this.lastHeartbeat = System.currentTimeMillis();
    }
    
    @Override
    public String toString() {
        return String.format("Node[id=%d, role=%s, term=%d]", id, role, currentTerm);
    }
}
