package com.lld.inmemoryfilesystemv1;

import com.lld.inmemoryfilesystemv1.model.Directory;
import com.lld.inmemoryfilesystemv1.model.File;
import com.lld.inmemoryfilesystemv1.model.Node;

// File System is the main component which manages the data
// MakeDirectory(path) -> creates new directory
// Touch(path) -> creates new file
// List(path) -> Lists entries in a directory. If no path given, lists CurrentDirectory.
// has a root directory ('/') whose parent is null
// has a currentDirectory initialized to root.
public class FileSystem {
    private final Directory root;

    public FileSystem(){
        this.root = new Directory("/", null);
    }

    public void makeDirectory(String path){
        // 1. From given path get the parent path the directory to add 
        String parentPath = getParentPath(path);        //  /home/users/abc -> /home/users
        String name = getChildName(path);               //  /home/users/abc -> /abc
        
        // 2. Navigate to parent directory
        Directory parent = navigateToDirectory(parentPath);    // navigate to /home/users 

        // 3. Create the directory and link with parent.
        Directory newDirectory = new Directory(name, parent);
        parent.addChild(newDirectory);
    }

    public void touch(String path){
        // 1. From given path get the parent path the directory to add 
        String parentPath = getParentPath(path);        //  /home/users/abc -> /home/users
        String name = getChildName(path);               //  /home/users/abc -> /abc
        
        // 2. Navigate to parent directory
        Directory parent = navigateToDirectory(parentPath);    // navigate to /home/users 

        // 3. Create a file and link with parent
        File newFile = new File(name, parent);
        parent.addChild(newFile);
    }

    public String cat(String path){
        Node node = navigateToDirectory(path);
        if(node.isDirectory())
            throw new RuntimeException("Not a file path");
        return ((File)node).getContent();
    }

    // -- private --
    private String getParentPath(String path){
        int lastIndex = path.lastIndexOf('/');

        // path -> "/home" > parent is root
        if(lastIndex == 0)
            return "/";

        // path -> "/home/users/abc" -> parent is /home/users
        return path.substring(0, lastIndex);
    }

    private String getChildName(String path){
        int lastIndex = path.lastIndexOf('/');

        // path -> "/home" > parent is root and child name = home
        if(lastIndex == 0)
            return path.substring(1);

        // path -> "/home/users/abc" -> childName is abc
        return path.substring(lastIndex+1);
    }

    private Directory navigateToDirectory(String path){
        if(path.equals("/")) 
            return root;
        
        Directory current = root;
        String[] parts = path.split("/");

        for(String part : parts){
            if(part.isEmpty()) continue;

            if(!current.isDirectory())
                throw new RuntimeException("Not a directory: " + current.getName());

            Node childNode = current.getChild(part);
            if(childNode == null)
                throw new RuntimeException(part + " not found");
            current = (Directory)childNode;
        }
        return current;
    }
}
