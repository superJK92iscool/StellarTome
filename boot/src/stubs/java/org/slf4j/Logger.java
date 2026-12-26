package org.slf4j;

public interface Logger {
    void info(String format, Object arg);

    void warn(String message, Throwable error);
}
