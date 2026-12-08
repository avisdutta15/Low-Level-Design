package com.lld.inmemoryfilesystemv2.command;

import com.lld.inmemoryfilesystemv2.FileSystem;

public class PwdCommand implements Command {
    @Override
    public void execute(FileSystem fs, String[] args) {
        System.out.println(fs.getCurrentPath());
    }
}
