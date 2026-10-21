package com.cjlu.campusdesk.model;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Service-level agreement for a category: how long a ticket of that category may
 * stay in response / resolution before it is considered breached (FR-12).
 */
public class SlaPolicy {
    private final String policyId;
    private final Duration maxResponseTime;
    private final Duration maxResolveTime;

    public SlaPolicy(String policyId, Duration maxResponseTime, Duration maxResolveTime) {
        this.policyId = policyId;
        this.maxResponseTime = maxResponseTime;
        this.maxResolveTime = maxResolveTime;
    }

    public String getPolicyId() {
        return policyId;
    }

    public Duration getMaxResponseTime() {
        return maxResponseTime;
    }

    public Duration getMaxResolveTime() {
        return maxResolveTime;
    }

    /** True if the resolution deadline measured from createdAt has passed. */
    public boolean isResolveBreached(LocalDateTime createdAt) {
        return LocalDateTime.now().isAfter(createdAt.plus(maxResolveTime));
    }
}
