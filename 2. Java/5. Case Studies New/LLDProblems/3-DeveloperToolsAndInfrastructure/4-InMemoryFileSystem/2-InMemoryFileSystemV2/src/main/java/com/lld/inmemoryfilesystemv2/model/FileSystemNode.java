package com.lld.inmemoryfilesystemv2.model;

import java.time.LocalDateTime;

public abstract class FileSystemNode {
    private final String name;
    private Directory parent;
    private final LocalDateTime createdAt;

    public FileSystemNode(String name, Directory parent) {
        this.name = name;
        this.parent = parent;
        this.createdAt = LocalDateTime.now();
    }

    public String getName() { return name; }
    public Directory getParent() { return parent; }
    public void setParent(Directory parent) { this.parent = parent; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public abstract boolean isDirectory();
}
