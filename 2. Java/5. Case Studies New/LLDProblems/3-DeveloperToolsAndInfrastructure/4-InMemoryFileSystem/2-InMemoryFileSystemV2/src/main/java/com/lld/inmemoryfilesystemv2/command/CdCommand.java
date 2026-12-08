package com.lld.inmemoryfilesystemv2.command;

import com.lld.inmemoryfilesystemv2.FileSystem;
import com.lld.inmemoryfilesystemv2.model.Directory;
import com.lld.inmemoryfilesystemv2.model.FileSystemNode;

public class CdCommand implements Command {
    @Override
    public void execute(FileSystem fs, String[] args) {
        if (args.length == 0) throw new RuntimeException("Usage: cd <path>");
        FileSystemNode target = fs.resolvePath(args[0]);
        if (!target.isDirectory()) throw new RuntimeException("Not a directory: " + args[0]);
        fs.setCurrentDirectory((Directory) target);
    }
}
