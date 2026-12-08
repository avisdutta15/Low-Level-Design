package com.lld.inmemoryfilesystemv2.strategy;

import com.lld.inmemoryfilesystemv2.model.FileSystemNode;

import java.util.Map;

public interface ListingStrategy {
    String format(Map<String, FileSystemNode> children);
}
