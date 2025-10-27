import java.util.*;
import java.util.concurrent.*;

/**
 * Raft Leader Election Implementation
 * - Ensures single leader at any time
 * - Handles leader failures
 * - Prevents split-brain
 */
public class RaftLeaderElection {
    private final Node localNode;
    private final List<Node> cluster;
    private final int electionTimeoutMin;
    private final int electionTimeoutMax;
    private final int heartbeatInterval;
    private final ScheduledExecutorService scheduler;
    private ScheduledFuture<?> electionTimer;
    private ScheduledFuture<?> heartbeatTimer;
    private volatile boolean running;
    private Integer currentLeader;
    
    public RaftLeaderElection(Node localNode, List<Node> cluster, 
                              int electionTimeoutMin, int electionTimeoutMax,
                              int heartbeatInterval) {
        this.localNode = localNode;
        this.cluster = new ArrayList<>(cluster);
        this.electionTimeoutMin = electionTimeoutMin;
        this.electionTimeoutMax = electionTimeoutMax;
        this.heartbeatInterval = heartbeatInterval;
        this.scheduler = Executors.newScheduledThreadPool(2);
        this.running = false;
        this.currentLeader = null;
    }
    
    /**
     * Start leader election protocol
     */
    public void start() {
        if (running) {
            return;
        }
        
        running = true;
        localNode.setRole(NodeRole.FOLLOWER);
        resetElectionTimer();
        
        System.out.println("[Node " + localNode.getId() + "] Started as FOLLOWER");
    }
    
    /**
     * Stop leader election
     */
    public void stop() {
        running = false;
        
        if (electionTimer != null) {
            electionTimer.cancel(false);
        }
        
        if (heartbeatTimer != null) {
            heartbeatTimer.cancel(false);
        }
        
        scheduler.shutdown();
        System.out.println("[Node " + localNode.getId() + "] Stopped");
    }
    
    /**
     * Reset election timer with random timeout
     */
    private void resetElectionTimer() {
        if (electionTimer != null) {
            electionTimer.cancel(false);
        }
        
        // Random timeout to prevent split votes
        int timeout = electionTimeoutMin + 
            new Random().nextInt(electionTimeoutMax - electionTimeoutMin);
        
        electionTimer = scheduler.schedule(
            this::startElection,
            timeout,
            TimeUnit.MILLISECONDS
        );
    }
    
    /**
     * Start election (become candidate)
     */
    private void startElection() {
        if (!running || localNode.getRole() == NodeRole.LEADER) {
            return;
        }
        
        // Become candidate
        localNode.setRole(NodeRole.CANDIDATE);
        localNode.setCurrentTerm(localNode.getCurrentTerm() + 1);
        localNode.setVotedFor(localNode.getId());
        localNode.resetVoteCount();
        localNode.incrementVoteCount(); // Vote for self
        
        System.out.println("\n[Node " + localNode.getId() + "] Starting election for term " + 
            localNode.getCurrentTerm());
        
        // Request votes from all nodes
        requestVotes();
        
        // Reset election timer in case we don't win
        resetElectionTimer();
    }
    
    /**
     * Request votes from all nodes
     */
    private void requestVotes() {
        VoteRequest request = new VoteRequest(
            localNode.getCurrentTerm(),
            localNode.getId()
        );
        
        for (Node node : cluster) {
            if (node.getId() == localNode.getId()) {
                continue;
            }
            
            System.out.println("[Node " + localNode.getId() + "] Requesting vote from Node " + 
                node.getId());
            
            // Simulate RPC call
            VoteResponse response = node.getId() < 1000 ? 
                handleVoteRequest(node, request) : null;
            
            if (response != null) {
                handleVoteResponse(response);
            }
        }
    }
    
    /**
     * Handle vote request from candidate
     */
    public VoteResponse handleVoteRequest(Node voter, VoteRequest request) {
        if (!running) {
            return new VoteResponse(localNode.getCurrentTerm(), false);
        }
        
        // Update term if request has higher term
        if (request.getTerm() > voter.getCurrentTerm()) {
            voter.setCurrentTerm(request.getTerm());
            voter.setRole(NodeRole.FOLLOWER);
            voter.setVotedFor(null);
        }
        
        // Grant vote if:
        // 1. Haven't voted in this term, OR voted for this candidate
        // 2. Candidate's term >= our term
        boolean voteGranted = false;
        
        if (request.getTerm() >= voter.getCurrentTerm() &&
            (voter.getVotedFor() == null || voter.getVotedFor() == request.getCandidateId())) {
            
            voter.setVotedFor(request.getCandidateId());
            voter.setCurrentTerm(request.getTerm());
            voteGranted = true;
            
            System.out.println("[Node " + voter.getId() + "] Granted vote to Node " + 
                request.getCandidateId() + " for term " + request.getTerm());
        } else {
            System.out.println("[Node " + voter.getId() + "] Denied vote to Node " + 
                request.getCandidateId());
        }
        
        return new VoteResponse(voter.getCurrentTerm(), voteGranted);
    }
    
