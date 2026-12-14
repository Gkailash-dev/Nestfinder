package com.example.demo.ai;

import java.util.ArrayList;
import java.util.List;

/** Structured, validated search filters. Only fields that exist on Housedata are supported. */
public class PropertySearchCriteria {
    private String propertyType;
    private String location;
    private Double minRent;
    private Double maxRent;
    private List<String> keywords = new ArrayList<>();

    public PropertySearchCriteria() {}

    public PropertySearchCriteria copy() {
        PropertySearchCriteria c = new PropertySearchCriteria();
        c.propertyType = propertyType;
        c.location = location;
        c.minRent = minRent;
        c.maxRent = maxRent;
        c.keywords = new ArrayList<>(keywords);
        return c;
    }

    public boolean isEmpty() {
        return propertyType == null && location == null && minRent == null && maxRent == null && keywords.isEmpty();
    }

    public String getPropertyType() { return propertyType; }
    public void setPropertyType(String v) { this.propertyType = v; }
    public String getLocation() { return location; }
    public void setLocation(String v) { this.location = v; }
    public Double getMinRent() { return minRent; }
    public void setMinRent(Double v) { this.minRent = v; }
    public Double getMaxRent() { return maxRent; }
    public void setMaxRent(Double v) { this.maxRent = v; }
    public List<String> getKeywords() { return keywords; }
    public void setKeywords(List<String> v) { this.keywords = v == null ? new ArrayList<>() : new ArrayList<>(v); }
}
