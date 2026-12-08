package com.lld.inmemoryfilesystemv2.model;

import java.util.HashMap;
import java.util.Map;

public class Directory extends FileSystemNode {
    private final Map<String, FileSystemNode> children = new HashMap<>();

    public Directory(String name, Directory parent) {
        super(name, parent);
    }

    public void addChild(FileSystemNode node) {
        node.setParent(this);
        FileSystemNode existing = children.putIfAbsent(node.getName(), node);
        if(existing != null){
            throw new RuntimeException("Already Exists: " + node.getName());
        }
    }

    public FileSystemNode getChild(String name) { return children.get(name); }
    public Map<String, FileSystemNode> getChildren() { return children; }

    @Override
    public boolean isDirectory() { return true; }
}
