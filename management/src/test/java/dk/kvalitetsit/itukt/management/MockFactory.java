package dk.kvalitetsit.itukt.management;

import dk.kvalitetsit.itukt.common.model.AgeConditionExpression;
import dk.kvalitetsit.itukt.common.model.Clause;
import dk.kvalitetsit.itukt.common.model.Field;
import dk.kvalitetsit.itukt.common.model.IndicationConditionExpression;
import dk.kvalitetsit.itukt.management.boundary.ExpressionType;
import dk.kvalitetsit.itukt.management.repository.entity.ClauseEntity;
import dk.kvalitetsit.itukt.management.repository.entity.ExpressionEntity;
import dk.kvalitetsit.itukt.management.repository.entity.ExpressionEntity.BinaryExpressionEntity;
import dk.kvalitetsit.itukt.management.repository.entity.ExpressionEntity.NumberConditionEntity;
import dk.kvalitetsit.itukt.management.repository.entity.ExpressionEntity.StringConditionEntity;
import org.openapitools.model.*;
import org.openapitools.model.Error;

import java.time.ZoneOffset;
import java.util.Date;
import java.util.UUID;

import static dk.kvalitetsit.itukt.common.model.Operator.GREATER_THAN_OR_EQUAL_TO;

public class MockFactory {

    private static final StringConditionEntity EXPRESSION_2_ENTITY = new StringConditionEntity(2L, Field.INDICATION, "C10BA03");
    private static final StringConditionEntity EXPRESSION_3_ENTITY = new StringConditionEntity(3L, Field.INDICATION, "C10BA02");
    private static final StringConditionEntity EXPRESSION_4_ENTITY = new StringConditionEntity(4L, Field.INDICATION, "C10BA05");
    private static final BinaryExpressionEntity EXPRESSION_5_ENTITY = new BinaryExpressionEntity(EXPRESSION_3_ENTITY, dk.kvalitetsit.itukt.common.model.BinaryExpression.Operator.OR, EXPRESSION_4_ENTITY);
    private static final NumberConditionEntity EXPRESSION_6_ENTITY = new NumberConditionEntity(5L, Field.AGE, GREATER_THAN_OR_EQUAL_TO, 13);
    private static final BinaryExpressionEntity EXPRESSION_7_ENTITY = new BinaryExpressionEntity(
            5L,
            EXPRESSION_5_ENTITY,
            dk.kvalitetsit.itukt.common.model.BinaryExpression.Operator.AND,
            EXPRESSION_6_ENTITY
    );
    public static final ExpressionEntity EXPRESSION_1_ENTITY = new BinaryExpressionEntity(
            1L,
            EXPRESSION_2_ENTITY,
            dk.kvalitetsit.itukt.common.model.BinaryExpression.Operator.OR,
            EXPRESSION_7_ENTITY
    );
    public static ClauseEntity CLAUSE_1_ENTITY = new ClauseEntity(1L, UUID.randomUUID(), "NAME", Clause.Status.ACTIVE, 10800, "message", EXPRESSION_1_ENTITY, "tester", new Date(), null, null);
    private static final AgeConditionExpression EXPRESSION_6_MODEL = new AgeConditionExpression(
            EXPRESSION_6_ENTITY.operator(),
            EXPRESSION_6_ENTITY.value()
    );
    private static final AgeCondition EXPRESSION_6_DTO = new AgeCondition().type(ExpressionType.AGE)
            .operator(Operator.GREATER_THAN_OR_EQUAL_TO)
            .value(EXPRESSION_6_MODEL.value());
    private static final IndicationConditionExpression EXPRESSION_3_MODEL = new IndicationConditionExpression(
            EXPRESSION_3_ENTITY.value());
    private static final IndicationCondition EXPRESSION_3_DTO = new IndicationCondition().type(ExpressionType.INDICATION)
            .value((EXPRESSION_3_MODEL.requiredValue()));
    private static final IndicationConditionExpression EXPRESSION_4_MODEL = new IndicationConditionExpression(
            EXPRESSION_4_ENTITY.value());
    private static final dk.kvalitetsit.itukt.common.model.BinaryExpression EXPRESSION_5_MODEL = new dk.kvalitetsit.itukt.common.model.BinaryExpression(
            EXPRESSION_3_MODEL,
            EXPRESSION_5_ENTITY.operator(),
            EXPRESSION_4_MODEL);
    private static final IndicationCondition EXPRESSION_4_DTO = new IndicationCondition().type(ExpressionType.INDICATION)
            .value((EXPRESSION_4_MODEL.requiredValue()));
    private static final BinaryExpression EXPRESSION_5_DTO = new BinaryExpression()
            .type(ExpressionType.BINARY)
            .left(EXPRESSION_3_DTO)
            .operator(BinaryOperator.fromValue(EXPRESSION_5_MODEL.operator().name()))
            .right(EXPRESSION_4_DTO);
    private static final BinaryExpression EXPRESSION_7_DTO = new BinaryExpression()
            .type(ExpressionType.BINARY)
            .left(EXPRESSION_5_DTO)
            .operator(BinaryOperator.AND)
            .right(EXPRESSION_6_DTO);
    private static final IndicationConditionExpression EXPRESSION_2_MODEL = new IndicationConditionExpression(
            EXPRESSION_2_ENTITY.value()
    );
    public static final dk.kvalitetsit.itukt.common.model.BinaryExpression EXPRESSION_1_MODEL = new dk.kvalitetsit.itukt.common.model.BinaryExpression(
            EXPRESSION_2_MODEL,
            dk.kvalitetsit.itukt.common.model.BinaryExpression.Operator.OR,
            EXPRESSION_7_MODEL()
    );
    private static final Clause.Error CLAUSE_1_ERROR = new Clause.Error(CLAUSE_1_ENTITY.errorMessage(), CLAUSE_1_ENTITY.errorCode());
    public static final Clause CLAUSE_1_MODEL = new Clause(1L, new Clause.Name(CLAUSE_1_ENTITY.name()), CLAUSE_1_ENTITY.status(), CLAUSE_1_ENTITY.uuid(), CLAUSE_1_ERROR, EXPRESSION_1_MODEL, CLAUSE_1_ENTITY.createdBy(), CLAUSE_1_ENTITY.createdTime());

