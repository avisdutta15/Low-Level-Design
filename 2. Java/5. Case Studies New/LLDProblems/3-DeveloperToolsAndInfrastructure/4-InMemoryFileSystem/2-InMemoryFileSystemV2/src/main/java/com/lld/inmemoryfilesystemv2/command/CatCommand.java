package com.lld.inmemoryfilesystemv2.command;

import com.lld.inmemoryfilesystemv2.FileSystem;
import com.lld.inmemoryfilesystemv2.model.File;
import com.lld.inmemoryfilesystemv2.model.FileSystemNode;

public class CatCommand implements Command {
    @Override
    public void execute(FileSystem fs, String[] args) {
        if (args.length == 0) throw new RuntimeException("Usage: cat <file>");
        FileSystemNode node = fs.resolvePath(args[0]);
        if (node.isDirectory()) throw new RuntimeException("Is a directory: " + args[0]);
        System.out.println(((File) node).getContent());
    }
}
