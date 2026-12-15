package io.skillgap.backend.learningpath.service;

import java.util.List;

public class MilestoneUnavailableException extends RuntimeException {

    public MilestoneUnavailableException(String message) {
        super(message);
    }

    public static MilestoneUnavailableException archived(long milestoneId, List<Long> archivedResourceIds) {
        return new MilestoneUnavailableException("Milestone " + milestoneId
                + " cannot be completed because its learning resource is archived: " + archivedResourceIds);
    }
}
