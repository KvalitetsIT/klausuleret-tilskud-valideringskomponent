package dk.kvalitetsit.itukt.validation.service.mapping.error;

import dk.kvalitetsit.itukt.common.model.Clause;
import dk.kvalitetsit.itukt.common.model.PrescriptionValidationError;
import dk.kvalitetsit.itukt.common.model.ValidationError;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;

@ExtendWith(MockitoExtension.class)
class ExtendedErrorMessageAssemblerTest {
    @Mock
    private ErrorMessageAssembler<ValidationError> errorMessageAssembler;

    @InjectMocks
    private ExtendedErrorMessageAssembler extendedErrorMessageAssembler;

    @Test
    void assemble_ReturnsExtendedErrorMessage() {
        String errorMessage = "error message";
        var error = new PrescriptionValidationError(
                "drug name",
                new Clause.Name("clause name"),
                new Clause.Error("test", 5),
                Mockito.mock(ValidationError.ConditionError.class)
        );
        Mockito.when(errorMessageAssembler.assemble(error.content())).thenReturn(errorMessage);

        String extendedErrorMessage = extendedErrorMessageAssembler.assemble(error);

        String expectedMessage = "Opfyldelse af tilskudsklausulen for '%s' kan ikke bekræftes. %s. Fejlkode: %d. Klausulkode: %s"
                .formatted(error.drugName(), errorMessage, error.clauseError().code(), error.clauseName().value());
        assertEquals(expectedMessage, extendedErrorMessage);
    }
}