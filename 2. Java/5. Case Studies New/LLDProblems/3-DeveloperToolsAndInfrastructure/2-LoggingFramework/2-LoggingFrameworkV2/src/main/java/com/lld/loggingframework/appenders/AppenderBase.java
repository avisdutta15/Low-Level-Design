package com.lld.loggingframework.appenders;

import com.lld.loggingframework.core.LogMessage;
import com.lld.loggingframework.formatters.Formatter;

// Abstract base for all appenders.
// Holds optional Formatter and provides formatMessage() --
// if no formatter set, falls back to LogMessage.toString().
// Template Method: formatMessage is the shared skeleton, append is the varying step.
public abstract class AppenderBase implements Appender {
    private Formatter formatter;

    protected AppenderBase(Formatter formatter) {
        this.formatter = formatter;
    }

    protected AppenderBase() {
        this(null);
    }

    public void setFormatter(Formatter formatter) {
        this.formatter = formatter;
    }

    protected String formatMessage(LogMessage message) {
        if (formatter != null) return formatter.format(message);
        return message.toString();
    }
}
