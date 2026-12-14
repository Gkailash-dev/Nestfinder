package com.example.demo.ai;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CriteriaParserTest {
    private final CriteriaParser parser = new CriteriaParser();

    @Test void parsesPlainJson() {
        var x = parser.parse("{\"propertyType\":\"house\",\"location\":\"Chennai\",\"maxRent\":12000,\"keywords\":[\"furnished\"]}");
        assertEquals("house", x.criteria.getPropertyType());
        assertEquals("Chennai", x.criteria.getLocation());
        assertEquals(12000d, x.criteria.getMaxRent());
        assertEquals(java.util.List.of("furnished"), x.criteria.getKeywords());
        assertFalse(x.reset);
    }

    @Test void parsesFencedJsonAndStringNumbers() {
        var x = parser.parse("```json\n{\"maxRent\":\"₹12,000\",\"reset\":true,\"clear\":[\"location\"]}\n```");
        assertEquals(12000d, x.criteria.getMaxRent());
        assertTrue(x.reset);
        assertTrue(x.clear.contains("location"));
    }

    @Test void ignoresUnknownKeys() {
        var x = parser.parse("{\"propertyType\":\"shop\",\"$where\":\"sleep(1000)\",\"owner\":\"x\"}");
        assertEquals("shop", x.criteria.getPropertyType());
    }

    @Test void rejectsMalformedOutput() {
        assertEquals(502, assertThrows(AiException.class, () -> parser.parse("Sure! Here are houses")).getStatus().value());
        assertThrows(AiException.class, () -> parser.parse("[1,2]"));
        assertThrows(AiException.class, () -> parser.parse(""));
        assertThrows(AiException.class, () -> parser.parse("{\"maxRent\":\"abc\"}"));
    }
}
