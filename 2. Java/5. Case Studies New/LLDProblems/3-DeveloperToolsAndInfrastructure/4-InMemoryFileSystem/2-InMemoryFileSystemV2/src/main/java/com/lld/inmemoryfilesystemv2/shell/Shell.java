package com.lld.inmemoryfilesystemv2.shell;

import com.lld.inmemoryfilesystemv2.FileSystem;
import com.lld.inmemoryfilesystemv2.command.*;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

public class Shell {
    private final FileSystem fileSystem;
    private final Map<String, Command> commands = new HashMap<>();

    public Shell(FileSystem fileSystem) {
        this.fileSystem = fileSystem;
        commands.put("mkdir", new MkdirCommand());
        commands.put("touch", new TouchCommand());
        commands.put("cd", new CdCommand());
        commands.put("pwd", new PwdCommand());
        commands.put("ls", new LsCommand());
        commands.put("cat", new CatCommand());
        commands.put("echo", new EchoCommand());
    }

    public void execute(String input) {
        //1. Segregate the Command and the arguments
        String[] parts = parseInput(input);
        if (parts.length == 0) return;

        String commandName = parts[0];
        String[] args = new String[parts.length - 1];
        for (int i = 1; i < parts.length; i++) {
            args[i - 1] = parts[i];
        }

        //2. Validate the Command
        Command command = commands.get(commandName);
        if (command == null) {
            System.out.println("Unknown command: " + commandName);
            return;
        }

        //3. Execute the Command
        try {
            command.execute(fileSystem, args);
        } catch (RuntimeException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    /**
     * Simple parser: splits by space, handles quoted strings for echo.
     * echo "hello world" > readme.txt > ["echo", "hello world", "readme.txt"]
     */
    private String[] parseInput(String input) {
        input = input.trim();
        if (input.isEmpty()) return new String[0];

        // Handle echo with quotes: echo "content" > file
        if (input.startsWith("echo ") && input.contains("\"")) {
            int firstQuote = input.indexOf('"');
            int lastQuote = input.indexOf('"', firstQuote + 1);
            if (lastQuote > firstQuote) {
                String content = input.substring(firstQuote + 1, lastQuote);
                String rest = input.substring(lastQuote + 1).trim();
                // Remove the ">" if present
                if (rest.startsWith(">")) rest = rest.substring(1).trim();
                return new String[]{"echo", content, rest};
            }
        }

        return input.split(" ");
    }
}
