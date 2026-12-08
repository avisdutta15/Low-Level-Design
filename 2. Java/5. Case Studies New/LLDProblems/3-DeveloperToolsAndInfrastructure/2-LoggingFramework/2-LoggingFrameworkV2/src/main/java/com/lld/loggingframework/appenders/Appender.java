package com.lld.loggingframework.appenders;

import com.lld.loggingframework.core.LogMessage;

public interface Appender {
    void append(LogMessage message);
}
