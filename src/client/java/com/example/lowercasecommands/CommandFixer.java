package com.example.lowercasecommands;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.context.CommandContextBuilder;
import com.mojang.brigadier.context.ParsedCommandNode;
import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;

/**
 * Fixes the capitalization of a command before it is sent:
 *  - the command name is always lowercased
 *  - any later word that matches a valid keyword or value at that position, ignoring case,
 *    is replaced with the real one (e.g. CREATIVE -> creative)
 * Everything else (player names, messages, numbers, selectors) is left untouched.
 */
public final class CommandFixer {
    private static final Logger LOGGER = LoggerFactory.getLogger("lowercasecommands");

    private CommandFixer() {}

    /** The command arrives without the leading "/". */
    public static String fix(String command) {
        if (!LowercaseConfig.get().enabled) {
            return command;
        }

        int space = command.indexOf(' ');
        String root = space == -1 ? command : command.substring(0, space);
        String rest = space == -1 ? "" : command.substring(space);
        String result = root.toLowerCase(Locale.ROOT) + rest;

        if (space != -1) {
            try {
                ClientPacketListener connection = Minecraft.getInstance().getConnection();
                if (connection == null) {
                    LOGGER.warn("No connection, only lowercased the command name");
                } else {
                    Object dispatcher = ClientCommands.findDispatcher(connection);
                    if (dispatcher == null) {
                        LOGGER.warn("Could not find the client command tree, only lowercased the command name");
                    } else {
                        @SuppressWarnings("unchecked")
                        CommandDispatcher<Object> typed = (CommandDispatcher<Object>) dispatcher;
                        result = fixKeywords(typed, ClientCommands.findSource(connection), result);
                    }
                }
            } catch (Throwable t) {
                // Never block a command because of this mod.
                LOGGER.error("Could not fix keywords, only lowercased the command name", t);
            }
        }

        if (!result.equals(command)) {
            LOGGER.info("Rewrote command '{}' -> '{}'", command, result);
        }
        return result;
    }

    private static <S> String fixKeywords(CommandDispatcher<S> dispatcher, S source, String command) {
        StringBuilder out = new StringBuilder();
        StringReader reader = new StringReader(command);
        CommandNode<S> node = dispatcher.getRoot();

        while (reader.canRead()) {
            int start = reader.getCursor();
            int end = command.indexOf(' ', start);
            if (end == -1) {
                end = command.length();
            }
            String word = command.substring(start, end);
            if (word.isEmpty()) {
                break;
            }

            CommandNode<S> target = followRedirect(node);
            CommandNode<S> next = null;

            // 1) A keyword that matches ignoring case.
            for (CommandNode<S> child : target.getChildren()) {
                if (child instanceof LiteralCommandNode<S> literal
                        && literal.getLiteral().equalsIgnoreCase(word)) {
                    next = child;
                    out.append(literal.getLiteral());
                    reader.setCursor(end);
                    break;
                }
            }

            // 2) An argument that accepts the text as typed: keep the text untouched.
            if (next == null) {
                for (CommandNode<S> child : target.getChildren()) {
                    if (child instanceof ArgumentCommandNode<S, ?> argument) {
                        StringReader copy = new StringReader(command);
                        copy.setCursor(start);
                        try {
                            argument.getType().parse(copy);
                        } catch (Exception e) {
                            continue;
                        }
                        if (copy.getCursor() > start) {
                            next = child;
                            out.append(command, start, copy.getCursor());
                            reader.setCursor(copy.getCursor());
                            break;
                        }
                    }
                }
            }

            // 3) Nothing accepted it: ask for tab-completion suggestions (these ignore case)
            //    and use the suggestion that equals the word, e.g. gamemode "CREATIVE".
            if (next == null) {
                String suggested = matchSuggestion(dispatcher, source, out + word, word);
                if (suggested != null) {
                    out.append(suggested);
                    reader.setCursor(end);
                    next = lastParsedNode(dispatcher, source, out.toString());
                } else if (!word.equals(word.toLowerCase(Locale.ROOT))) {
                    LOGGER.info("No keyword found for '{}' after '{}'. Options here: {}",
                            word, out.toString().trim(), describe(target));
                }
            }

            if (next == null) {
                break;
            }
            node = next;

            if (reader.canRead() && reader.peek() == ' ') {
                out.append(' ');
                reader.skip();
            } else {
                break;
            }
        }

        out.append(command, reader.getCursor(), command.length());
        return out.toString();
    }

    /** Returns the tab-completion suggestion that equals the word ignoring case, or null. */
    private static <S> String matchSuggestion(CommandDispatcher<S> dispatcher, S source, String text, String word) {
        try {
            ParseResults<S> parse = dispatcher.parse(text, source);
            Suggestions suggestions = dispatcher.getCompletionSuggestions(parse, text.length())
                    .get(300, TimeUnit.MILLISECONDS);
            for (Suggestion suggestion : suggestions.getList()) {
                if (suggestion.getText().equalsIgnoreCase(word)) {
                    return suggestion.getText();
                }
            }
        } catch (Exception e) {
            LOGGER.info("Suggestion lookup failed for '{}': {}", text, e.toString());
        }
        return null;
    }

    /** The node the parser ended on for the given text, or null if it could not parse all of it. */
    private static <S> CommandNode<S> lastParsedNode(CommandDispatcher<S> dispatcher, S source, String text) {
        ParseResults<S> parse = dispatcher.parse(text, source);
        if (parse.getReader().canRead()) {
            return null;
        }
        CommandContextBuilder<S> context = parse.getContext().getLastChild();
        List<ParsedCommandNode<S>> nodes = context.getNodes();
        if (nodes.isEmpty()) {
            return context.getRootNode();
        }
        return nodes.get(nodes.size() - 1).getNode();
    }

    /** For the log: the children of a node and whether each is a keyword or an argument. */
    private static <S> String describe(CommandNode<S> target) {
        List<String> parts = new ArrayList<>();
        for (CommandNode<S> child : target.getChildren()) {
            parts.add(child.getName() + (child instanceof LiteralCommandNode ? " [keyword]" : " [argument]"));
            if (parts.size() >= 12) {
                parts.add("...");
                break;
            }
        }
        return parts.toString();
    }

    private static <S> CommandNode<S> followRedirect(CommandNode<S> node) {
        CommandNode<S> current = node;
        for (int i = 0; i < 16 && current.getRedirect() != null; i++) {
            current = current.getRedirect();
        }
        return current;
    }
}
