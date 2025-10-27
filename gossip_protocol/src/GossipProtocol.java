import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;

/**
 * Gossip Protocol Implementation
 * - Peer-to-peer communication
 * - Eventual consistency
 * - Failure detection
 */
public class GossipProtocol {
    private final Node localNode;
    private final Map<String, Node> membershipList;
    private final int gossipInterval; // milliseconds
    private final int gossipFanout; // number of nodes to gossip with
    private final long failureTimeout; // milliseconds
    private final ScheduledExecutorService scheduler;
    private volatile boolean running;
    
    public GossipProtocol(Node localNode, int gossipInterval, int gossipFanout, long failureTimeout) {
        this.localNode = localNode;
        this.membershipList = new ConcurrentHashMap<>();
        this.gossipInterval = gossipInterval;
        this.gossipFanout = gossipFanout;
        this.failureTimeout = failureTimeout;
        this.scheduler = Executors.newScheduledThreadPool(2);
        this.running = false;
        
        // Add self to membership list
        membershipList.put(localNode.getId(), localNode);
    }
    
    /**
     * Start gossip protocol
     */
    public void start() {
        if (running) {
            return;
        }
        
        running = true;
        
        // Schedule periodic gossip
        scheduler.scheduleAtFixedRate(
            this::gossip,
            gossipInterval,
            gossipInterval,
            TimeUnit.MILLISECONDS
        );
        
        // Schedule periodic failure detection
        scheduler.scheduleAtFixedRate(
            this::detectFailures,
            failureTimeout,
            failureTimeout,
            TimeUnit.MILLISECONDS
        );
        
        System.out.println("[Gossip] Started on node: " + localNode.getId());
    }
    
    /**
     * Stop gossip protocol
     */
    public void stop() {
        running = false;
        scheduler.shutdown();
        System.out.println("[Gossip] Stopped on node: " + localNode.getId());
    }
    
    /**
     * Gossip with random nodes
     */
    private void gossip() {
        if (!running) {
            return;
        }
        
        // Increment local heartbeat
        localNode.incrementHeartbeat();
        
        // Select random nodes to gossip with
        List<Node> targets = selectGossipTargets();
        
        if (targets.isEmpty()) {
            return;
        }
        
        // Create gossip message
        GossipMessage message = createGossipMessage();
        
        // Send to targets
        for (Node target : targets) {
            sendGossip(target, message);
        }
    }
    
    /**
     * Select random nodes for gossip
     */
    private List<Node> selectGossipTargets() {
        List<Node> aliveNodes = membershipList.values().stream()
            .filter(n -> !n.getId().equals(localNode.getId()))
            .filter(n -> n.getState() == NodeState.ALIVE)
            .collect(Collectors.toList());
        
        if (aliveNodes.isEmpty()) {
            return Collections.emptyList();
        }
        
        // Randomly select up to gossipFanout nodes
        Collections.shuffle(aliveNodes);
        return aliveNodes.stream()
            .limit(gossipFanout)
            .collect(Collectors.toList());
    }
    
    /**
     * Create gossip message with membership info
     */
    private GossipMessage createGossipMessage() {
        Map<String, GossipMessage.NodeInfo> membershipInfo = new HashMap<>();
        
        for (Node node : membershipList.values()) {
            membershipInfo.put(node.getId(), new GossipMessage.NodeInfo(node));
        }
        
        return new GossipMessage(localNode.getId(), membershipInfo);
    }
    
    /**
     * Send gossip message to target
     */
    private void sendGossip(Node target, GossipMessage message) {
        System.out.println("[Gossip] " + localNode.getId() + " → " + target.getId());
        
        // Simulate network transmission
        // In real implementation, this would be UDP/TCP send
        receiveGossip(target.getId(), message);
    }
    
