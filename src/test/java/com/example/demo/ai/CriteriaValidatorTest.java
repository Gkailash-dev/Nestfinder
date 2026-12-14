package com.example.demo.ai;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CriteriaValidatorTest {
    private final CriteriaValidator v = new CriteriaValidator();

    private PropertySearchCriteria c() { return new PropertySearchCriteria(); }

    @Test void normalizesValidCriteria() {
        var in = c();
        in.setPropertyType(" Shop ");
        in.setLocation("  Tambaram  ");
        in.setMaxRent(15000d);
        in.setKeywords(List.of("Parking", "parking"));
        var out = v.validate(in);
        assertEquals("shop", out.getPropertyType());
        assertEquals("Tambaram", out.getLocation());
        assertEquals(List.of("parking"), out.getKeywords());
    }

    @Test void rejectsUnknownType() {
        var in = c(); in.setPropertyType("castle");
        assertEquals(400, assertThrows(AiException.class, () -> v.validate(in)).getStatus().value());
    }

    @Test void rejectsBadRents() {
        var neg = c(); neg.setMaxRent(-1d);
        var huge = c(); huge.setMaxRent(1e12);
        var nan = c(); nan.setMinRent(Double.NaN);
        var inv = c(); inv.setMinRent(5000d); inv.setMaxRent(1000d);
        for (var x : List.of(neg, huge, nan, inv)) assertThrows(AiException.class, () -> v.validate(x));
    }

    @Test void rejectsOverlongAndTooManyKeywords() {
        var longLoc = c(); longLoc.setLocation("a".repeat(200));
        assertThrows(AiException.class, () -> v.validate(longLoc));
        var many = c(); many.setKeywords(List.of("a", "b", "c", "d", "e", "f"));
        assertThrows(AiException.class, () -> v.validate(many));
    }
}
