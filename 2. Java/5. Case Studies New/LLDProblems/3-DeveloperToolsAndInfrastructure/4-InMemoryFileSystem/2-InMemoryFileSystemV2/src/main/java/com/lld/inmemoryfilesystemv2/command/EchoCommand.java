package com.lld.inmemoryfilesystemv2.command;

import com.lld.inmemoryfilesystemv2.FileSystem;
import com.lld.inmemoryfilesystemv2.model.File;
import com.lld.inmemoryfilesystemv2.model.FileSystemNode;

public class EchoCommand implements Command {
    @Override
    public void execute(FileSystem fs, String[] args) {
        // echo "content" > filename
        if (args.length < 2) throw new RuntimeException("Usage: echo <content> > <file>");
        String content = args[0];
        String filePath = args[1];

        FileSystemNode node = fs.resolvePath(filePath);
        if (node.isDirectory()) throw new RuntimeException("Is a directory: " + filePath);
        ((File) node).setContent(content);
    }
}
