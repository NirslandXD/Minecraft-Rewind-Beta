package io.github.nirslandxd.rewind.modes;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class CommandTree {
    public interface Source {
        int permissionLevel();
        List<String> candidates(String argument);
        String run(String command, List<String> args);
    }

    private static final class Command {
        final int permission;
        final int required;
        final List<String> arguments;

        Command(int permission, int required, String... arguments) {
            this.permission = permission;
            this.required = required;
            this.arguments = Arrays.asList(arguments);
        }
    }

    private final Map<String, Command> commands = new LinkedHashMap<>();

    public CommandTree() {
        commands.put("gamemode", new Command(2, 1, "mode", "player"));
        commands.put("give", new Command(2, 2, "player", "item", "count"));
        commands.put("tp", new Command(2, 1, "destination", "y", "z"));
        commands.put("time", new Command(2, 2, "time operation", "time"));
        commands.put("weather", new Command(2, 1, "weather", "seconds"));
        commands.put("kill", new Command(2, 0, "player"));
        commands.put("summon", new Command(2, 1, "entity", "x", "y", "z"));
        commands.put("setblock", new Command(2, 4, "x", "y", "z", "block"));
        commands.put("fill", new Command(2, 7, "x", "y", "z", "x", "y", "z", "block"));
        commands.put("help", new Command(0, 0, "command"));
    }

    public String execute(String input, Source source) {
        String content = withoutSlash(input).trim();
        if (content.isEmpty()) return "Enter a command or use /help.";
        List<String> tokens = Arrays.asList(content.split("\\s+"));
        String name = tokens.get(0).toLowerCase(Locale.ROOT);
        Command command = commands.get(name);
        if (command == null) return "Unknown command. Use /help.";
        if (source.permissionLevel() < command.permission) return "You lack permission for /" + name + ".";
        List<String> arguments = tokens.subList(1, tokens.size());
        if (arguments.size() < command.required || arguments.size() > command.arguments.size()
            || (name.equals("tp") && arguments.size() == 2)
            || (name.equals("summon") && arguments.size() != 1 && arguments.size() != 4)) {
            return "Usage " + usage(name);
        }
        if (name.equals("help")) {
            if (arguments.isEmpty()) return "Commands " + String.join(", ", available(source));
            String target = withoutSlash(arguments.get(0)).toLowerCase(Locale.ROOT);
            if (!available(source).contains(target)) return "Unknown command. Use /help.";
            return usage(target);
        }
        try {
            return source.run(name, arguments);
        } catch (IllegalArgumentException error) {
            return error.getMessage();
        }
    }

    public String preview(String input, Source source) {
        String name = withoutSlash(input).trim().split("\\s+", 2)[0].toLowerCase(Locale.ROOT);
        return available(source).contains(name) ? usage(name) : "";
    }

    public List<String> suggest(String input, int cursor, Source source) {
        if (!input.startsWith("/") || cursor == 0) return Collections.emptyList();
        String prefix = input.substring(1, cursor);
        int start = prefix.length();
        while (start > 0 && !Character.isWhitespace(prefix.charAt(start - 1))) start--;
        String previous = prefix.substring(0, start).trim();
        String fragment = prefix.substring(start).toLowerCase(Locale.ROOT);
        List<String> options;
        if (previous.isEmpty()) {
            options = available(source);
        } else {
            String[] tokens = previous.split("\\s+");
            String name = tokens[0].toLowerCase(Locale.ROOT);
            Command command = commands.get(name);
            if (command == null || source.permissionLevel() < command.permission
                || tokens.length > command.arguments.size()) return Collections.emptyList();
            String argument = command.arguments.get(tokens.length - 1);
            switch (argument) {
                case "command": options = available(source); break;
                case "mode": options = Arrays.asList("survival", "creative", "spectator"); break;
                case "weather": options = Arrays.asList("clear", "rain", "thunder"); break;
                case "time operation": options = Arrays.asList("set", "add", "query"); break;
                case "time":
                    if (tokens[1].equals("set")) options = Arrays.asList("day", "noon", "night", "midnight");
                    else if (tokens[1].equals("query")) options = Arrays.asList("daytime", "gametime", "day");
                    else options = Collections.emptyList();
                    break;
                default: options = source.candidates(argument);
            }
        }
        List<String> matches = new ArrayList<>();
        for (String option : options) {
            if (option.toLowerCase(Locale.ROOT).startsWith(fragment)) matches.add(option);
        }
        return matches;
    }

    private List<String> available(Source source) {
        List<String> names = new ArrayList<>();
        for (Map.Entry<String, Command> entry : commands.entrySet()) {
            if (source.permissionLevel() >= entry.getValue().permission) names.add(entry.getKey());
        }
        return names;
    }

    private String usage(String name) {
        Command command = commands.get(name);
        if (name.equals("tp")) return "/tp <player> | <x> <y> <z>";
        if (name.equals("summon")) return "/summon <entity> [<x> <y> <z>]";
        StringBuilder result = new StringBuilder("/").append(name);
        for (int index = 0; index < command.arguments.size(); index++) {
            boolean required = index < command.required;
            result.append(required ? " <" : " [").append(command.arguments.get(index))
                .append(required ? '>' : ']');
        }
        return result.toString();
    }

    private static String withoutSlash(String text) {
        return text.startsWith("/") ? text.substring(1) : text;
    }
}
