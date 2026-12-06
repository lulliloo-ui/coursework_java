package org.example;

import org.example.app.AppFactory;
import org.example.cli.Command;
import org.example.cli.CommandLineApp;
import org.example.cli.CommandParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Main {
    private static final Logger log = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) {
        try {
            Command command = new CommandParser().parse(args);
            CommandLineApp app = new AppFactory().createApp();
            app.execute(command);
        } catch (IllegalArgumentException e) {
            log.warn("Ошибка ввода аргументов: {}", e.getMessage());        }
    }
}
