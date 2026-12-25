package com.johnymuffin.fundamentals.web;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PagingTest {

    @Test
    void defaultsToTheFirstTen() {
        assertEquals(new Paging(1, 10, 0, 10, 35), Paging.of(null, null, 35));
    }

    @Test
    void laterPagesAndTheShortLastPage() {
        assertEquals(new Paging(2, 10, 10, 20, 35), Paging.of("2", "10", 35));
        assertEquals(new Paging(4, 10, 30, 35, 35), Paging.of("4", "10", 35));
        assertEquals(new Paging(2, 25, 25, 35, 35), Paging.of(" 2 ", "25", 35));
    }

    @Test
    void aPagePastTheEndIsEmpty() {
        assertEquals(new Paging(5, 10, 35, 35, 35), Paging.of("5", "10", 35));
        assertEquals(new Paging(1, 10, 0, 0, 0), Paging.of("1", "10", 0));
        // Would overflow an int if multiplied carelessly
        assertEquals(new Paging(Integer.MAX_VALUE, 100, 35, 35, 35), Paging.of("2147483647", "100", 35));
    }

    @Test
    void badInputFallsBackToTheDefaults() {
        assertEquals(new Paging(1, 10, 0, 10, 35), Paging.of("abc", "xyz", 35));
        assertEquals(new Paging(1, 10, 0, 10, 35), Paging.of("0", "0", 35));
        assertEquals(new Paging(1, 10, 0, 10, 35), Paging.of("-3", "-5", 35));
        assertEquals(new Paging(1, 10, 0, 10, 35), Paging.of("99999999999", "", 35));
    }

    @Test
    void theLimitIsCapped() {
        assertEquals(new Paging(1, 100, 0, 100, 500), Paging.of("1", "5000", 500));
    }
}
