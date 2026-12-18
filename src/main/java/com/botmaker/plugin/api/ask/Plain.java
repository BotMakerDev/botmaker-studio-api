// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.ask;

import java.util.Locale;
import java.util.Optional;

/**
 * The types a line of text answers (text, whole numbers, numbers, yes or no), spelled and read as Java literals here,
 * with the JDK alone: a console, a phone or a tool answers them without the host's grammar.
 */
final class Plain {
    private Plain() {}

    /** Whether {@code type} (a binary class name) is one a line of text answers. */
    static boolean is(String type) {
        return switch (type) {
            case "java.lang.String", "int", "java.lang.Integer", "long", "java.lang.Long", "double", "java.lang.Double",
                 "boolean", "java.lang.Boolean" -> true;
            default -> false;
        };
    }

    /** {@code text} as the Java literal of {@code type}; empty when it does not read as one, or is blank. */
    static Optional<String> literal(String type, String text) {
        String line = text.strip();
        if (line.isEmpty()) return Optional.empty();
        try {
            return switch (type) {
                case "java.lang.String" -> Optional.of(quoted(line));
                case "int", "java.lang.Integer" -> Optional.of(String.valueOf(Integer.parseInt(line)));
                case "long", "java.lang.Long" -> Optional.of(String.valueOf(Long.parseLong(line)));
                case "double", "java.lang.Double" -> {
                    double value = Double.parseDouble(line.replace(',', '.'));
                    yield Double.isFinite(value) ? Optional.of(String.valueOf(value)) : Optional.empty();
                }
                case "boolean", "java.lang.Boolean" -> yesNo(line).map(String::valueOf);
                default -> Optional.empty();
            };
        } catch (NumberFormatException notANumber) {
            return Optional.empty();
        }
    }

    /** The value the Java literal {@code java} of {@code type} writes; empty when it is not one. */
    static Optional<Object> read(String type, String java) {
        String literal = java.strip();
        try {
            return switch (type) {
                case "java.lang.String" -> unquoted(literal).map(s -> s);
                case "int", "java.lang.Integer" -> Optional.of(Integer.parseInt(literal.replace("_", "")));
                case "long", "java.lang.Long" -> Optional.of(Long.parseLong(trimmed(literal, 'l')));
                case "double", "java.lang.Double" -> Optional.of(Double.parseDouble(trimmed(literal, 'd')));
                case "boolean", "java.lang.Boolean" -> switch (literal) {
                    case "true" -> Optional.of(Boolean.TRUE);
                    case "false" -> Optional.of(Boolean.FALSE);
                    default -> Optional.empty();
                };
                default -> Optional.empty();
            };
        } catch (NumberFormatException notANumber) {
            return Optional.empty();
        }
    }

    /** {@code value} of a plain type as its Java literal; empty for any other value. */
    static Optional<String> spelled(Object value) {
        return switch (value) {
            case String text -> Optional.of(quoted(text));
            case Integer whole -> Optional.of(whole.toString());
            case Long whole -> Optional.of(whole.toString());
            case Double number when Double.isFinite(number) -> Optional.of(number.toString());
            case Boolean yes -> Optional.of(yes.toString());
            case null, default -> Optional.empty();
        };
    }

    /** {@code y}, {@code yes}, {@code true} and their no's, ignoring case. */
    static Optional<Boolean> yesNo(String line) {
        return switch (line.toLowerCase(Locale.ROOT)) {
            case "y", "yes", "true" -> Optional.of(Boolean.TRUE);
            case "n", "no", "false" -> Optional.of(Boolean.FALSE);
            default -> Optional.empty();
        };
    }

    private static String trimmed(String literal, char suffix) {
        String digits = literal.replace("_", "");
        return !digits.isEmpty() && Character.toLowerCase(digits.charAt(digits.length() - 1)) == suffix
                ? digits.substring(0, digits.length() - 1) : digits;
    }

    private static String quoted(String text) {
        StringBuilder out = new StringBuilder("\"");
        for (char c : text.toCharArray()) {
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                default -> {
                    if (c < 0x20) out.append(String.format("\\u%04x", (int) c));
                    else out.append(c);
                }
            }
        }
        return out.append('"').toString();
    }

    private static Optional<String> unquoted(String literal) {
        if (literal.length() < 2 || literal.charAt(0) != '"' || literal.charAt(literal.length() - 1) != '"') {
            return Optional.empty();
        }
        StringBuilder out = new StringBuilder();
        for (int i = 1; i < literal.length() - 1; i++) {
            char c = literal.charAt(i);
            if (c != '\\') {
                out.append(c);
                continue;
            }
            if (++i >= literal.length() - 1) return Optional.empty();
            char escaped = literal.charAt(i);
            switch (escaped) {
                case 'n' -> out.append('\n');
                case 'r' -> out.append('\r');
                case 't' -> out.append('\t');
                case 'b' -> out.append('\b');
                case 'f' -> out.append('\f');
                case '0' -> out.append('\0');
                case 's' -> out.append(' ');
                case '"', '\'', '\\' -> out.append(escaped);
                case 'u' -> {
                    if (i + 4 >= literal.length()) return Optional.empty();
                    try {
                        out.append((char) Integer.parseInt(literal.substring(i + 1, i + 5), 16));
                    } catch (NumberFormatException notHex) {
                        return Optional.empty();
                    }
                    i += 4;
                }
                default -> {
                    return Optional.empty();
                }
            }
        }
        return Optional.of(out.toString());
    }
}
