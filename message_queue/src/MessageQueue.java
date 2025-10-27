/**
 * Message Queue interface
 */
public interface MessageQueue {
    /**
     * Send a message to the queue
     * @param message The message to send
     */
    void send(Message message);
    
    /**
     * Receive a message from the queue (blocking)
     * @return The next message, or null if queue is empty
     */
    Message receive();
    
    /**
     * Acknowledge message processing
     * @param message The message to acknowledge
     */
    void acknowledge(Message message);
    
    /**
     * Get queue size
     * @return Number of messages in queue
     */
    int size();
    
    /**
     * Check if queue is empty
     * @return true if empty
     */
    boolean isEmpty();
}
