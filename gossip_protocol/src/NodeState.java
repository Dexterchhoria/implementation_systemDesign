/**
 * Node states in gossip protocol
 */
public enum NodeState {
    ALIVE,      // Node is healthy and responding
    SUSPECTED,  // Node might be down (missed heartbeats)
    DEAD        // Node is confirmed dead
}
