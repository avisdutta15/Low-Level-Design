package com.lld.inmemoryfilesystemv1.model;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// A Directory has a list of Children Nodes
// We can add a child node (file / directory) to the directory
// We can get the list of children nodes (file / directory)
// We can get a child node from the directory
// We can check if it has a child node
public class Directory extends Node{
    private final Map<String, Node> children = new ConcurrentHashMap<>();

    public Directory(String name, Directory parent) {
        super(name, parent);
    }

    public void addChild(Node node){
        node.setParent(this);
        Node existing = children.putIfAbsent(node.getName(), node);
        if(existing != null){
            throw new RuntimeException("Already Exists: " + node.getName());
        }
    }

    public Node getChild(String name){
        return children.get(name);
    }

    public boolean hasChild(String name){
        return children.get(name) != null;
    }

    // -- overrides --
    @Override
    public boolean isDirectory(){ return true; }

    // -- getters and setters --
    public Map<String, Node> getChildren() {
        return children;
    }
}
