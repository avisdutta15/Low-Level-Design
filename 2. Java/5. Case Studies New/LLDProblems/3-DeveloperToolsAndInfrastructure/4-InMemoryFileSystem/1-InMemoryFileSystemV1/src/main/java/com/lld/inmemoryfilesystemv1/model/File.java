package com.lld.inmemoryfilesystemv1.model;

// File has content
public class File extends Node{

    private String content;

    public File(String name, Directory parent) {
        super(name, parent);
        this.content = "";
    }

    @Override
    public boolean isDirectory() {
        return false;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public int getSize(){
        return this.content.length();
    }
}
