package dk.kvalitetsit.itukt.common.model;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class IndicationConditionExpressionTest {

    @Test
    void validates_WhenValueIsEmpty_ReturnsValidationError() {
        var stringCondition = new IndicationConditionExpression("testValue");
        ValidationInput validationInput = Mockito.mock(ValidationInput.class);
        Mockito.when(validationInput.indicationCode()).thenReturn(Optional.empty());

        var validationError = stringCondition.validates(validationInput);

        assertTrue(validationError.isPresent());
        var conditionError = assertInstanceOf(ValidationError.ConditionError.class, validationError.get());
        assertEquals(ValidationError.ConditionError.Field.INDICATION, conditionError.field());
        assertEquals(Operator.EQUAL, conditionError.operator());
        assertEquals("testValue", conditionError.value());
    }

    @Test
    void validates_WhenValueIsDifferentThanRequired_ReturnsValidationError() {
        var stringCondition = new IndicationConditionExpression("testValue");
        ValidationInput validationInput = Mockito.mock(ValidationInput.class);
        Mockito.when(validationInput.indicationCode()).thenReturn(Optional.of("different value"));

        var validationError = stringCondition.validates(validationInput);

        assertTrue(validationError.isPresent());
        var conditionError = assertInstanceOf(ValidationError.ConditionError.class, validationError.get());
        assertEquals(ValidationError.ConditionError.Field.INDICATION, conditionError.field());
        assertEquals(Operator.EQUAL, conditionError.operator());
        assertEquals("testValue", conditionError.value());
    }

    @Test
    void validates_WhenValueIsEqualToRequired_ReturnsNoErrors() {
        var stringCondition = new IndicationConditionExpression("testValue");
        ValidationInput validationInput = Mockito.mock(ValidationInput.class);
        Mockito.when(validationInput.indicationCode()).thenReturn(Optional.of("testValue"));

        boolean validates = stringCondition.validates(validationInput).isEmpty();

        assertTrue(validates);
    }

    @Test
    void validates_WhenValueIsEqualToRequiredButDifferentCase_ReturnsNoErrors() {
        var stringCondition = new IndicationConditionExpression("test");
        ValidationInput validationInput = Mockito.mock(ValidationInput.class);
        Mockito.when(validationInput.indicationCode()).thenReturn(Optional.of("TeSt"));

        boolean validates = stringCondition.validates(validationInput).isEmpty();

        assertTrue(validates);
    }
}