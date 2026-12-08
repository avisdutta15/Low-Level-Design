package com.lld.inmemoryfilesystemv2.command;

import com.lld.inmemoryfilesystemv2.FileSystem;

public interface Command {
    void execute(FileSystem fs, String[] args);
}