    /**
     * Handle vote response
     */
    private void handleVoteResponse(VoteResponse response) {
        if (!running || localNode.getRole() != NodeRole.CANDIDATE) {
            return;
        }
        
        // Update term if response has higher term
        if (response.getTerm() > localNode.getCurrentTerm()) {
            localNode.setCurrentTerm(response.getTerm());
            localNode.setRole(NodeRole.FOLLOWER);
            localNode.setVotedFor(null);
            resetElectionTimer();
            return;
        }
        
        // Count vote
        if (response.isVoteGranted() && response.getTerm() == localNode.getCurrentTerm()) {
            localNode.incrementVoteCount();
            
            System.out.println("[Node " + localNode.getId() + "] Received vote. Total: " + 
                localNode.getVoteCount() + "/" + (cluster.size() + 1));
            
            // Check if won election (majority)
            int majority = (cluster.size() + 1) / 2 + 1;
            if (localNode.getVoteCount() >= majority) {
                becomeLeader();
            }
        }
    }
    
    /**
     * Become leader
     */
    private void becomeLeader() {
        if (!running) {
            return;
        }
        
        localNode.setRole(NodeRole.LEADER);
        currentLeader = localNode.getId();
        
        System.out.println("\n🎉 [Node " + localNode.getId() + "] Became LEADER for term " + 
            localNode.getCurrentTerm());
        
        // Cancel election timer
        if (electionTimer != null) {
            electionTimer.cancel(false);
        }
        
        // Start sending heartbeats
        startHeartbeats();
    }
    
    /**
     * Start sending heartbeats
     */
    private void startHeartbeats() {
        if (heartbeatTimer != null) {
            heartbeatTimer.cancel(false);
        }
        
        heartbeatTimer = scheduler.scheduleAtFixedRate(
            this::sendHeartbeats,
            0,
            heartbeatInterval,
            TimeUnit.MILLISECONDS
        );
    }
    
    /**
     * Send heartbeats to all followers
     */
    private void sendHeartbeats() {
        if (!running || localNode.getRole() != NodeRole.LEADER) {
            return;
        }
        
        Heartbeat heartbeat = new Heartbeat(
            localNode.getCurrentTerm(),
            localNode.getId()
        );
        
        System.out.println("[Leader " + localNode.getId() + "] Sending heartbeats");
        
        for (Node node : cluster) {
            if (node.getId() == localNode.getId()) {
                continue;
            }
            
            // Simulate RPC call
            if (node.getId() < 1000) {
                handleHeartbeat(node, heartbeat);
            }
        }
    }
    
    /**
     * Handle heartbeat from leader
     */
    public void handleHeartbeat(Node follower, Heartbeat heartbeat) {
        if (!running) {
            return;
        }
        
        // Update term if heartbeat has higher term
        if (heartbeat.getTerm() >= follower.getCurrentTerm()) {
            follower.setCurrentTerm(heartbeat.getTerm());
            follower.setRole(NodeRole.FOLLOWER);
            follower.setVotedFor(null);
            follower.updateHeartbeat();
            
            currentLeader = heartbeat.getLeaderId();
            
            System.out.println("[Node " + follower.getId() + "] Received heartbeat from Leader " + 
                heartbeat.getLeaderId());
        }
    }
    
    /**
     * Simulate leader failure
     */
    public void simulateLeaderFailure() {
        if (localNode.getRole() == NodeRole.LEADER) {
            System.out.println("\n💥 [Leader " + localNode.getId() + "] CRASHED!");
            
            if (heartbeatTimer != null) {
                heartbeatTimer.cancel(false);
            }
            
            running = false;
        }
    }
    
    /**
     * Get current leader
     */
    public Integer getCurrentLeader() {
        return currentLeader;
    }
    
    /**
     * Get cluster status
     */
    public void printStatus() {
        System.out.println("\n" + "=".repeat(60));
        System.out.println("CLUSTER STATUS");
        System.out.println("=".repeat(60));
        System.out.println("Local Node: " + localNode);
        System.out.println("Current Leader: " + (currentLeader != null ? currentLeader : "None"));
        System.out.println("Cluster Size: " + (cluster.size() + 1));
        System.out.println("=".repeat(60));
    }
}
