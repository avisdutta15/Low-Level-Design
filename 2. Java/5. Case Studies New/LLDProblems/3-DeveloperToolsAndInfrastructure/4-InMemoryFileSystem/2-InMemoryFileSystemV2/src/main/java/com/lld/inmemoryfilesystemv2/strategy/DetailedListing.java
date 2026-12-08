package com.lld.inmemoryfilesystemv2.strategy;

import com.lld.inmemoryfilesystemv2.model.File;
import com.lld.inmemoryfilesystemv2.model.FileSystemNode;

import java.util.Map;

public class DetailedListing implements ListingStrategy {
    @Override
    public String format(Map<String, FileSystemNode> children) {
        StringBuilder sb = new StringBuilder();
        for (FileSystemNode node : children.values()) {
            String type = node.isDirectory() ? "DIR " : "FILE";
            String size = node.isDirectory() ? "-" : ((File) node).getSize() + "B";
            sb.append(String.format("%-4s  %-6s  %s  %s%n",
                    type, size, node.getCreatedAt().toLocalDate(), node.getName()));
        }
        return sb.toString().trim();
    }
}
