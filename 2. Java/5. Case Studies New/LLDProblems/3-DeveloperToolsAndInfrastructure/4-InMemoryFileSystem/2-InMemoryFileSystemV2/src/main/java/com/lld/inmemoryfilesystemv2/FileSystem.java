package com.lld.inmemoryfilesystemv2;

import com.lld.inmemoryfilesystemv2.model.Directory;
import com.lld.inmemoryfilesystemv2.model.FileSystemNode;

public class FileSystem {
    private final Directory root;
    private Directory currentDirectory;

    public FileSystem() {
        this.root = new Directory("/", null);
        this.currentDirectory = root;
    }

    public Directory getRoot() { return root; }
    public Directory getCurrentDirectory() { return currentDirectory; }
    public void setCurrentDirectory(Directory dir) { this.currentDirectory = dir; }

    /**
     * Resolves a path string to a FileSystemNode.
     * Handles absolute (/home/user), relative (docs), and parent (..) navigation.
     */
    public FileSystemNode resolvePath(String path) {
        // Start from root if absolute, else from current directory
        FileSystemNode current = path.startsWith("/") ? root : currentDirectory;
        String[] parts = path.split("/");

        for (String part : parts) {
            if (part.isEmpty() || part.equals(".")) continue;
            if (part.equals("..")) {
                if (current.getParent() != null) current = current.getParent();
                continue;
            }
            if (!current.isDirectory()) {
                throw new RuntimeException("Not a directory: " + current.getName());
            }
            FileSystemNode child = ((Directory) current).getChild(part);
            if (child == null) throw new RuntimeException("Not found: " + part);
            current = child;
        }
        return current;
    }

    /**
     * Resolves the parent directory of a path and returns [parentDir, childName].
     * e.g., "/home/docs" > [Directory "/home", "docs"]
     */
    public Object[] resolveParentAndName(String path) {
        int lastSlash = path.lastIndexOf('/');
        String parentPath;
        String childName;

        if (lastSlash == -1) {
            // relative, no slash > parent is currentDirectory
            parentPath = ".";
            childName = path;
        } else if (lastSlash == 0) {
            // like "/docs" > parent is root
            parentPath = "/";
            childName = path.substring(1);
        } else {
            parentPath = path.substring(0, lastSlash);
            childName = path.substring(lastSlash + 1);
        }

        FileSystemNode parent = resolvePath(parentPath);
        if (!parent.isDirectory()) throw new RuntimeException("Not a directory: " + parentPath);
        return new Object[]{(Directory) parent, childName};
    }

    /**
     * Builds the full path string by walking parent pointers to root.
     */
    public String getCurrentPath() {
        if (currentDirectory == root) return "/";

        StringBuilder path = new StringBuilder();
        Directory dir = currentDirectory;
        while (dir != null && dir != root) {
            path.insert(0, "/" + dir.getName());
            dir = (Directory) dir.getParent();
        }
        return path.toString();
    }
}
