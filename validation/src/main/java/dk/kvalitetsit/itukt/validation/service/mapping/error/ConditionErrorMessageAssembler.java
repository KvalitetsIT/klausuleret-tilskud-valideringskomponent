package dk.kvalitetsit.itukt.validation.service.mapping.error;

import dk.kvalitetsit.itukt.common.model.Indication;
import dk.kvalitetsit.itukt.common.model.Operator;
import dk.kvalitetsit.itukt.common.model.ValidationError;
import dk.kvalitetsit.itukt.common.service.StamdataCacheService;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public class ConditionErrorMessageAssembler implements ErrorMessageAssembler<ValidationError.ConditionError>, ErrorMessageMerger<ValidationError.ConditionError> {
    private static final String OR_SEPARATOR = " eller ";
    private final StamdataCacheService<Indication> indicationCache;

    public ConditionErrorMessageAssembler(StamdataCacheService<Indication> indicationCache) {
        this.indicationCache = indicationCache;
    }

    @Override
    public String assemble(ValidationError.ConditionError error) {
        return assemble(error.field(), error.operator(), mapValue(error.field(), error.value()));
    }

    @Override
    public String merge(List<ValidationError.ConditionError> errors) {
        return errors.stream()
                .collect(Collectors.groupingBy(ValidationError.ConditionError::field))
                .entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> merge(entry.getKey(), entry.getValue()))
                .collect(Collectors.joining(OR_SEPARATOR));
    }

    private String merge(ValidationError.ConditionError.Field field, List<ValidationError.ConditionError> errors) {
        return errors.stream()
                .collect(Collectors.groupingBy(ValidationError.ConditionError::operator))
                .entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> merge(field, entry.getKey(), entry.getValue()))
                .collect(Collectors.joining(OR_SEPARATOR));
    }

    private String merge(ValidationError.ConditionError.Field field, Operator operator, List<ValidationError.ConditionError> errors) {
        String combinedValues = errors.stream()
                .map(error -> mapValue(field, error.value()))
                .collect(Collectors.joining(OR_SEPARATOR));
        return assemble(field, operator, combinedValues);
    }

    private String assemble(ValidationError.ConditionError.Field field, Operator operator, String value) {
        return String.join(" ",
                toErrorString(field),
                toErrorString(operator),
                value
        );
    }

    private String toErrorString(Operator operator) {
        return switch (operator) {
            case EQUAL -> "skal være";
            case GREATER_THAN_OR_EQUAL_TO -> "skal være større end eller lig";
            case LESS_THAN_OR_EQUAL_TO -> "skal være mindre end eller lig";
            case GREATER_THAN -> "skal være større end";
            case LESS_THAN -> "skal være mindre end";
        };
    }

    private String toErrorString(ValidationError.ConditionError.Field field) {
        return switch (field) {
            case AGE -> "alder";
            case INDICATION -> "indikation";
            case DOCTOR_SPECIALITY -> "lægespeciale";
            case DEPARTMENT_SPECIALITY -> "afdelingens speciale";
        };
    }

    private String mapValue(ValidationError.ConditionError.Field field, String value) {
        Optional<String> mappedValue = switch (field) {
            case INDICATION -> indicationCache.get(value).map(Indication::text);
            default -> Optional.empty();
        };
        return "'%s'".formatted(mappedValue.orElse(value));
    }
}
