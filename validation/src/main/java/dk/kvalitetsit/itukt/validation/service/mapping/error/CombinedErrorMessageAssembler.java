package dk.kvalitetsit.itukt.validation.service.mapping.error;

import dk.kvalitetsit.itukt.common.model.ValidationError;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.stream.Collectors;

public class CombinedErrorMessageAssembler implements MergingErrorMessageAssembler<ValidationError> {
    private final MergingErrorMessageAssembler<ValidationError.ConditionError> conditionAssembler;
    private final MergingErrorMessageAssembler<ValidationError.ExistingDrugMedicationError> existingDrugMedicationAssembler;
    private final ErrorMessageAssembler<ValidationError.AndError> andAssembler;
    private final ErrorMessageAssembler<ValidationError.OrError> orAssembler;

    public CombinedErrorMessageAssembler(ErrorMessageAssemblerFactory factory) {
        this.conditionAssembler = factory.createConditionAssembler();
        this.existingDrugMedicationAssembler = factory.createExistingDrugMedicationAssembler();
        this.andAssembler = factory.createAndAssembler(this);
        this.orAssembler = factory.createOrAssembler(this);
    }

    @Override
    public String assemble(ValidationError error) {
        return switch (error) {
            case ValidationError.ConditionError conditionError -> conditionAssembler.assemble(conditionError);
            case ValidationError.ExistingDrugMedicationError existingDrugMedicationError ->
                    existingDrugMedicationAssembler.assemble(existingDrugMedicationError);
            case ValidationError.AndError andError -> andAssembler.assemble(andError);
            case ValidationError.OrError orError -> orAssembler.assemble(orError);
        };
    }

    @Override
    public String merge(List<ValidationError> errors) {
        if (errors.isEmpty()) throw new IllegalStateException("Expected at least a single error, but none were given");
        return errors.stream()
                .collect(Collectors.groupingBy(ValidationError::getClass, LinkedHashMap::new, Collectors.toList()))
                .values().stream()
                .map(this::mergeSameType)
                .collect(Collectors.joining(" eller "));

    }

    private <T extends ValidationError> String mergeSameType(List<T> errors) {
        return switch (errors.getFirst()) {
            case ValidationError.ConditionError _ ->
                    conditionAssembler.merge(castList(errors, ValidationError.ConditionError.class));
            case ValidationError.ExistingDrugMedicationError _ ->
                    existingDrugMedicationAssembler.merge(castList(errors, ValidationError.ExistingDrugMedicationError.class));
            case ValidationError.AndError _, ValidationError.OrError _ ->
                    throw new IllegalStateException("Unexpected value: " + errors.getFirst());
        };
    }

    private static <T extends ValidationError> List<T> castList(List<?> list, Class<T> clazz) {
        return list.stream()
                .map(clazz::cast)
                .toList();
    }
}