    private static final IndicationCondition EXPRESSION_2_DTO = new IndicationCondition()
            .type(ExpressionType.INDICATION)
            .value((EXPRESSION_2_MODEL.requiredValue()));
    public static final org.openapitools.model.Expression EXPRESSION_1_DTO = new BinaryExpression()
            .type(ExpressionType.BINARY)
            .operator(BinaryOperator.OR)
            .left(EXPRESSION_2_DTO)
            .right(EXPRESSION_7_DTO);
    private static final Error CLAUSE_1_ERROR_OUTPUT = new Error(CLAUSE_1_MODEL.error().message(), CLAUSE_1_MODEL.error().code());
    public static final ClauseOutput CLAUSE_1_OUTPUT = new ClauseOutput(CLAUSE_1_ENTITY.name(), EXPRESSION_1_DTO, CLAUSE_1_ERROR_OUTPUT, CLAUSE_1_MODEL.uuid(), mapStatus(CLAUSE_1_MODEL.status()), CLAUSE_1_MODEL.createdBy(), CLAUSE_1_MODEL.createdTime().toInstant().atOffset(ZoneOffset.UTC));
    public static final ClauseInput CLAUSE_1_INPUT = new ClauseInput(CLAUSE_1_ENTITY.name(), EXPRESSION_1_DTO, CLAUSE_1_MODEL.error().message());

    public static String EXPRESSION_1_DSL = "(INDIKATION = C10BA03) eller (INDIKATION i C10BA02, C10BA05) og (AGE >= 13)";


    // Note: This clause(CLAUSE_1_DSL) matches: clause_1_*

    public static final DslInput CLAUSE_1_DSL_INPUT = new DslInput(CLAUSE_1_ENTITY.name(), CLAUSE_1_ENTITY.errorMessage(), EXPRESSION_1_DSL);
    public static final DslOutput CLAUSE_1_DSL_OUTPUT = new DslOutput(CLAUSE_1_ENTITY.name(), CLAUSE_1_ERROR_OUTPUT, CLAUSE_1_DSL_INPUT.getDsl(), CLAUSE_1_MODEL.uuid(), CLAUSE_1_OUTPUT.getStatus(), CLAUSE_1_MODEL.createdBy(), CLAUSE_1_OUTPUT.getCreatedTime());

    private static dk.kvalitetsit.itukt.common.model.BinaryExpression EXPRESSION_7_MODEL() {
        return new dk.kvalitetsit.itukt.common.model.BinaryExpression(
                EXPRESSION_5_MODEL,
                dk.kvalitetsit.itukt.common.model.BinaryExpression.Operator.AND,
                EXPRESSION_6_MODEL
        );
    }

    private static ClauseStatus mapStatus(Clause.Status status) {
        return ClauseStatus.fromValue(status.name());
    }
}
