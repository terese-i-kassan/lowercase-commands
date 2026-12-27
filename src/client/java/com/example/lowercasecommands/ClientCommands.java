package com.example.lowercasecommands;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.function.Predicate;

import com.mojang.brigadier.CommandDispatcher;

/**
 * Finds the client's copy of the server's command tree without relying on method names,
 * which have changed between Minecraft versions (getCommands() is gone in 26.4).
 */
final class ClientCommands {
    private ClientCommands() {}

    /** The CommandDispatcher held by the connection, or null. */
    static Object findDispatcher(Object connection) {
        return find(connection, type -> CommandDispatcher.class.isAssignableFrom(type), 2);
    }

    /** The command source used for suggestions (a "...SuggestionProvider"), or null. */
    static Object findSource(Object connection) {
        return find(connection, type -> type.getSimpleName().endsWith("SuggestionProvider"), 2);
    }

    private static Object find(Object target, Predicate<Class<?>> test, int depth) {
        if (target == null) {
            return null;
        }

        for (Class<?> c = target.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            for (Method method : c.getDeclaredMethods()) {
                if (method.getParameterCount() == 0
                        && !Modifier.isStatic(method.getModifiers())
                        && test.test(method.getReturnType())) {
                    try {
                        method.setAccessible(true);
                        Object value = method.invoke(target);
                        if (value != null) {
                            return value;
                        }
                    } catch (Exception ignored) {
                        // try the next candidate
                    }
                }
            }
            for (Field field : c.getDeclaredFields()) {
                if (!Modifier.isStatic(field.getModifiers()) && test.test(field.getType())) {
                    try {
                        field.setAccessible(true);
                        Object value = field.get(target);
                        if (value != null) {
                            return value;
                        }
                    } catch (Exception ignored) {
                        // try the next candidate
                    }
                }
            }
        }

        // Not directly on the object: look inside command-related fields (e.g. a holder object).
        if (depth > 0) {
            for (Class<?> c = target.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
                for (Field field : c.getDeclaredFields()) {
                    String name = field.getType().getSimpleName();
                    if (!Modifier.isStatic(field.getModifiers())
                            && (name.contains("Command") || name.contains("Suggestion"))) {
                        try {
                            field.setAccessible(true);
                            Object found = find(field.get(target), test, depth - 1);
                            if (found != null) {
                                return found;
                            }
                        } catch (Exception ignored) {
                            // try the next candidate
                        }
                    }
                }
            }
        }
        return null;
    }
}
