import java.util.HashMap;

/**
 * LRU (Least Recently Used) Cache
 * - O(1) get and put operations
 * - Uses HashMap + Doubly Linked List
 * - Most commonly used cache eviction policy
 */
public class LRUCache<K, V> implements Cache<K, V> {
    private final int capacity;
    private final HashMap<K, Node<K, V>> map;
    private final DoublyLinkedList<K, V> list;
    private int hits = 0;
    private int misses = 0;
    
    private static class Node<K, V> {
        K key;
        V value;
        Node<K, V> prev;
        Node<K, V> next;
        
        Node(K key, V value) {
            this.key = key;
            this.value = value;
        }
    }
    
    private static class DoublyLinkedList<K, V> {
        Node<K, V> head;
        Node<K, V> tail;
        
        DoublyLinkedList() {
            head = new Node<>(null, null);
            tail = new Node<>(null, null);
            head.next = tail;
            tail.prev = head;
        }
        
        void addToFront(Node<K, V> node) {
            node.next = head.next;
            node.prev = head;
            head.next.prev = node;
            head.next = node;
        }
        
        void remove(Node<K, V> node) {
            node.prev.next = node.next;
            node.next.prev = node.prev;
        }
        
        Node<K, V> removeLast() {
            if (tail.prev == head) return null;
            Node<K, V> last = tail.prev;
            remove(last);
            return last;
        }
        
        void moveToFront(Node<K, V> node) {
            remove(node);
            addToFront(node);
        }
    }
    
    public LRUCache(int capacity) {
        this.capacity = capacity;
        this.map = new HashMap<>();
        this.list = new DoublyLinkedList<>();
    }
    
    @Override
    public V get(K key) {
        Node<K, V> node = map.get(key);
        if (node == null) {
            misses++;
            return null;
        }
        
        hits++;
        list.moveToFront(node);
        return node.value;
    }
    
    @Override
    public void put(K key, V value) {
        Node<K, V> node = map.get(key);
        
        if (node != null) {
            // Update existing node
            node.value = value;
            list.moveToFront(node);
        } else {
            // Add new node
            Node<K, V> newNode = new Node<>(key, value);
            map.put(key, newNode);
            list.addToFront(newNode);
            
            // Evict if over capacity
            if (map.size() > capacity) {
                Node<K, V> removed = list.removeLast();
                if (removed != null) {
                    map.remove(removed.key);
                }
            }
        }
    }
    
    @Override
    public int size() {
        return map.size();
    }
    
    @Override
    public String getStats() {
        int total = hits + misses;
        double hitRate = total > 0 ? (hits * 100.0 / total) : 0;
        return String.format("Hits: %d, Misses: %d, Hit Rate: %.2f%%", 
            hits, misses, hitRate);
    }
}
