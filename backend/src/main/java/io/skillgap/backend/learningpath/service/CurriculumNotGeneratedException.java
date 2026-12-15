package io.skillgap.backend.learningpath.service;

public class CurriculumNotGeneratedException extends RuntimeException {

    public CurriculumNotGeneratedException(long learnerId, long targetJobId) {
        super("No active learning curriculum exists for learner " + learnerId
                + " and target profession " + targetJobId + "; one must be generated first");
    }
}
