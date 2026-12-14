package com.example.demo.ai;

import com.example.demo.model.Housedata;

/** Public view of a listing. Deliberately omits owner name, phone and email. */
public record PropertyResponse(String id, String propertyType, String location, Double rent,
                               String description, String imageUrls, String status, String advancePayment) {
    public static PropertyResponse from(Housedata h) {
        return new PropertyResponse(h.getId(), h.getPropertyType(), h.getLocation(), h.getRent(),
                h.getDescription(), h.getImageUrls(), h.getStatus(), h.getAdvancePayment());
    }
}
