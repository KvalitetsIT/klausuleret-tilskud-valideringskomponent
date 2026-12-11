package dk.kvalitetsit.itukt.validation.service.mapping.error;

import dk.kvalitetsit.itukt.common.model.Indication;
import dk.kvalitetsit.itukt.common.model.Operator;
import dk.kvalitetsit.itukt.common.model.ValidationError;
import dk.kvalitetsit.itukt.common.service.StamdataCacheService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

@ExtendWith(MockitoExtension.class)
class ConditionErrorMessageAssemblerTest {
    @Mock
    private StamdataCacheService<Indication> indicationCache;

    @InjectMocks
    private ConditionErrorMessageAssembler assembler;

    @Test
    void assemble_WithEqualsOperator_ReturnsCorrespondingErrorString() {
        var conditionError = new ValidationError.ConditionError(ValidationError.ConditionError.Field.AGE, Operator.EQUAL, "0");

        String errorString = assembler.assemble(conditionError);

        assertEquals("alder skal være '0'", errorString);
    }

    @Test
    void assemble_WithGreaterThanOperator_ReturnsCorrespondingErrorString() {
        var conditionError = new ValidationError.ConditionError(ValidationError.ConditionError.Field.AGE, Operator.GREATER_THAN, "0");

        String errorString = assembler.assemble(conditionError);

        assertEquals("alder skal være større end '0'", errorString);
    }

    @Test
    void assemble_WithGreaterOrEqualsThanOperator_ReturnsCorrespondingErrorString() {
        var conditionError = new ValidationError.ConditionError(ValidationError.ConditionError.Field.AGE, Operator.GREATER_THAN_OR_EQUAL_TO, "0");

        String errorString = assembler.assemble(conditionError);

        assertEquals("alder skal være større end eller lig '0'", errorString);
    }

    @Test
    void assemble_WithLessThanOperator_ReturnsCorrespondingErrorString() {
        var conditionError = new ValidationError.ConditionError(ValidationError.ConditionError.Field.AGE, Operator.LESS_THAN, "0");

        String errorString = assembler.assemble(conditionError);

        assertEquals("alder skal være mindre end '0'", errorString);
    }

    @Test
    void assemble_WithLessOrEqualsThanOperator_ReturnsCorrespondingErrorString() {
        var conditionError = new ValidationError.ConditionError(ValidationError.ConditionError.Field.AGE, Operator.LESS_THAN_OR_EQUAL_TO, "0");

        String errorString = assembler.assemble(conditionError);

        assertEquals("alder skal være mindre end eller lig '0'", errorString);
    }

    @Test
    void assemble_WithIndicationEqualsOperator_ReturnsErrorStringWithMappedValue() {
        String indicationCode = "1234";
        var conditionError = new ValidationError.ConditionError(ValidationError.ConditionError.Field.INDICATION, Operator.EQUAL, indicationCode);
        Indication indication = new Indication(1234L, "mapped indication");
        Mockito.when(indicationCache.get(indicationCode)).thenReturn(Optional.of(indication));

        String errorString = assembler.assemble(conditionError);

        assertEquals("indikation skal være '%s'".formatted(indication.text()), errorString);
    }

    @Test
    void merge_ConditionsWithDifferentFields_ReturnsUnmergedString() {
        var conditionError1 = new ValidationError.ConditionError(ValidationError.ConditionError.Field.AGE, Operator.EQUAL, "0");
        var conditionError2 = new ValidationError.ConditionError(ValidationError.ConditionError.Field.INDICATION, Operator.EQUAL, "1234");

        String mergedString = assembler.merge(List.of(conditionError1, conditionError2));

        assertEquals("alder skal være '0' eller indikation skal være '1234'", mergedString);
    }

    @Test
    void merge_ConditionsWithFieldButDifferentOperators_ReturnsUnmergedString() {
        var conditionError1 = new ValidationError.ConditionError(ValidationError.ConditionError.Field.AGE, Operator.EQUAL, "0");
        var conditionError2 = new ValidationError.ConditionError(ValidationError.ConditionError.Field.AGE, Operator.GREATER_THAN, "0");

        String mergedString = assembler.merge(List.of(conditionError1, conditionError2));

        assertEquals("alder skal være '0' eller alder skal være større end '0'", mergedString);
    }

    @Test
    void merge_ConditionsWithSameFieldAndOperator_ReturnsMergedString() {
        var conditionError1 = new ValidationError.ConditionError(ValidationError.ConditionError.Field.AGE, Operator.EQUAL, "1");
        var conditionError2 = new ValidationError.ConditionError(ValidationError.ConditionError.Field.AGE, Operator.EQUAL, "2");
        var conditionError3 = new ValidationError.ConditionError(ValidationError.ConditionError.Field.AGE, Operator.GREATER_THAN, "3");
        var conditionError4 = new ValidationError.ConditionError(ValidationError.ConditionError.Field.AGE, Operator.GREATER_THAN, "4");
        var conditionError5 = new ValidationError.ConditionError(ValidationError.ConditionError.Field.INDICATION, Operator.EQUAL, "5");
        var conditionError6 = new ValidationError.ConditionError(ValidationError.ConditionError.Field.INDICATION, Operator.EQUAL, "6");
        var conditionError7 = new ValidationError.ConditionError(ValidationError.ConditionError.Field.DOCTOR_SPECIALITY, Operator.EQUAL, "7");
        var conditionError8 = new ValidationError.ConditionError(ValidationError.ConditionError.Field.DOCTOR_SPECIALITY, Operator.EQUAL, "8");
        var conditionError9 = new ValidationError.ConditionError(ValidationError.ConditionError.Field.DEPARTMENT_SPECIALITY, Operator.EQUAL, "9");
        var conditionError10 = new ValidationError.ConditionError(ValidationError.ConditionError.Field.DEPARTMENT_SPECIALITY, Operator.EQUAL, "10");


        String mergedString = assembler.merge(List.of(conditionError1, conditionError2, conditionError3, conditionError4, conditionError5, conditionError6, conditionError7, conditionError8, conditionError9, conditionError10));

        String expected = """
                alder skal være '1' eller '2' eller
                alder skal være større end '3' eller '4' eller
                indikation skal være '5' eller '6' eller
                lægespeciale skal være '7' eller '8' eller
                afdelingens speciale skal være '9' eller '10'""";
        assertEquals(expected.replace("\n", " "), mergedString);
    }
}