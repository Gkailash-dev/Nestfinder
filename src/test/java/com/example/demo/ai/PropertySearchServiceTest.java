package com.example.demo.ai;

import com.example.demo.model.Housedata;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class PropertySearchServiceTest {
    private final MongoTemplate mongo = mock(MongoTemplate.class);
    private final PropertySearchService service = new PropertySearchService(mongo);

    @Test void buildsQueryOnAllowlistedFieldsOnly() {
        var c = new PropertySearchCriteria();
        c.setPropertyType("house"); c.setLocation("Chennai"); c.setMaxRent(12000d); c.setMinRent(1000d);
        c.setKeywords(List.of("parking"));
        Query q = service.buildQuery(c);
        String json = q.getQueryObject().toJson();
        for (String f : List.of("propertyType", "location", "rent", "description")) assertTrue(json.contains(f), f);
        assertFalse(json.contains("phoneNumber") || json.contains("email") || json.contains("ownerName"));
        assertEquals(PropertySearchService.MAX_RESULTS, q.getLimit());
    }

    @Test void userTextIsQuotedSoRegexInjectionIsLiteral() {
        var c = new PropertySearchCriteria();
        c.setLocation(".*");
        String json = service.buildQuery(c).getQueryObject().toJson();
        assertTrue(json.contains("\\\\Q.*\\\\E") || json.contains("\\Q.*\\E"), json);
        assertFalse(json.contains("$where"));
    }

    @Test void emptyCriteriaGivesUnfilteredLimitedQuery() {
        Query q = service.buildQuery(new PropertySearchCriteria());
        assertTrue(q.getQueryObject().isEmpty());
        assertEquals(PropertySearchService.MAX_RESULTS, q.getLimit());
    }

    @Test void returnsResultsAndEmptyList() {
        when(mongo.find(any(Query.class), eq(Housedata.class))).thenReturn(List.of(new Housedata()));
        assertEquals(1, service.search(new PropertySearchCriteria()).size());
        when(mongo.find(any(Query.class), eq(Housedata.class))).thenReturn(List.of());
        assertTrue(service.search(new PropertySearchCriteria()).isEmpty());
    }

    @Test void mongoFailureBecomes500WithoutLeakingDetails() {
        when(mongo.find(any(Query.class), eq(Housedata.class))).thenThrow(new DataAccessResourceFailureException("mongodb+srv://secret@host"));
        var e = assertThrows(AiException.class, () -> service.search(new PropertySearchCriteria()));
        assertEquals(500, e.getStatus().value());
        assertFalse(e.getMessage().contains("secret"));
    }
}
