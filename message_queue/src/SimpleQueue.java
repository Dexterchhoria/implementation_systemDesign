import java.util.LinkedList;
import java.util.Queue;

/**
 * Simple FIFO Message Queue
 * - First In First Out
 * - Point-to-point pattern
 * - Thread-safe
 */
public class SimpleQueue implements MessageQueue {
    private final Queue<Message> queue;
    private int totalSent = 0;
    private int totalReceived = 0;
    private int totalAcknowledged = 0;
    
    public SimpleQueue() {
        this.queue = new LinkedList<>();
    }
    
    @Override
    public synchronized void send(Message message) {
        queue.offer(message);
        totalSent++;
        notifyAll(); // Wake up waiting consumers
    }
    
    @Override
    public synchronized Message receive() {
        while (queue.isEmpty()) {
            try {
                wait(); // Wait for messages
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return null;
            }
        }
        
        Message message = queue.poll();
        if (message != null) {
            totalReceived++;
        }
        return message;
    }
    
    @Override
    public synchronized void acknowledge(Message message) {
        message.acknowledge();
        totalAcknowledged++;
    }
    
    @Override
    public synchronized int size() {
        return queue.size();
    }
    
    @Override
    public synchronized boolean isEmpty() {
        return queue.isEmpty();
    }
    
    public String getStats() {
        return String.format("Sent: %d, Received: %d, Acknowledged: %d, Pending: %d",
            totalSent, totalReceived, totalAcknowledged, size());
    }
}
