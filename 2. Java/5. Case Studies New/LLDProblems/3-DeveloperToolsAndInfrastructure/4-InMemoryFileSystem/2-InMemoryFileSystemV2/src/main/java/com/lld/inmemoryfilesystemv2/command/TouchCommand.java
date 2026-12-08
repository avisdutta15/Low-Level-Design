package com.lld.inmemoryfilesystemv2.command;

import com.lld.inmemoryfilesystemv2.FileSystem;
import com.lld.inmemoryfilesystemv2.model.Directory;
import com.lld.inmemoryfilesystemv2.model.File;

public class TouchCommand implements Command {
    @Override
    public void execute(FileSystem fs, String[] args) {
        if (args.length == 0) throw new RuntimeException("Usage: touch <path>");
        Object[] result = fs.resolveParentAndName(args[0]);
        Directory parent = (Directory) result[0];
        String name = (String) result[1];
        parent.addChild(new File(name, parent));
    }
}
