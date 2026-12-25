package com.johnymuffin.fundamentals.web;

/**
 * Which slice of a list a request asked for, from its page and limit query parameters.
 *
 * @param page  The page, starting at 1.
 * @param limit Entries per page.
 * @param from  Index of the first entry on the page (inclusive). Equal to {@code to} when the page is past the end.
 * @param to    Index after the last entry on the page.
 * @param total Entries in the whole list.
 */
public record Paging(int page, int limit, int from, int to, int total) {
    public static final int DEFAULT_LIMIT = 10;
    public static final int MAX_LIMIT = 100;

    /**
     * Missing, non-numeric or out-of-range parameters fall back to page 1 and the default limit; a limit above the
     * maximum is lowered to it.
     */
    public static Paging of(String pageParameter, String limitParameter, int total) {
        int page = Math.max(1, parse(pageParameter, 1));
        int limit = parse(limitParameter, DEFAULT_LIMIT);
        if (limit < 1) {
            limit = DEFAULT_LIMIT;
        }
        limit = Math.min(limit, MAX_LIMIT);

        long start = ((long) page - 1L) * limit;
        int from = (int) Math.min(start, total);
        int to = (int) Math.min(start + limit, total);
        return new Paging(page, limit, from, to, total);
    }

    private static int parse(String value, int fallback) {
        if (value == null) {
            return fallback;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }
}
