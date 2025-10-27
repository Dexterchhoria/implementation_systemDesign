import java.io.Serializable;
import java.util.*;

/**
 * Gossip message exchanged between nodes
 * Contains membership information
 */
public class GossipMessage implements Serializable {
    private static final long serialVersionUID = 1L;
    
    private final String senderId;
    private final long timestamp;
    private final Map<String, NodeInfo> membershipList;
    
    public GossipMessage(String senderId, Map<String, NodeInfo> membershipList) {
        this.senderId = senderId;
        this.timestamp = System.currentTimeMillis();
        this.membershipList = new HashMap<>(membershipList);
    }
    
    public String getSenderId() {
        return senderId;
    }
    
    public long getTimestamp() {
        return timestamp;
    }
    
    public Map<String, NodeInfo> getMembershipList() {
        return membershipList;
    }
    
    /**
     * Node information in gossip message
     */
    public static class NodeInfo implements Serializable {
        private static final long serialVersionUID = 1L;
        
        private final String id;
        private final String address;
        private final int port;
        private final NodeState state;
        private final long heartbeat;
        private final Map<String, String> metadata;
        
        public NodeInfo(Node node) {
            this.id = node.getId();
            this.address = node.getAddress();
            this.port = node.getPort();
            this.state = node.getState();
            this.heartbeat = node.getHeartbeat();
            this.metadata = node.getMetadata();
        }
        
        public String getId() {
            return id;
        }
        
        public String getAddress() {
            return address;
        }
        
        public int getPort() {
            return port;
        }
        
        public NodeState getState() {
            return state;
        }
        
        public long getHeartbeat() {
            return heartbeat;
        }
        
        public Map<String, String> getMetadata() {
            return metadata;
        }
    }
}
