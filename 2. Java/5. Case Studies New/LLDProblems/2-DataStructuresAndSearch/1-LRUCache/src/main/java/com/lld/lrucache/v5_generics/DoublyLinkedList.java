package com.lld.lrucache.v5_generics;

// Generic Doubly Linked List with sentinel head/tail nodes
public class DoublyLinkedList<K, V> {
    final Node<K, V> head;
    final Node<K, V> tail;

    public DoublyLinkedList() {
        head = new Node<>();
        tail = new Node<>();
        head.next = tail;
        tail.prev = head;
    }

    public void addFirst(Node<K, V> node) {
        node.prev = head;
        node.next = head.next;
        head.next.prev = node;
        head.next = node;
    }

    public void remove(Node<K, V> node) {
        node.prev.next = node.next;
        node.next.prev = node.prev;
        node.prev = null;
        node.next = null;
    }

    public Node<K, V> removeLast() {
        if (isEmpty()) return null;
        Node<K, V> last = tail.prev;
        remove(last);
        return last;
    }

    public Node<K, V> peekLast() {
        if (isEmpty()) return null;
        return tail.prev;
    }

    public void moveToFront(Node<K, V> node) {
        remove(node);
        addFirst(node);
    }

    public boolean isEmpty() {
        return head.next == tail;
    }
}
