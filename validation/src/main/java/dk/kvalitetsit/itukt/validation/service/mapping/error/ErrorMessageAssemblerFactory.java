package dk.kvalitetsit.itukt.validation.service.mapping.error;

import dk.kvalitetsit.itukt.common.model.Indication;
import dk.kvalitetsit.itukt.common.model.Medication;
import dk.kvalitetsit.itukt.common.model.ValidationError;
import dk.kvalitetsit.itukt.common.service.StamdataCacheService;

public class ErrorMessageAssemblerFactory {

    private final ConditionErrorMessageAssembler conditionErrorMessageAssembler;
    private final ExistingDrugMedicationErrorMessageAssembler existingDrugMedicationErrorMessageAssembler;

    public ErrorMessageAssemblerFactory(
            StamdataCacheService<Indication> indicationCache,
            StamdataCacheService<Medication.ATC> atcCache,
            StamdataCacheService<Medication.Form> formCache,
            StamdataCacheService<Medication.Route> routeCache) {
        conditionErrorMessageAssembler = new ConditionErrorMessageAssembler(indicationCache);
        existingDrugMedicationErrorMessageAssembler = new ExistingDrugMedicationErrorMessageAssembler(atcCache, formCache, routeCache);
    }

    public ConditionErrorMessageAssembler getConditionAssembler() {
        return conditionErrorMessageAssembler;
    }

    public ExistingDrugMedicationErrorMessageAssembler getExistingDrugMedicationAssembler() {
        return existingDrugMedicationErrorMessageAssembler;
    }

    public ErrorMessageAssembler<ValidationError.AndError> createAndAssembler(ErrorMessageAssembler<ValidationError> combinedAssembler) {
        return new AndErrorMessageAssembler(combinedAssembler);
    }

    public ErrorMessageAssembler<ValidationError.OrError> createOrAssembler(ErrorMessageAssembler<ValidationError> combinedAssembler) {
        return new OrErrorMessageAssembler(combinedAssembler, conditionErrorMessageAssembler, existingDrugMedicationErrorMessageAssembler);
    }
}
