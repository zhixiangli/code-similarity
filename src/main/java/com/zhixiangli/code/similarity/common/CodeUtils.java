/**
 *
 */
package com.zhixiangli.code.similarity.common;

import java.util.stream.Collectors;

/**
 * utils to process source code
 *
 * @author lizhixiang
 *
 */
public class CodeUtils {

    private enum State {
        NORMAL,
        STRING,
        CHAR,
        LINE_COMMENT,
        BLOCK_COMMENT
    }

    /**
     *
     * remove comments
     *
     * @param before source code before processing
     * @return source code after processing
     */
    public static String removeComments(final String before) {
        return stripComments(before, true, true);
    }

    /**
     * remove non-nested C-style block comments, replacing each with a single space.
     *
     * @param before source code before processing
     * @return source code after processing
     */
    public static String removeBlockComments(final String before) {
        return stripComments(before, false, true);
    }

    /**
     * remove single-line ({@code //}) comments, preserving trailing line breaks.
     *
     * @param before source code before processing
     * @return source code after processing
     */
    public static String removeSingleLineComments(final String before) {
        return stripComments(before, true, false);
    }

    private static String stripComments(final String before, final boolean stripSingleLine, final boolean stripBlock) {
        if (before == null || before.isEmpty()) {
            return before;
        }
        final int size = before.length();
        final StringBuilder after = new StringBuilder(size);
        State state = State.NORMAL;
        for (int i = 0; i < size; ++i) {
            final char c = before.charAt(i);
            switch (state) {
                case NORMAL:
                    if (c == '/' && i + 1 < size && before.charAt(i + 1) == '/') {
                        if (!stripSingleLine) {
                            after.append("//");
                        }
                        ++i;
                        state = State.LINE_COMMENT;
                    } else if (c == '/' && i + 1 < size && before.charAt(i + 1) == '*') {
                        if (stripBlock) {
                            after.append(' ');
                        } else {
                            after.append("/*");
                        }
                        ++i;
                        state = State.BLOCK_COMMENT;
                    } else {
                        after.append(c);
                        if (c == '"') {
                            state = State.STRING;
                        } else if (c == '\'') {
                            state = State.CHAR;
                        }
                    }
                    break;
                case STRING:
                    after.append(c);
                    if (c == '\\' && i + 1 < size) {
                        after.append(before.charAt(++i));
                    } else if (c == '"') {
                        state = State.NORMAL;
                    }
                    break;
                case CHAR:
                    after.append(c);
                    if (c == '\\' && i + 1 < size) {
                        after.append(before.charAt(++i));
                    } else if (c == '\'') {
                        state = State.NORMAL;
                    }
                    break;
                case LINE_COMMENT:
                    if (c == '\n' || c == '\r') {
                        after.append(c);
                        state = State.NORMAL;
                    } else if (!stripSingleLine) {
                        after.append(c);
                    }
                    break;
                case BLOCK_COMMENT:
                    if (c == '*' && i + 1 < size && before.charAt(i + 1) == '/') {
                        if (!stripBlock) {
                            after.append("*/");
                        }
                        ++i;
                        state = State.NORMAL;
                    } else if (!stripBlock) {
                        after.append(c);
                    }
                    break;
                default:
                    throw new IllegalStateException("Unexpected state: " + state);
            }
        }
        return after.toString();
    }

    /**
     *
     * remove blank
     *
     * @param before source code before processing
     * @return source code after processing
     */
    public static String removeBlank(final String before) {
        if (before == null || before.isEmpty()) {
            return before;
        }
        return before.codePoints()
                .filter(x -> !Character.isWhitespace(x))
                .mapToObj(Character::toString)
                .collect(Collectors.joining());
    }
}
