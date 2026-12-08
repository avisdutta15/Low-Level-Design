package com.lld.lrucache.v3_ttl_pq_purge;

// Doubly Linked List with sentinel head/tail nodes
public class DoublyLinkedList {
    final Node head;
    final Node tail;

    public DoublyLinkedList() {
        head = new Node();
        tail = new Node();
        head.next = tail;
        tail.prev = head;
    }

    public void addFirst(Node node) {
        node.prev = head;
        node.next = head.next;
        head.next.prev = node;
        head.next = node;
    }

    public void remove(Node node) {
        node.prev.next = node.next;
        node.next.prev = node.prev;
        node.prev = null;
        node.next = null;
    }

    public Node removeLast() {
        if (isEmpty()) return null;
        Node last = tail.prev;
        remove(last);
        return last;
    }

    public Node peekLast() {
        if (isEmpty()) return null;
        return tail.prev;
    }

    public void moveToFront(Node node) {
        remove(node);
        addFirst(node);
    }

    public boolean isEmpty() {
        return head.next == tail;
    }
}
