package dk.kvalitetsit.itukt.validation.service.mapping.error;

import dk.kvalitetsit.itukt.common.model.ValidationError;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;

@ExtendWith(MockitoExtension.class)
class OrErrorMessageAssemblerTest {
    @Mock
    private MergingErrorMessageAssembler<ValidationError> combinedErrorMessageAssembler;

    @InjectMocks
    private OrErrorMessageAssembler orErrorMessageAssembler;

    @Test
    void assemble_WithAndErrorAndConditionError_ReturnsAssembledErrorString() {
        var leftError = Mockito.mock(ValidationError.AndError.class);
        Mockito.when(combinedErrorMessageAssembler.assemble(leftError)).thenReturn("left error");
        var rightError = Mockito.mock(ValidationError.ConditionError.class);
        Mockito.when(combinedErrorMessageAssembler.assemble(rightError)).thenReturn("right error");
        var orError = new ValidationError.OrError(leftError, rightError);

        String errorString = orErrorMessageAssembler.assemble(orError);

        assertEquals("left error eller right error", errorString);
    }

    @Test
    void assemble_WithOrChain_ReturnsMergedErrorString() {
        var error1 = Mockito.mock(ValidationError.ConditionError.class);
        var error2 = Mockito.mock(ValidationError.ExistingDrugMedicationError.class);
        var error3 = Mockito.mock(ValidationError.ConditionError.class);
        var orError1 = new ValidationError.OrError(error2, error3);
        var orError2 = new ValidationError.OrError(error1, orError1);
        Mockito.when(combinedErrorMessageAssembler.merge(
                Mockito.argThat(errors -> errors.size() == 3 && errors.contains(error1) && errors.contains(error2) && errors.contains(error3))))
                .thenReturn("merged error");

        String errorString = orErrorMessageAssembler.assemble(orError2);

        assertEquals("merged error", errorString);
    }
}