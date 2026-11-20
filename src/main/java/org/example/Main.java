package org.example;

import org.example.app.AppFactory;
import org.example.cli.Command;
import org.example.cli.CommandLineApp;
import org.example.cli.CommandParser;

public class Main {
    public static void main(String[] args) {
        try {
            Command command = new CommandParser().parse(args);
            CommandLineApp app = new AppFactory().createApp();
            app.execute(command);
        } catch (IllegalArgumentException e) {
            System.err.println("Ошибка: " + e.getMessage());
        }
    }
}
