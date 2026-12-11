package dk.kvalitetsit.itukt.validation.service.mapping.error;

import dk.kvalitetsit.itukt.common.model.ValidationError;

public interface MergingErrorMessageAssembler<T extends ValidationError> extends ErrorMessageAssembler<T>, ErrorMessageMerger<T> {
}
