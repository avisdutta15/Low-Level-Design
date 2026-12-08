package com.lld.inmemoryfilesystemv2.strategy;

import com.lld.inmemoryfilesystemv2.model.FileSystemNode;

import java.util.Map;

public class SimpleListing implements ListingStrategy {
    @Override
    public String format(Map<String, FileSystemNode> children) {
        return String.join("  ", children.keySet());
    }
}
