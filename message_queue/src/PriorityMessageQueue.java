import java.util.PriorityQueue;
import java.util.Comparator;

/**
 * Priority Message Queue
 * - Higher priority messages processed first
 * - Within same priority, FIFO order
 */
public class PriorityMessageQueue implements MessageQueue {
    private final PriorityQueue<Message> queue;
    private int totalSent = 0;
    private int totalReceived = 0;
    private int totalAcknowledged = 0;
    
    public PriorityMessageQueue() {
        // Higher priority first, then FIFO (timestamp)
        this.queue = new PriorityQueue<>(
            Comparator.comparingInt(Message::getPriority).reversed()
                .thenComparingLong(Message::getTimestamp)
        );
    }
    
    @Override
    public synchronized void send(Message message) {
        queue.offer(message);
        totalSent++;
        notifyAll();
    }
    
    @Override
    public synchronized Message receive() {
        while (queue.isEmpty()) {
            try {
                wait();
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
