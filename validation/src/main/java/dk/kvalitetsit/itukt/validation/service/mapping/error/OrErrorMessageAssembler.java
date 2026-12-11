package dk.kvalitetsit.itukt.validation.service.mapping.error;

import dk.kvalitetsit.itukt.common.model.ValidationError;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class OrErrorMessageAssembler implements ErrorMessageAssembler<ValidationError.OrError> {
    private static final String OR_SEPARATOR = " eller ";
    private final ErrorMessageAssembler<ValidationError> combinedErrorMessageAssembler;
    private final ErrorMessageMerger<ValidationError.ConditionError> conditionErrorMerger;
    private final ErrorMessageMerger<ValidationError.ExistingDrugMedicationError> existingDrugMedicationErrorMerger;

    public OrErrorMessageAssembler(ErrorMessageAssembler<ValidationError> combinedErrorMessageAssembler, ErrorMessageMerger<ValidationError.ConditionError> conditionErrorMerger, ErrorMessageMerger<ValidationError.ExistingDrugMedicationError> existingDrugMedicationErrorMerger) {
        this.combinedErrorMessageAssembler = combinedErrorMessageAssembler;
        this.conditionErrorMerger = conditionErrorMerger;
        this.existingDrugMedicationErrorMerger = existingDrugMedicationErrorMerger;
    }

    @Override
    public String assemble(ValidationError.OrError error) {
        List<ValidationError> orChainedErrors = getOrChainedErrors(error);
        return merge(orChainedErrors);
    }

    private List<ValidationError> getOrChainedErrors(ValidationError.OrError error) {
        var leftChainedErrors = getOrChainedErrors(error.e1());
        var rightChainedErrors = getOrChainedErrors(error.e2());
        if (leftChainedErrors.isEmpty() || rightChainedErrors.isEmpty()) return List.of();
        return Stream.concat(leftChainedErrors.stream(), rightChainedErrors.stream()).toList();
    }

    private List<ValidationError> getOrChainedErrors(ValidationError error) {
        if (error instanceof ValidationError.OrError orError) {
            return getOrChainedErrors(orError);
        }
        return List.of(error);
    }

    private String merge(List<ValidationError> errors) {
        return errors.stream()
                .collect(Collectors.groupingBy(ValidationError::getClass, LinkedHashMap::new, Collectors.toList()))
                .values().stream()
                .sorted(Comparator.comparing(list -> list.getFirst().getClass().getSimpleName()))
                .map(this::mergeSameType)
                .collect(Collectors.joining(OR_SEPARATOR));

    }

    private <T extends ValidationError> String mergeSameType(List<T> errors) {
        return switch (errors.getFirst()) {
            case ValidationError.ConditionError _ ->
                    conditionErrorMerger.merge(castList(errors, ValidationError.ConditionError.class));
            case ValidationError.ExistingDrugMedicationError _ ->
                    existingDrugMedicationErrorMerger.merge(castList(errors, ValidationError.ExistingDrugMedicationError.class));
            case ValidationError.AndError _, ValidationError.OrError _ -> errors.stream()
                    .map(combinedErrorMessageAssembler::assemble)
                    .collect(Collectors.joining(OR_SEPARATOR));
        };
    }

    private static <T extends ValidationError> List<T> castList(List<?> list, Class<T> clazz) {
        return list.stream()
                .map(clazz::cast)
                .toList();
    }
}
