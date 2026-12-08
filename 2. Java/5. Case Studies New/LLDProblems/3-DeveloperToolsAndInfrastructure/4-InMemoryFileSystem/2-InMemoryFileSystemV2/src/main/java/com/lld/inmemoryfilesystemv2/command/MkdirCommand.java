package com.lld.inmemoryfilesystemv2.command;

import com.lld.inmemoryfilesystemv2.FileSystem;
import com.lld.inmemoryfilesystemv2.model.Directory;

public class MkdirCommand implements Command {
    @Override
    public void execute(FileSystem fs, String[] args) {
        // 1. Validate args
        if (args.length == 0)
            throw new RuntimeException("Usage: mkdir <path>");
        // 2.
        Object[] result = fs.resolveParentAndName(args[0]);
        Directory parent = (Directory) result[0];
        String name = (String) result[1];
        parent.addChild(new Directory(name, parent));
    }
}
