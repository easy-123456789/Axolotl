package org.axolotl.helpers;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** A small JSON parser implemented using only the JDK. */
public final class JsonParser {
    private JsonParser() {}

    /** Reads a JSON file from the given directory and returns its root object. */
    public static Map<String, Object> parse(Path directory, String fileName) throws IOException {
        Path file = directory.resolve(fileName);
        Object result = parse(Files.readString(file));
        if (!(result instanceof Map<?, ?>)) {
            throw new IllegalArgumentException("JSON root must be an object: " + file);
        }
        @SuppressWarnings("unchecked")
        Map<String, Object> object = (Map<String, Object>) result;
        return object;
    }

    /** Parses JSON text into maps, lists, strings, booleans, null, and BigDecimal numbers. */
    public static Object parse(String json) {
        Parser parser = new Parser(json);
        Object value = parser.readValue();
        parser.skipWhitespace();
        if (!parser.atEnd()) {
            throw parser.error("Unexpected content after JSON value");
        }
        return value;
    }

    private static final class Parser {
        private final String text;
        private int index;

        private Parser(String text) {
            this.text = text;
        }

        private Object readValue() {
            skipWhitespace();
            if (atEnd()) throw error("Expected a JSON value");

            return switch (text.charAt(index)) {
                case '{' -> readObject();
                case '[' -> readArray();
                case '"' -> readString();
                case 't' -> { readLiteral("true"); yield true; }
                case 'f' -> { readLiteral("false"); yield false; }
                case 'n' -> { readLiteral("null"); yield null; }
                default -> readNumber();
            };
        }

        private Map<String, Object> readObject() {
            expect('{');
            skipWhitespace();
            Map<String, Object> result = new LinkedHashMap<>();
            if (take('}')) return result;

            while (true) {
                skipWhitespace();
                if (atEnd() || text.charAt(index) != '"') {
                    throw error("Expected a quoted object key");
                }
                String key = readString();
                skipWhitespace();
                expect(':');
                Object value = readValue();
                if (result.containsKey(key)) throw error("Duplicate object key: " + key);
                result.put(key, value);
                skipWhitespace();
                if (take('}')) return result;
                expect(',');
            }
        }

        private List<Object> readArray() {
            expect('[');
            skipWhitespace();
            List<Object> result = new ArrayList<>();
            if (take(']')) return result;

            while (true) {
                result.add(readValue());
                skipWhitespace();
                if (take(']')) return result;
                expect(',');
            }
        }

        private String readString() {
            expect('"');
            StringBuilder result = new StringBuilder();
            while (!atEnd()) {
                char c = text.charAt(index++);
                if (c == '"') return result.toString();
                if (c < 0x20) throw error("Unescaped control character in string");
                if (c != '\\') {
                    result.append(c);
                    continue;
                }
                if (atEnd()) throw error("Incomplete string escape");
                char escaped = text.charAt(index++);
                switch (escaped) {
                    case '"', '\\', '/' -> result.append(escaped);
                    case 'b' -> result.append('\b');
                    case 'f' -> result.append('\f');
                    case 'n' -> result.append('\n');
                    case 'r' -> result.append('\r');
                    case 't' -> result.append('\t');
                    case 'u' -> result.append(readUnicodeEscape());
                    default -> throw error("Invalid string escape");
                }
            }
            throw error("Unterminated string");
        }

        private char readUnicodeEscape() {
            if (index + 4 > text.length()) throw error("Incomplete Unicode escape");
            int value = 0;
            for (int i = 0; i < 4; i++) {
                int digit = Character.digit(text.charAt(index++), 16);
                if (digit < 0) throw error("Invalid Unicode escape");
                value = value * 16 + digit;
            }
            return (char) value;
        }

        private BigDecimal readNumber() {
            int start = index;
            take('-');
            if (take('0')) {
                if (!atEnd() && isDigit(text.charAt(index))) {
                    throw error("Leading zero in number");
                }
            } else {
                readDigits();
            }
            if (take('.')) readDigits();
            if (take('e') || take('E')) {
                if (!take('+')) take('-');
                readDigits();
            }
            try {
                return new BigDecimal(text.substring(start, index));
            } catch (NumberFormatException exception) {
                throw error("Invalid number");
            }
        }

        private void readDigits() {
            int start = index;
            while (!atEnd() && isDigit(text.charAt(index))) index++;
            if (start == index) throw error("Expected a digit");
        }

        private void readLiteral(String literal) {
            if (!text.startsWith(literal, index)) throw error("Expected " + literal);
            index += literal.length();
        }

        private void skipWhitespace() {
            while (!atEnd()) {
                char c = text.charAt(index);
                if (c == ' ' || c == '\t' || c == '\n' || c == '\r') index++;
                else return;
            }
        }

        private void expect(char expected) {
            if (!take(expected)) throw error("Expected '" + expected + "'");
        }

        private boolean take(char expected) {
            if (!atEnd() && text.charAt(index) == expected) {
                index++;
                return true;
            }
            return false;
        }

        private boolean atEnd() {
            return index >= text.length();
        }

        private boolean isDigit(char c) {
            return c >= '0' && c <= '9';
        }

        private IllegalArgumentException error(String message) {
            return new IllegalArgumentException(message + " at character " + index);
        }
    }
}
