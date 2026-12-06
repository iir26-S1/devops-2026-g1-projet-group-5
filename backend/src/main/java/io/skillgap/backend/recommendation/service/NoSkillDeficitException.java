package io.skillgap.backend.recommendation.service;

import java.util.List;

public class NoSkillDeficitException extends RuntimeException {

    public NoSkillDeficitException(long learnerId, List<Long> satisfiedSkillIds) {
        super("Learner " + learnerId + " already reaches the target level for every assessed skill"
                + " required by the job " + satisfiedSkillIds
                + "; there is no skill gap to recommend against");
    }
}
