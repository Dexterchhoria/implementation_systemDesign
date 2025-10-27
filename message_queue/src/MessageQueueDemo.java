public class MessageQueueDemo {
    
    public static void main(String[] args) throws InterruptedException {
        System.out.println("=".repeat(60));
        System.out.println("MESSAGE QUEUE DEMONSTRATION");
        System.out.println("=".repeat(60));
        
        testSimpleQueue();
        testPriorityQueue();
        testPubSub();
        testProducerConsumer();
    }
    
    private static void testSimpleQueue() throws InterruptedException {
        System.out.println("\n1. SIMPLE FIFO QUEUE (Point-to-Point)");
        System.out.println("-".repeat(60));
        
        SimpleQueue queue = new SimpleQueue();
        
        System.out.println("Producer sending 5 messages:");
        for (int i = 1; i <= 5; i++) {
            Message msg = new Message("Task-" + i);
            queue.send(msg);
            System.out.println("  Sent: " + msg.getPayload());
        }
        
        System.out.println("\nConsumer receiving messages:");
        for (int i = 1; i <= 5; i++) {
            Message msg = queue.receive();
            System.out.println("  Received: " + msg.getPayload());
            queue.acknowledge(msg);
        }
        
        System.out.println("\n" + queue.getStats());
        System.out.println("\nUse case: Task distribution, order processing");
    }
    
    private static void testPriorityQueue() throws InterruptedException {
        System.out.println("\n\n2. PRIORITY QUEUE");
        System.out.println("-".repeat(60));
        
        PriorityMessageQueue queue = new PriorityMessageQueue();
        
        System.out.println("Sending messages with different priorities:");
        
        Message low1 = new Message("Low priority task 1", 1);
        Message low2 = new Message("Low priority task 2", 1);
        Message high1 = new Message("URGENT: Critical alert!", 10);
        Message medium = new Message("Medium priority task", 5);
        Message high2 = new Message("URGENT: System error!", 10);
        
        queue.send(low1);
        System.out.println("  Sent: " + low1.getPayload() + " (priority=" + low1.getPriority() + ")");
        
        queue.send(low2);
        System.out.println("  Sent: " + low2.getPayload() + " (priority=" + low2.getPriority() + ")");
        
        queue.send(high1);
        System.out.println("  Sent: " + high1.getPayload() + " (priority=" + high1.getPriority() + ")");
        
        queue.send(medium);
        System.out.println("  Sent: " + medium.getPayload() + " (priority=" + medium.getPriority() + ")");
        
        queue.send(high2);
        System.out.println("  Sent: " + high2.getPayload() + " (priority=" + high2.getPriority() + ")");
        
        System.out.println("\nConsumer receiving (high priority first):");
        while (!queue.isEmpty()) {
            Message msg = queue.receive();
            System.out.println("  Received: " + msg.getPayload() + " (priority=" + msg.getPriority() + ")");
            queue.acknowledge(msg);
        }
        
        System.out.println("\n" + queue.getStats());
        System.out.println("\nUse case: Alert systems, premium users, urgent orders");
    }
    
    private static void testPubSub() {
        System.out.println("\n\n3. PUBLISH-SUBSCRIBE (Broadcast)");
        System.out.println("-".repeat(60));
        
        PubSubQueue pubsub = new PubSubQueue("user.signup");
        
        // Create subscribers
        System.out.println("Creating subscribers:");
        
        PubSubQueue.Subscriber emailService = msg -> 
            System.out.println("  [Email Service] Sending welcome email for: " + msg.getPayload());
        
        PubSubQueue.Subscriber analyticsService = msg -> 
            System.out.println("  [Analytics] Recording signup event: " + msg.getPayload());
        
        PubSubQueue.Subscriber crmService = msg -> 
            System.out.println("  [CRM] Adding user to database: " + msg.getPayload());
        
        pubsub.subscribe(emailService);
        pubsub.subscribe(analyticsService);
        pubsub.subscribe(crmService);
        
        System.out.println("  ✓ Email Service subscribed");
        System.out.println("  ✓ Analytics Service subscribed");
        System.out.println("  ✓ CRM Service subscribed");
        
        System.out.println("\nPublishing message:");
        Message msg = new Message("user@example.com");
        System.out.println("Publisher: New user signup - " + msg.getPayload());
        
        System.out.println("\nAll subscribers receive message:");
        pubsub.publish(msg);
        
        System.out.println("\n" + pubsub.getStats());
        System.out.println("\nUse case: Event notifications, logging, real-time updates");
    }
    
    private static void testProducerConsumer() throws InterruptedException {
        System.out.println("\n\n4. PRODUCER-CONSUMER PATTERN (Multi-threaded)");
        System.out.println("-".repeat(60));
        
        SimpleQueue queue = new SimpleQueue();
        
        System.out.println("Starting 1 producer and 3 consumers...\n");
        
        // Producer thread
        Thread producer = new Thread(() -> {
            for (int i = 1; i <= 10; i++) {
                Message msg = new Message("Order-" + i);
                queue.send(msg);
                System.out.println("[Producer] Sent: " + msg.getPayload());
                
                try {
                    Thread.sleep(100); // Simulate work
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        });
        
        // Consumer threads
        Thread consumer1 = createConsumer(queue, "Consumer-1");
        Thread consumer2 = createConsumer(queue, "Consumer-2");
        Thread consumer3 = createConsumer(queue, "Consumer-3");
        
        // Start all threads
        producer.start();
        Thread.sleep(50); // Let producer start first
        consumer1.start();
        consumer2.start();
        consumer3.start();
        
        // Wait for completion
        producer.join();
        consumer1.join();
        consumer2.join();
        consumer3.join();
        
        System.out.println("\n" + queue.getStats());
        System.out.println("\nResult: Load balanced across 3 consumers");
        System.out.println("Use case: Scalable task processing, parallel workers");
    }
    
    private static Thread createConsumer(SimpleQueue queue, String name) {
        return new Thread(() -> {
            for (int i = 0; i < 4; i++) { // Each consumer processes ~3-4 messages
                try {
                    Message msg = queue.receive();
                    if (msg != null) {
                        System.out.println("[" + name + "] Processing: " + msg.getPayload());
                        Thread.sleep(200); // Simulate processing
                        queue.acknowledge(msg);
                        System.out.println("[" + name + "] Completed: " + msg.getPayload());
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        });
    }
}