    /**
     * Receive gossip message from another node
     */
    public void receiveGossip(String receiverId, GossipMessage message) {
        if (!running) {
            return;
        }
        
        System.out.println("[Gossip] " + receiverId + " ← " + message.getSenderId());
        
        // Merge membership information
        for (Map.Entry<String, GossipMessage.NodeInfo> entry : 
             message.getMembershipList().entrySet()) {
            
            String nodeId = entry.getKey();
            GossipMessage.NodeInfo info = entry.getValue();
            
            Node existingNode = membershipList.get(nodeId);
            
            if (existingNode == null) {
                // New node discovered
                Node newNode = new Node(info.getId(), info.getAddress(), info.getPort());
                newNode.setState(info.getState());
                newNode.setHeartbeat(info.getHeartbeat());
                membershipList.put(nodeId, newNode);
                
                System.out.println("[Gossip] Discovered new node: " + nodeId);
                
            } else if (info.getHeartbeat() > existingNode.getHeartbeat()) {
                // Update with newer information
                existingNode.setHeartbeat(info.getHeartbeat());
                existingNode.setState(info.getState());
                
                System.out.println("[Gossip] Updated node: " + nodeId + 
                    " (heartbeat: " + info.getHeartbeat() + ")");
            }
        }
    }
    
    /**
     * Detect failed nodes
     */
    private void detectFailures() {
        if (!running) {
            return;
        }
        
        long currentTime = System.currentTimeMillis();
        
        for (Node node : membershipList.values()) {
            if (node.getId().equals(localNode.getId())) {
                continue; // Skip self
            }
            
            long timeSinceUpdate = currentTime - node.getLastUpdateTime();
            
            if (node.getState() == NodeState.ALIVE && timeSinceUpdate > failureTimeout) {
                // Mark as suspected
                node.updateState(NodeState.SUSPECTED);
                System.out.println("[Failure Detection] Node suspected: " + node.getId());
                
            } else if (node.getState() == NodeState.SUSPECTED && 
                       timeSinceUpdate > failureTimeout * 2) {
                // Mark as dead
                node.updateState(NodeState.DEAD);
                System.out.println("[Failure Detection] Node dead: " + node.getId());
            }
        }
    }
    
    /**
     * Add a node to the cluster
     */
    public void addNode(Node node) {
        membershipList.put(node.getId(), node);
        System.out.println("[Gossip] Added node: " + node.getId());
    }
    
    /**
     * Simulate node failure
     */
    public void simulateFailure() {
        running = false;
        localNode.updateState(NodeState.DEAD);
        System.out.println("[Gossip] Node failed: " + localNode.getId());
    }
    
    /**
     * Get membership list
     */
    public Map<String, Node> getMembershipList() {
        return new HashMap<>(membershipList);
    }
    
    /**
     * Get alive nodes
     */
    public List<Node> getAliveNodes() {
        return membershipList.values().stream()
            .filter(n -> n.getState() == NodeState.ALIVE)
            .collect(Collectors.toList());
    }
    
    /**
     * Print membership status
     */
    public void printMembership() {
        System.out.println("\n" + "=".repeat(60));
        System.out.println("MEMBERSHIP LIST - Node: " + localNode.getId());
        System.out.println("=".repeat(60));
        
        Map<NodeState, Long> stateCounts = membershipList.values().stream()
            .collect(Collectors.groupingBy(Node::getState, Collectors.counting()));
        
        System.out.println("Total Nodes: " + membershipList.size());
        System.out.println("Alive: " + stateCounts.getOrDefault(NodeState.ALIVE, 0L));
        System.out.println("Suspected: " + stateCounts.getOrDefault(NodeState.SUSPECTED, 0L));
        System.out.println("Dead: " + stateCounts.getOrDefault(NodeState.DEAD, 0L));
        System.out.println();
        
        for (Node node : membershipList.values()) {
            String marker = node.getId().equals(localNode.getId()) ? " (self)" : "";
            System.out.println("  " + node + marker);
        }
        
        System.out.println("=".repeat(60));
    }
}
