package com.example.demo.ai;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Enforces allowlists and bounds on criteria before they reach the database layer. */
@Component
public class CriteriaValidator {
    public static final Set<String> PROPERTY_TYPES = Set.of("house", "flat", "room", "parking", "shop");
    public static final double MAX_RENT = 10_000_000d;
    static final int MAX_TEXT = 60;
    static final int MAX_KEYWORDS = 5;

    /** Returns a normalized copy; throws AiException(400) on invalid input. */
    public PropertySearchCriteria validate(PropertySearchCriteria in) {
        PropertySearchCriteria c = new PropertySearchCriteria();

        if (in.getPropertyType() != null) {
            String t = in.getPropertyType().trim().toLowerCase(Locale.ROOT);
            if (!PROPERTY_TYPES.contains(t)) {
                throw invalid("Unsupported property type. Supported: house, flat, room, parking, shop.");
            }
            c.setPropertyType(t);
        }
        c.setLocation(clean(in.getLocation(), "location"));

        Double min = in.getMinRent(), max = in.getMaxRent();
        checkRent(min);
        checkRent(max);
        if (min != null && max != null && min > max) throw invalid("Minimum rent cannot exceed maximum rent.");
        c.setMinRent(min);
        c.setMaxRent(max);

        List<String> kws = new ArrayList<>();
        for (String k : in.getKeywords()) {
            String s = clean(k, "keyword");
            if (s != null && !kws.contains(s.toLowerCase(Locale.ROOT))) kws.add(s.toLowerCase(Locale.ROOT));
        }
        if (kws.size() > MAX_KEYWORDS) throw invalid("Too many keywords (max " + MAX_KEYWORDS + ").");
        c.setKeywords(kws);
        return c;
    }

    private static void checkRent(Double r) {
        if (r == null) return;
        if (r.isNaN() || r.isInfinite() || r < 0 || r > MAX_RENT) throw invalid("Rent must be between 0 and " + (long) MAX_RENT + ".");
    }

    private static String clean(String s, String field) {
        if (s == null) return null;
        String t = s.trim().replaceAll("\\s+", " ");
        if (t.isEmpty()) return null;
        if (t.length() > MAX_TEXT) throw invalid("The " + field + " filter is too long.");
        return t;
    }

    private static AiException invalid(String m) { return new AiException(HttpStatus.BAD_REQUEST, m); }
}
