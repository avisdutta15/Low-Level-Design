package com.lld.lrucache.v1_basic_eviction;

// Doubly Linked List with sentinel head/tail nodes
// head = MRU position, tail = LRU position
public class DoublyLinkedList {
    final Node head;  // sentinel
    final Node tail;  // sentinel

    public DoublyLinkedList() {
        head = new Node();                  // dummy -- never holds real data
        tail = new Node();                  // dummy -- never holds real data
        head.next = tail;                   // empty list: head <-> tail
        tail.prev = head;
    }

    // Add node right after head (MRU position)
    public void addFirst(Node node) {
        node.prev = head;                   // head <- node
        node.next = head.next;              // head <- node -> next
        head.next.prev = node;              // head <- node <=> next
        head.next = node;                   // head <=>node <=> next
    }

    // Remove a node from its current position -- O(1) pointer surgery
    public void remove(Node node) {
        node.prev.next = node.next;         // skip over node going forward
        node.next.prev = node.prev;         // skip over node going backward
        node.prev = null;                   // detach
        node.next = null;                   // detach
    }

    // Remove and return the last real node (LRU position -- just before tail sentinel)
    public Node removeLast() {
        if (isEmpty()) return null;
        Node last = tail.prev;
        remove(last);
        return last;
    }

    // Peek at the last real node without removing
    public Node peekLast() {
        if (isEmpty()) return null;
        return tail.prev;
    }

    // Move existing node to front (MRU position)
    public void moveToFront(Node node) {
        remove(node);
        addFirst(node);
    }

    public boolean isEmpty() {
        return head.next == tail;
    }
}
