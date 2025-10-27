/**
 * Node roles in leader election
 */
public enum NodeRole {
    FOLLOWER,   // Normal node, follows leader
    CANDIDATE,  // Competing to become leader
    LEADER      // Elected leader
}
