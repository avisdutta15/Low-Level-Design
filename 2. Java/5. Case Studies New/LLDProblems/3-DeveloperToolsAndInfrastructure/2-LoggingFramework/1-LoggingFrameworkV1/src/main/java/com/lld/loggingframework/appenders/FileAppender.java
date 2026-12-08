package com.lld.loggingframework.appenders;

import com.lld.loggingframework.core.LogMessage;
import com.lld.loggingframework.formatters.Formatter;

import java.io.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class FileAppender extends AppenderBase implements AutoCloseable {
    private final PrintWriter writer;

    public FileAppender(String logDirectory, Formatter formatter) throws IOException {
        super(formatter);
        File dir = new File(logDirectory);
        dir.mkdirs();
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        File logFile = new File(dir, "app_" + timestamp + ".log");
        writer = new PrintWriter(new BufferedWriter(new FileWriter(logFile, true)));
    }

    public FileAppender(String logDirectory) throws IOException {
        this(logDirectory, null);
    }

    @Override
    public void append(LogMessage message) {
        writer.println(formatMessage(message));
        writer.flush();
    }

    @Override
    public void close() {
        writer.close();
    }
}
