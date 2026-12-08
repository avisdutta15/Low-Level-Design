package com.lld.loggingframework.formatters;

import com.lld.loggingframework.core.LogMessage;

public interface Formatter {
    String format(LogMessage message);
}
