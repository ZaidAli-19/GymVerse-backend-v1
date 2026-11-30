package com.company.GymVerse.repositories.tenant.projection.trainer;

/**
 * Projection for assigned member counts grouped by trainer user ID.
 */
public interface TrainerAssignedCountProjection {

    Long getTrainerUserId();

    Long getAssignedCount();
}
