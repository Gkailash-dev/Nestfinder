package com.example.demo.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Parses Gemini's JSON output into a delta that is later validated and merged. */
@Component
public class CriteriaParser {
    private static final ObjectMapper MAPPER = new ObjectMapper();

    /** Result of one extraction: fields mentioned in the latest message. */
    public static class Extraction {
        public PropertySearchCriteria criteria = new PropertySearchCriteria();
        public boolean reset;
        public Set<String> clear = Set.of();
    }

    public Extraction parse(String raw) {
        if (raw == null || raw.isBlank()) throw bad("Empty AI output");
        String json = raw.trim();
        if (json.startsWith("```")) {
            json = json.replaceFirst("^```[a-zA-Z]*", "");
            int end = json.lastIndexOf("```");
            if (end >= 0) json = json.substring(0, end);
            json = json.trim();
        }
        JsonNode n;
        try {
            n = MAPPER.readTree(json);
        } catch (Exception e) {
            throw bad("AI output was not valid JSON");
        }
        if (n == null || !n.isObject()) throw bad("AI output was not a JSON object");

        Extraction x = new Extraction();
        x.criteria.setPropertyType(text(n, "propertyType"));
        x.criteria.setLocation(text(n, "location"));
        x.criteria.setMinRent(number(n, "minRent"));
        x.criteria.setMaxRent(number(n, "maxRent"));
        List<String> kws = new ArrayList<>();
        JsonNode k = n.get("keywords");
        if (k != null && k.isArray()) k.forEach(e -> { if (e.isTextual()) kws.add(e.asText()); });
        x.criteria.setKeywords(kws);
        x.reset = n.path("reset").asBoolean(false);
        JsonNode c = n.get("clear");
        if (c != null && c.isArray()) {
            Set<String> s = new java.util.HashSet<>();
            c.forEach(e -> { if (e.isTextual()) s.add(e.asText()); });
            x.clear = s;
        }
        return x;
    }

    private static String text(JsonNode n, String f) {
        JsonNode v = n.get(f);
        return v != null && v.isTextual() && !v.asText().isBlank() ? v.asText() : null;
    }

    private static Double number(JsonNode n, String f) {
        JsonNode v = n.get(f);
        if (v == null || v.isNull()) return null;
        if (v.isNumber()) return v.asDouble();
        if (v.isTextual()) {
            try { return Double.parseDouble(v.asText().replaceAll("[₹,\\s]", "")); }
            catch (NumberFormatException e) { throw bad("Invalid number for " + f); }
        }
        throw bad("Invalid number for " + f);
    }

    private static AiException bad(String m) {
        return new AiException(HttpStatus.BAD_GATEWAY, "The AI returned an unusable response. Please rephrase and try again. (" + m + ")");
    }
}
