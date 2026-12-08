package com.lld.socialnetwork.feed;

import com.lld.socialnetwork.entities.Post;

import java.util.ArrayList;
import java.util.List;

public class ChronologicalFeed implements FeedStrategy {
    @Override
    public List<Post> generate(List<Post> candidates, int count) {
        List<Post> sorted = new ArrayList<>(candidates);
        sorted.sort((a, b) -> b.getTimestamp().compareTo(a.getTimestamp()));
        return sorted.subList(0, Math.min(count, sorted.size()));
    }
}
