package com.example.demo.ai;

import com.example.demo.model.Housedata;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Builds a Mongo query from validated criteria using only allowlisted fields. */
@Service
public class PropertySearchService {
    public static final int MAX_RESULTS = 20;

    private final MongoTemplate mongoTemplate;

    public PropertySearchService(MongoTemplate mongoTemplate) { this.mongoTemplate = mongoTemplate; }

    public List<Housedata> search(PropertySearchCriteria c) {
        try {
            return mongoTemplate.find(buildQuery(c), Housedata.class);
        } catch (RuntimeException e) {
            throw new AiException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not search properties right now.", e);
        }
    }

    Query buildQuery(PropertySearchCriteria c) {
        List<Criteria> all = new ArrayList<>();
        if (c.getPropertyType() != null) {
            all.add(Criteria.where("propertyType").regex("^" + Pattern.quote(c.getPropertyType()) + "$", "i"));
        }
        if (c.getLocation() != null) {
            all.add(Criteria.where("location").regex(Pattern.quote(c.getLocation()), "i"));
        }
        if (c.getMinRent() != null || c.getMaxRent() != null) {
            Criteria r = Criteria.where("rent");
            if (c.getMinRent() != null) r = r.gte(c.getMinRent());
            if (c.getMaxRent() != null) r = r.lte(c.getMaxRent());
            all.add(r);
        }
        for (String k : c.getKeywords()) {
            String q = Pattern.quote(k);
            all.add(new Criteria().orOperator(
                    Criteria.where("description").regex(q, "i"),
                    Criteria.where("location").regex(q, "i")));
        }
        Query query = all.isEmpty() ? new Query() : new Query(new Criteria().andOperator(all.toArray(new Criteria[0])));
        return query.with(Sort.by(Sort.Direction.ASC, "rent")).limit(MAX_RESULTS);
    }
}
