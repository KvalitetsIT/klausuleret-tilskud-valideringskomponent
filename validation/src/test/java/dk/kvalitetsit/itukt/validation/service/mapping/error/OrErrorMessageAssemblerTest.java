package dk.kvalitetsit.itukt.validation.service.mapping.error;

import dk.kvalitetsit.itukt.common.model.ValidationError;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;

@ExtendWith(MockitoExtension.class)
class OrErrorMessageAssemblerTest {
    @Mock
    private ErrorMessageAssembler<ValidationError> combinedErrorMessageAssembler;

    @Mock
    private ErrorMessageMerger<ValidationError.ConditionError> conditionErrorMerger;

    @Mock
    private ErrorMessageMerger<ValidationError.ExistingDrugMedicationError> existingDrugMedicationErrorMerger;

    private OrErrorMessageAssembler orErrorMessageAssembler;

    @BeforeEach
    void setUp() {
        orErrorMessageAssembler = new OrErrorMessageAssembler(combinedErrorMessageAssembler, conditionErrorMerger, existingDrugMedicationErrorMerger);
    }

    @Test
    void assemble_WithAndErrors_ReturnsAssembledErrorString() {
        var leftError = Mockito.mock(ValidationError.AndError.class);
        Mockito.when(combinedErrorMessageAssembler.assemble(leftError)).thenReturn("left error");
        var rightError = Mockito.mock(ValidationError.AndError.class);
        Mockito.when(combinedErrorMessageAssembler.assemble(rightError)).thenReturn("right error");
        var orError = new ValidationError.OrError(leftError, rightError);

        String errorString = orErrorMessageAssembler.assemble(orError);

        assertEquals("left error eller right error", errorString);
    }

    @Test
    void assemble_WithOrChain_ReturnsMergedErrorString() {
        var conditionError1 = Mockito.mock(ValidationError.ConditionError.class);
        var conditionError2 = Mockito.mock(ValidationError.ConditionError.class);
        var edmError1 = Mockito.mock(ValidationError.ExistingDrugMedicationError.class);
        var edmError2 = Mockito.mock(ValidationError.ExistingDrugMedicationError.class);
        var orError1 = new ValidationError.OrError(edmError1, conditionError1);
        var orError2 = new ValidationError.OrError(conditionError2, edmError2);
        Mockito.when(conditionErrorMerger.merge(
                Mockito.argThat(list -> list.size() == 2 && list.contains(conditionError1) && list.contains(conditionError2))))
                .thenReturn("merged condition error");
        Mockito.when(existingDrugMedicationErrorMerger.merge(
                Mockito.argThat(list -> list.size() == 2 && list.contains(edmError1) && list.contains(edmError2))))
                .thenReturn("merged edm error");
        var errorInput = new ValidationError.OrError(orError1, orError2);

        String errorString = orErrorMessageAssembler.assemble(errorInput);

        assertEquals("merged condition error eller merged edm error", errorString);
    }
}