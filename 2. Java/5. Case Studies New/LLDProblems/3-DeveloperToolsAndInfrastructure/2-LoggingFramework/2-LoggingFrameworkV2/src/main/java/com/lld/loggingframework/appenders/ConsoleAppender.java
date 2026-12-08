package com.lld.loggingframework.appenders;

import com.lld.loggingframework.core.LogMessage;
import com.lld.loggingframework.formatters.Formatter;

public class ConsoleAppender extends AppenderBase {
    public ConsoleAppender(Formatter formatter) { super(formatter); }
    public ConsoleAppender() { super(); }

    @Override
    public void append(LogMessage message) {
        System.out.println(formatMessage(message));
    }
}
