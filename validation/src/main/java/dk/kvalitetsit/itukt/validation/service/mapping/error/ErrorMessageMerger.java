package dk.kvalitetsit.itukt.validation.service.mapping.error;

import dk.kvalitetsit.itukt.common.model.ValidationError;

import java.util.List;

public interface ErrorMessageMerger<T extends ValidationError> {
    /**
     * Merges a list of validation errors into a single assembled string.
     */
    String merge(List<T> errors);
}
