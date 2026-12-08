package com.lld.inmemoryfilesystemv2.command;

import com.lld.inmemoryfilesystemv2.FileSystem;
import com.lld.inmemoryfilesystemv2.model.Directory;
import com.lld.inmemoryfilesystemv2.model.File;
import com.lld.inmemoryfilesystemv2.model.FileSystemNode;
import com.lld.inmemoryfilesystemv2.strategy.DetailedListing;
import com.lld.inmemoryfilesystemv2.strategy.ListingStrategy;
import com.lld.inmemoryfilesystemv2.strategy.SimpleListing;

import java.util.Map;

public class LsCommand implements Command {
    @Override
    public void execute(FileSystem fs, String[] args) {
        boolean detailed = args.length > 0 && args[0].equals("-l");
        ListingStrategy strategy = detailed ? new DetailedListing() : new SimpleListing();

        Directory dir = fs.getCurrentDirectory();
        System.out.println(strategy.format(dir.getChildren()));
    }
}
