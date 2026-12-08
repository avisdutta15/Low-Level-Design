package com.lld.socialnetwork.feed;

import com.lld.socialnetwork.entities.Post;

import java.util.List;

public interface FeedStrategy {
    List<Post> generate(List<Post> candidates, int count);
}
