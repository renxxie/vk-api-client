package com.example.vkapi.config;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.logging.ConsoleHandler;
import java.util.logging.FileHandler;
import java.util.logging.Formatter;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

public final class LoggingConfig {

  private static final DateTimeFormatter TIME_FORMAT =
      DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
  private static final String LOGGER_NAME = "com.example.vkapi";

  private LoggingConfig() {}

  public static void setup(String logFile) {
    try {
      Path logPath = Path.of(logFile);
      if (logPath.getParent() != null) {
        Files.createDirectories(logPath.getParent());
      }

      Formatter formatter = new LogFormatter();

      FileHandler fileHandler = new FileHandler(logFile, true);
      fileHandler.setFormatter(formatter);
      fileHandler.setEncoding("UTF-8");
      fileHandler.setLevel(Level.INFO);

      ConsoleHandler consoleHandler = new ConsoleHandler();
      consoleHandler.setFormatter(formatter);
      consoleHandler.setEncoding("UTF-8");
      consoleHandler.setLevel(Level.INFO);

      Logger logger = Logger.getLogger(LOGGER_NAME);
      logger.setUseParentHandlers(false);
      logger.setLevel(Level.INFO);
      logger.addHandler(fileHandler);
      logger.addHandler(consoleHandler);
    } catch (IOException e) {
      throw new RuntimeException("Failed to setup logging to " + logFile, e);
    }
  }

  private static String levelName(Level level) {
    if (level.intValue() >= Level.SEVERE.intValue()) {
      return "ERROR";
    }
    if (level.intValue() >= Level.WARNING.intValue()) {
      return "WARN";
    }
    if (level.intValue() >= Level.INFO.intValue()) {
      return "INFO";
    }
    return "DEBUG";
  }

  private static String simpleClassName(LogRecord record) {
    String className = record.getSourceClassName();
    if (className == null || className.isBlank()) {
      className = record.getLoggerName();
    }
    if (className == null) {
      return "Unknown";
    }
    int lastDot = className.lastIndexOf('.');
    return lastDot >= 0 ? className.substring(lastDot + 1) : className;
  }

  private static final class LogFormatter extends Formatter {

    @Override
    public String format(LogRecord record) {
      LocalDateTime time =
          LocalDateTime.ofInstant(Instant.ofEpochMilli(record.getMillis()), ZoneId.systemDefault());
      StringBuilder line = new StringBuilder();
      line.append('[')
          .append(time.format(TIME_FORMAT))
          .append("] ")
          .append('[')
          .append(levelName(record.getLevel()))
          .append("] ")
          .append('[')
          .append(simpleClassName(record))
          .append("] - ")
          .append(formatMessage(record))
          .append(System.lineSeparator());

      Throwable thrown = record.getThrown();
      if (thrown != null) {
        StringWriter stringWriter = new StringWriter();
        thrown.printStackTrace(new PrintWriter(stringWriter));
        line.append(stringWriter);
      }
      return line.toString();
    }
  }
}
