import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Publish-Subscribe Message Queue
 * - One message delivered to ALL subscribers
 * - Broadcast pattern
 */
public class PubSubQueue {
    private final String topic;
    private final List<Subscriber> subscribers;
    private int totalPublished = 0;
    
    public PubSubQueue(String topic) {
        this.topic = topic;
        this.subscribers = new CopyOnWriteArrayList<>();
    }
    
    public void subscribe(Subscriber subscriber) {
        subscribers.add(subscriber);
    }
    
    public void unsubscribe(Subscriber subscriber) {
        subscribers.remove(subscriber);
    }
    
    public synchronized void publish(Message message) {
        totalPublished++;
        
        // Deliver to all subscribers
        for (Subscriber subscriber : subscribers) {
            subscriber.onMessage(message);
        }
    }
    
    public String getTopic() {
        return topic;
    }
    
    public int getSubscriberCount() {
        return subscribers.size();
    }
    
    public String getStats() {
        return String.format("Topic: %s, Subscribers: %d, Published: %d",
            topic, subscribers.size(), totalPublished);
    }
    
    /**
     * Subscriber interface
     */
    public interface Subscriber {
        void onMessage(Message message);
    }
}
