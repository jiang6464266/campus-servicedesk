package com.cjlu.campusdesk.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A repair category (e.g. Network, Dorm, Library). Each category carries its own
 * SLA policies (Category 1 -- 1..* SlaPolicy).
 */
public class Category {
    private final String categoryId;
    private final String name;
    private final String desc;
    private final List<SlaPolicy> policies = new ArrayList<>();

    public Category(String categoryId, String name, String desc) {
        this.categoryId = categoryId;
        this.name = name;
        this.desc = desc;
    }

    public String getCategoryId() {
        return categoryId;
    }

    public String getName() {
        return name;
    }

    public String getDesc() {
        return desc;
    }

    public List<SlaPolicy> getPolicies() {
        return Collections.unmodifiableList(policies);
    }

    public void addPolicy(SlaPolicy policy) {
        policies.add(policy);
    }

    /** Swing category combo boxes render this label instead of an object id. */
    @Override
    public String toString() {
        return name;
    }
}
