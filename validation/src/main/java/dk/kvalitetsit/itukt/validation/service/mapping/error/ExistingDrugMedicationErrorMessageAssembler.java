package dk.kvalitetsit.itukt.validation.service.mapping.error;

import dk.kvalitetsit.itukt.common.model.ExistingDrugMedicationConditionExpression;
import dk.kvalitetsit.itukt.common.model.Medication;
import dk.kvalitetsit.itukt.common.model.ValidationError;
import dk.kvalitetsit.itukt.common.service.StamdataCacheService;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class ExistingDrugMedicationErrorMessageAssembler implements ErrorMessageAssembler<ValidationError.ExistingDrugMedicationError>, ErrorMessageMerger<ValidationError.ExistingDrugMedicationError> {
    private static final String MESSAGE_PREFIX = "tidligere medicinsk behandling med følgende påkrævet: ";
    private static final String OR_SEPARATOR = " eller ";
    private final StamdataCacheService<Medication.ATC> atcCache;
    private final StamdataCacheService<Medication.Form> formCache;
    private final StamdataCacheService<Medication.Route> routeCache;

    public ExistingDrugMedicationErrorMessageAssembler(
            StamdataCacheService<Medication.ATC> atcCache,
            StamdataCacheService<Medication.Form> formCache,
            StamdataCacheService<Medication.Route> routeCache) {
        this.atcCache = atcCache;
        this.formCache = formCache;
        this.routeCache = routeCache;
    }

    @Override
    public String assemble(ValidationError.ExistingDrugMedicationError error) {
        return MESSAGE_PREFIX + assembleValues(error);
    }

    @Override
    public String merge(List<ValidationError.ExistingDrugMedicationError> errors) {
        return errors.stream()
                .map(this::assembleValues)
                .collect(Collectors.joining(OR_SEPARATOR, MESSAGE_PREFIX, ""));
    }

    private String assembleValues(ValidationError.ExistingDrugMedicationError error) {
        return Stream.of(
                        toErrorString("ATC", error.existingDrugMedication().atcCode(),
                                code -> atcCache.get(code).map(Medication.ATC::text)),
                        toErrorString("Formkode", error.existingDrugMedication().formCode(),
                                code -> formCache.get(code).map(Medication.Form::text)),
                        toErrorString("Administrationsvejkode", error.existingDrugMedication().routeOfAdministrationCode(),
                                code -> routeCache.get(code).map(Medication.Route::text))
                )
                .flatMap(Optional::stream)
                .collect(Collectors.joining(", "));
    }

    private Optional<String> toErrorString(String key, String value, Function<String, Optional<String>> valueMapper) {
        return nonWildcard(value)
                .map(valueMapper)
                .map(mappedValue -> mappedValue
                        .map(mv -> "%s = '%s' (%s)".formatted(key, mv, value))
                        .orElse("%s = '%s'".formatted(key, value)));
    }

    private Optional<String> nonWildcard(String value) {
        return value.equals(ExistingDrugMedicationConditionExpression.WILDCARD)
                ? Optional.empty()
                : Optional.of(value);
    }
}
