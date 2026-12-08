package com.lld.pubsubsystem.entities;

// Simple keyword-based filter. If keywordFilter is set, the message payload
// must contain the keyword (case-insensitive) to pass through.
public class MessageFilter {

    private final String keywordFilter;

    public MessageFilter(String keywordFilter) {
        this.keywordFilter = keywordFilter;
    }

    public String getKeywordFilter() {
        return keywordFilter;
    }

    public boolean matches(Message message) {
        if (keywordFilter != null
                && !message.getPayload().toLowerCase().contains(keywordFilter.toLowerCase())) {
            return false;
        }
        return true;
    }
}
