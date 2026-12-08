package com.lld.inmemoryfilesystemv2.model;

public class File extends FileSystemNode {
    private String content;

    public File(String name, Directory parent) {
        super(name, parent);
        this.content = "";
    }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public int getSize() { return content.length(); }

    @Override
    public boolean isDirectory() { return false; }
}
