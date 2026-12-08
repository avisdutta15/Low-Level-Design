package com.lld.socialnetwork.feed;

import com.lld.socialnetwork.entities.Post;

import java.util.ArrayList;
import java.util.List;

// Score = likes×2 + comments×3
public class RankedFeed implements FeedStrategy {
    @Override
    public List<Post> generate(List<Post> candidates, int count) {
        List<Post> sorted = new ArrayList<>(candidates);
        sorted.sort((a, b) -> {
            int scoreA = a.getLikeCount() * 2 + a.getComments().size() * 3;
            int scoreB = b.getLikeCount() * 2 + b.getComments().size() * 3;
            return Integer.compare(scoreB, scoreA);
        });
        return sorted.subList(0, Math.min(count, sorted.size()));
    }
}
