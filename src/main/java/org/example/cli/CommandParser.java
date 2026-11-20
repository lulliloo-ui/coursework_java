package org.example.cli;

import org.example.config.AppConfig;
import org.example.model.DataFormat;

import java.util.Arrays;
import java.util.ArrayList;
import java.util.List;

public class CommandParser {

    public Command parse(String[] args) {
        if (args.length == 0) {
            throw new IllegalArgumentException("Укажите команду: poll или print");
        }
        String command = args[0];
        if ("print".equals(command)) {
            return parsePrint(args);
        }
        if ("poll".equals(command)) {
            return parsePoll(args);
        }
        throw new IllegalArgumentException("Неизвестная команда: " + command + ". Доступно: poll, print");
    }

    private Command parsePrint(String[] args) {
        String sourceFilter = null;
        DataFormat format = AppConfig.DEFAULT_FORMAT;

        for (int i = 1; i < args.length; i++) {
            String arg = args[i];
            if (arg.startsWith("--source=")) {
                sourceFilter = arg.substring("--source=".length());
            } else if (arg.startsWith("--format=")) {
                format = parseFormat(arg.substring("--format=".length()));
            } else {
                throw new IllegalArgumentException("Неизвестный параметр: " + arg);
            }
        }

        String filePath = "data." + format.name().toLowerCase();
        return new Command(Command.Mode.PRINT, null, format, false,
                filePath, sourceFilter, AppConfig.DEFAULT_LIMIT);
    }

    private Command parsePoll(String[] args) {
        List<String> sources = new ArrayList<>();
        int limit = AppConfig.DEFAULT_LIMIT;
        DataFormat format = AppConfig.DEFAULT_FORMAT;
        String filePath = AppConfig.DEFAULT_FILE_PATH;
        boolean append = AppConfig.DEFAULT_APPEND;

        for (int i = 1; i < args.length; i++) {
            String arg = args[i];
            if (arg.startsWith("--sources=")) {
                sources = Arrays.asList(arg.substring("--sources=".length()).split(","));
            } else if (arg.startsWith("--format=")) {
                format = parseFormat(arg.substring("--format=".length()));
                filePath = "data." + format.name().toLowerCase();
            } else if (arg.startsWith("--mode=")) {
                String mode = arg.substring("--mode=".length());
                if ("append".equals(mode)) {
                    append = true;
                } else if ("create".equals(mode)) {
                    append = false;
                } else {
                    throw new IllegalArgumentException("Режим должен быть create или append");
                }
            } else if (arg.startsWith("--limit=")) {
                try {
                    limit = Integer.parseInt(arg.substring("--limit=".length()));
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("Лимит должен быть числом");
                }
                if (limit <= 0) {
                    throw new IllegalArgumentException("Лимит должен быть положительным числом");
                }
            } else {
                throw new IllegalArgumentException("Неизвестный параметр: " + arg);
            }
        }

        if (sources.isEmpty()) {
            throw new IllegalArgumentException("Укажите источники: --sources=TVmaze,Deezer");
        }
        return new Command(Command.Mode.POLL, sources, format, append, filePath, null, limit);
    }

    private DataFormat parseFormat(String value) {
        try {
            return DataFormat.valueOf(value.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Формат должен быть json или csv");
        }
    }
}
