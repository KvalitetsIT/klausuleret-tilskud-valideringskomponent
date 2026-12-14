package dk.kvalitetsit.itukt.validation.service.mapping.error;

import dk.kvalitetsit.itukt.common.model.PrescriptionValidationError;
import dk.kvalitetsit.itukt.common.model.ValidationError;

public class ExtendedErrorMessageAssembler implements ErrorMessageAssembler<PrescriptionValidationError> {
    private static final String MESSAGE = "Opfyldelse af tilskudsklausulen for '%s' kan ikke bekræftes. %s. Fejlkode: %d. Klausulkode: %s";
    private final ErrorMessageAssembler<ValidationError> errorMessageAssembler;

    public ExtendedErrorMessageAssembler(ErrorMessageAssembler<ValidationError> errorMessageAssembler) {
        this.errorMessageAssembler = errorMessageAssembler;
    }

    @Override
    public String assemble(PrescriptionValidationError error) {
        return MESSAGE.formatted(
                error.drugName(),
                errorMessageAssembler.assemble(error.content()),
                error.clauseError().code(),
                error.clauseName().value()
        );
    }
}
