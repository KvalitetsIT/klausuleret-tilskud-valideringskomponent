package dk.kvalitetsit.itukt.integrationtest.api;

import dk.kvalitetsit.itukt.common.model.DoctorSpeciality;
import dk.kvalitetsit.itukt.common.model.Indication;
import dk.kvalitetsit.itukt.common.model.Medication;
import dk.kvalitetsit.itukt.common.repository.SkippedValidationRepository;
import dk.kvalitetsit.itukt.common.repository.entity.SkippedValidationEntity;
import dk.kvalitetsit.itukt.integrationtest.BaseTest;
import dk.kvalitetsit.itukt.integrationtest.MockFactory;
import dk.kvalitetsit.itukt.integrationtest.repository.stamdata.*;
import dk.kvalitetsit.itukt.integrationtest.repository.stamdata.entity.Pakning;
import dk.kvalitetsit.itukt.management.boundary.ExpressionType;
import dk.kvalitetsit.itukt.management.repository.ClauseRepository;
import dk.kvalitetsit.itukt.management.repository.ClauseRepositoryImpl;
import dk.kvalitetsit.itukt.management.repository.ExpressionRepositoryImpl;
import dk.kvalitetsit.itukt.validation.repository.SkippedValidationRepositoryImpl;
import dk.kvalitetsit.itukt.validation.stamdata.repository.entity.DepartmentEntity;
import dk.kvalitetsit.itukt.validation.stamdata.repository.entity.DrugClauseView;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.openapitools.client.api.ManagementApi;
import org.openapitools.client.model.*;
import org.openapitools.client.model.Error;
import org.springframework.core.io.Resource;
import org.springframework.web.client.HttpClientErrorException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;

import static dk.kvalitetsit.itukt.integrationtest.MockFactory.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;

class ManagementIT extends BaseTest {
    private static final ManagementApi api = new ManagementApi(client);

    private static final ClauseRepository clauseRepository = new ClauseRepositoryImpl(appDatabase.getDatasource(), new ExpressionRepositoryImpl(appDatabase.getDatasource()));
    private static final SkippedValidationRepository skippedValidationRepository = new SkippedValidationRepositoryImpl(appDatabase.getDatasource());
    private static final Date IN_THE_PAST = Date.from(Instant.now().minusSeconds(1));
    private static final Date IN_THE_FUTURE = Date.from(Instant.now().plusSeconds(1000));

    @Test
    void testGetClauseHistory_ForNonDraft() {
        var expression = new AgeCondition().type("AgeCondition").operator(Operator.EQUAL).value(20);
        var draftClause = api.management20250801ClausesPost(new ClauseInput().name("blaaaaah").error("error1").expression(expression), true);
        var clause1 = api.management20250801ClausesDraftsIdStatusPut(
                draftClause.getUuid(),
                new DraftClauseStatusInput().status(DraftClauseStatusInput.StatusEnum.ACTIVE).resetSkippedValidations(false));
        var clause2 = api.management20250801ClausesNameStatusPut(
                draftClause.getName(),
                new ClauseStatusInput().status(ClauseStatusInput.StatusEnum.INACTIVE));
        var clause3 = api.management20250801ClausesNameStatusPut(
                draftClause.getName(),
                new ClauseStatusInput().status(ClauseStatusInput.StatusEnum.ACTIVE));

        List<DslOutput> clauses = api.management20250801ClausesDslIdHistoryGet(clause3.getUuid());

        assertEquals(3, clauses.size());
        assertEquals(clause3, clauses.get(0));
        assertEquals(clause2, clauses.get(1));
        assertEquals(clause1, clauses.get(2));
    }

    @Test
    void testGetClauseHistory_ForDraft() {
        var input = new DslInput().name("blaaaaah").dsl("ALDER = 1").error("error1");
        var draft1 = api.management20250801ClausesDslPost(input, true);
        var draft2 = api.management20250801ClausesDraftsNamePut(
                input.getName(),
                new DslUpdateInput().dsl("ALDER = 2").error("error2"),
                true);
        var draft3 = api.management20250801ClausesDraftsNamePut(
                input.getName(),
                new DslUpdateInput().dsl("ALDER = 3").error("error3"),
                true);
        var draft4 = api.management20250801ClausesDraftsNamePut(
                input.getName(),
                new DslUpdateInput().dsl("ALDER = 4").error("error4"),
                true);

        List<DslOutput> clauses = api.management20250801ClausesDslIdHistoryGet(draft4.getUuid());

        assertEquals(4, clauses.size());
        assertEquals(draft4, clauses.get(0));
        assertEquals(draft3, clauses.get(1));
        assertEquals(draft2, clauses.get(2));
        assertEquals(draft1, clauses.get(3));
    }

    @Test
    void testGetHistoryReturnsEmptyListIfClauseDoesNotExist() {
        var history = api.management20250801ClausesDslIdHistoryGet(UUID.randomUUID());

        assertTrue(history.isEmpty(), "Expected history to be empty for a non-existent clause");
    }

    @Test
    void testPostAndGetClauseDsl() {
        api.management20250801ClausesDslPost(CLAUSE_1_DSL_INPUT, true);
        var clauses = api.management20250801ClausesGet(ClauseStatus.DRAFT);

        assertEquals(1, clauses.size());
        assertNotNull(clauses.getFirst().getCreatedTime());
        assertThat(clauses.getFirst())
                .usingRecursiveComparison()
                .ignoringFields("uuid", "createdTime", "error.code")
                .isEqualTo(CLAUSE_1_OUTPUT);
    }

    @Test
    void postClause_WithUnknownValues_ThrowsExceptionOnlyWhenNotSkippingValidation() {
        String dsl = """
                EKSISTERENDE_LÆGEMIDDEL = {FORM = "NOT_KNOWN", ATC = "NOT_KNOWN", ROUTE = "NOT_KNOWN"} eller
                AFDELINGSSPECIALE = "NOT_KNOWN" eller
                INDIKATION = "NOT_KNOWN" eller
                LÆGESPECIALE = "NOT_KNOWN"
                """;
        var input = new DslInput()
                .name("test")
                .dsl(dsl)
                .error("error");

        var e = assertThrows(HttpClientErrorException.BadRequest.class, () -> api.management20250801ClausesDslPost(input, false));
        assertTrue(e.getMessage().contains("Ukendt form 'NOT_KNOWN'"));
        assertTrue(e.getMessage().contains("Ukendt atc 'NOT_KNOWN'"));
        assertTrue(e.getMessage().contains("Ukendt route 'NOT_KNOWN'"));
        assertTrue(e.getMessage().contains("Ukendt afdelingsspeciale 'NOT_KNOWN'"));
        assertTrue(e.getMessage().contains("Ukendt indikation 'NOT_KNOWN'"));
        assertTrue(e.getMessage().contains("Ukendt lægespeciale 'NOT_KNOWN'"));
        assertDoesNotThrow(() -> api.management20250801ClausesDslPost(input, true));
    }

    @Test
    void postClause_WithKnownValues_Succeeds() {
        setupStamdataWithFormCode("TEST", "TEST");
        setupStamdataWithATCCode("TEST", "TEST");
        setupStamdataWithRouteCode("R0", "R0");
        setupStamdataWithDepartmentSpeciality("TEST");
        setupStamdataWithIndicationCode(5, "TEST");
        setupStamdataWithDoctorSpecialities("TEST", "", "");
        restartService();
        String dsl = """
                EKSISTERENDE_LÆGEMIDDEL = {FORM = "TEST", ATC = "TEST", ROUTE = "R0"} eller
                AFDELINGSSPECIALE = "TEST" eller
                INDIKATION = "5" eller
                LÆGESPECIALE = "TEST"
                """;
        var input = new DslInput()
                .name("test")
                .dsl(dsl)
                .error("error");
        assertDoesNotThrow(() -> api.management20250801ClausesDslPost(input, false));
    }

    @Test
    void updateClause_WithUnknownDepartmentSpeciality_ThrowsExceptionOnlyWhenNotSkippingValidation() {
        var input = new DslInput()
                .name("test")
                .dsl("ALDER = 5")
                .error("error");
        api.management20250801ClausesDslPost(input, true);
        var updateInput = new DslUpdateInput()
                .dsl("AFDELINGSSPECIALE = \"not_known\"")
                .error("error");

        assertThrows(HttpClientErrorException.BadRequest.class,
                () -> api.management20250801ClausesDraftsNamePut(input.getName(), updateInput, false));
        assertDoesNotThrow(() -> api.management20250801ClausesDraftsNamePut(input.getName(), updateInput, true));
    }

    @Test
    void testPostAndGetClause() {
        api.management20250801ClausesPost(CLAUSE_1_INPUT, true);
        var clauses = api.management20250801ClausesGet(ClauseStatus.DRAFT);

        assertEquals(1, clauses.size());
        var clause = clauses.getFirst();

        assertNotNull(clause.getCreatedTime());
        assertThat(clause)
                .usingRecursiveComparison()
                .ignoringFields("uuid", "createdTime", "error.code")
                .isEqualTo(CLAUSE_1_OUTPUT);
    }

    @Test
    void testDslPostGetCsv() throws IOException {
        var input = new DslInput().name("TEST").dsl("ALDER = 1").error("error");
        api.management20250801ClausesDslPost(input, true);

        Resource csv = api.management20250801ClausesDslCsvGet(ClauseStatus.DRAFT);

        assertTrue(csv.exists());
        String content = csv.getContentAsString(StandardCharsets.UTF_8);
        assertTrue(content.startsWith("\uFEFF"), "CSV should start with UTF-8 BOM");
        String[] lines = content.substring(1).split("\n");
        assertEquals(2, lines.length);
        assertEquals("name;status;dsl;error;createdBy;createdTime", lines[0]);
        assertTrue(lines[1].contains("TEST;DRAFT;ALDER = 1;error;" + USER_ID));
    }

    @Test
    void testDslPostPutAndGet() {
        var input = new DslInput().name("TEST").dsl("ALDER = 1").error("error");
        api.management20250801ClausesDslPost(input, true);
        var updateInput = new DslUpdateInput().dsl("ALDER = 55").error("updated error");
        var updateOutput = api.management20250801ClausesDraftsNamePut(input.getName(), updateInput, true);
        var drafts = api.management20250801ClausesDslGet(ClauseStatus.DRAFT);

        var expected = new DslOutput()
                .name(input.getName())
                .dsl(updateInput.getDsl())
                .error(new Error().message(updateInput.getError()))
                .status(ClauseStatus.DRAFT)
                .createdBy(USER_ID);
        assertThat(updateOutput)
                .usingRecursiveComparison()
                .ignoringFields("uuid", "createdTime", "error.code")
                .isEqualTo(expected);
        assertEquals(1, drafts.size());
        assertEquals(updateOutput, drafts.getFirst());
    }

    @Test
    void testDraftAndApproveExistingClause() {
        var postInput1 = CLAUSE_1_INPUT;
        var postInput2 = postInput1.error("updated error");

        var clause = api.management20250801ClausesPost(postInput1, true);
        api.management20250801ClausesDraftsIdStatusPut(clause.getUuid(), new DraftClauseStatusInput().status(DraftClauseStatusInput.StatusEnum.ACTIVE).resetSkippedValidations(false));
        var updatedClause = api.management20250801ClausesPost(postInput2, true);
        api.management20250801ClausesDraftsIdStatusPut(updatedClause.getUuid(), new DraftClauseStatusInput().status(DraftClauseStatusInput.StatusEnum.ACTIVE).resetSkippedValidations(false));
        var drafts = api.management20250801ClausesGet(ClauseStatus.DRAFT);
        var activeClauses = api.management20250801ClausesGet(ClauseStatus.ACTIVE);

        assertTrue(drafts.isEmpty());
        assertEquals(1, activeClauses.size());
        assertThat(activeClauses.getFirst())
                .usingRecursiveComparison()
                .ignoringFields("uuid", "status", "createdTime")
                .isEqualTo(updatedClause);
    }

    @Test
    void testInactivateAndActivate() {
        var clause = api.management20250801ClausesDslPost(CLAUSE_1_DSL_INPUT, true);
        api.management20250801ClausesDraftsIdStatusPut(clause.getUuid(), new DraftClauseStatusInput().status(DraftClauseStatusInput.StatusEnum.ACTIVE).resetSkippedValidations(false));
        var inactiveClause = api.management20250801ClausesNameStatusPut(clause.getName(), new ClauseStatusInput().status(ClauseStatusInput.StatusEnum.INACTIVE));
        var inactiveClauses = api.management20250801ClausesDslGet(ClauseStatus.INACTIVE);
        var activeClause = api.management20250801ClausesNameStatusPut(clause.getName(), new ClauseStatusInput().status(ClauseStatusInput.StatusEnum.ACTIVE));
        var activeClauses = api.management20250801ClausesDslGet(ClauseStatus.ACTIVE);

        assertThat(inactiveClause)
                .usingRecursiveComparison()
                .ignoringFields("uuid", "status", "createdTime")
                .isEqualTo(clause);
        assertEquals(ClauseStatus.INACTIVE, inactiveClause.getStatus());
        assertEquals(1, inactiveClauses.size());
        assertEquals(inactiveClause, inactiveClauses.getFirst());

        assertThat(activeClause)
                .usingRecursiveComparison()
                .ignoringFields("uuid", "status", "createdTime")
                .isEqualTo(clause);
        assertEquals(ClauseStatus.ACTIVE, activeClause.getStatus());
        assertEquals(1, activeClauses.size());
        assertEquals(activeClause, activeClauses.getFirst());
    }

    @Test
    void testPostAndGetClauseWithExistingDrugMedicationConditions() {
        var expression = MockFactory.createBinaryAndExpression(
                MockFactory.createExistingDrugMedicationCondition("atc1", "*", "adm1"),
                MockFactory.createExistingDrugMedicationCondition("atc2", "*", "adm2"));
        var clauseInput = new ClauseInput()
                .name("TEST")
                .expression(expression)
                .error("message");

        api.management20250801ClausesPost(clauseInput, true);
        var clauses = api.management20250801ClausesGet(ClauseStatus.DRAFT);

        assertEquals(1, clauses.size(), "Expected the same number of clauses as were created");
        var clause = clauses.getFirst();
        assertThat(clause)
                .usingRecursiveComparison()
                .ignoringFields("uuid", "status", "createdBy", "createdTime", "error")
                .withFailMessage("The clauses read is expected to match the clauses created")
                .isEqualTo(clauseInput);
        assertEquals(clauseInput.getError(), clause.getError().getMessage());
    }

    @Test
    void management20250801ClausesPost_whenPostingAValidClauseThenRetrieveACorrectlyInterpretedDSL() {

        var error = "blaah";

        String dsl = """
                INDIKATION = "C10BA03" eller INDIKATION i ["C10BA02", "C10BA05"] og (EKSISTERENDE_LÆGEMIDDEL = {ROUTE = "TEST"} eller ALDER >= 13 og (LÆGESPECIALE = "læge" eller LÆGESPECIALE i ["kæbekirurg", "ortopædkirurg"] og ALDER >= 18))""";

        ClauseInput clauseInput = new ClauseInput().name("CLAUSE").expression(new BinaryExpression()
                        .type(ExpressionType.BINARY)
                        .operator(BinaryOperator.OR)
                        .left(new IndicationCondition()
                                .type(ExpressionType.INDICATION)
                                .value("C10BA03")
                        )
                        .right(new BinaryExpression()
                                .type(ExpressionType.BINARY)
                                .left(new BinaryExpression()
                                        .type(ExpressionType.BINARY)
                                        .left(new IndicationCondition()
                                                .type(ExpressionType.INDICATION)
                                                .value("C10BA02")
                                        )
                                        .operator(BinaryOperator.OR)
                                        .right(new IndicationCondition()
                                                .type(ExpressionType.INDICATION)
                                                .value("C10BA05")
                                        )
                                )
                                .operator(BinaryOperator.AND)
                                .right(new BinaryExpression()
                                        .type(ExpressionType.BINARY)
                                        .left(new ExistingDrugMedicationCondition()
                                                .type(ExpressionType.EXISTING_DRUG_MEDICATION)
                                                .formCode("*")
                                                .routeOfAdministrationCode("TEST")
                                                .atcCode("*")
                                        )
                                        .operator(BinaryOperator.OR)
                                        .right(new BinaryExpression()
                                                .type(ExpressionType.BINARY)
                                                .left(new AgeCondition()
                                                        .type(ExpressionType.AGE)
                                                        .operator(Operator.GREATER_THAN_OR_EQUAL_TO)
                                                        .value(13)
                                                )
                                                .operator(BinaryOperator.AND)
                                                .right(new BinaryExpression()
                                                        .type(ExpressionType.BINARY)
                                                        .left(new DoctorSpecialityCondition()
                                                                .type(ExpressionType.DOCTOR_SPECIALITY)
                                                                .value("læge"))
                                                        .operator(BinaryOperator.OR)
                                                        .right(new BinaryExpression()
                                                                .type(ExpressionType.BINARY)
                                                                .left(new BinaryExpression()
                                                                        .type(ExpressionType.BINARY)
                                                                        .left(new DoctorSpecialityCondition()
                                                                                .type(ExpressionType.DOCTOR_SPECIALITY)
                                                                                .value("kæbekirurg"))
                                                                        .operator(BinaryOperator.OR)
                                                                        .right(new DoctorSpecialityCondition()
                                                                                .type(ExpressionType.DOCTOR_SPECIALITY)
                                                                                .value("ortopædkirurg")))
                                                                .operator(BinaryOperator.AND)
                                                                .right(new AgeCondition()
                                                                        .type(ExpressionType.AGE)
                                                                        .operator(Operator.GREATER_THAN_OR_EQUAL_TO)
                                                                        .value(18)))
                                                )
                                        )
                                )
                        ))
                .error(error);

        ClauseOutput createClauseResponse = api.management20250801ClausesPost(clauseInput, true);

        Error expectedError = new Error()
                .message(error)
                .code(createClauseResponse.getError().getCode());
        DslOutput dslOutput = new DslOutput()
                .name("CLAUSE")
                .dsl(dsl)
                .error(expectedError)
                .uuid(createClauseResponse.getUuid())
                .status(ClauseStatus.DRAFT)
                .createdBy(USER_ID)
                .createdTime(createClauseResponse.getCreatedTime());

        var getDslResponse = api.management20250801ClausesDslIdGet(createClauseResponse.getUuid());

        assertEquals(dslOutput, getDslResponse, "Expected the retrieved DSL to match the clause previously created");
    }

    @Test
    void management20250801ClausesDslPost_whenPostingAValidDSLThenRetrieveACorrectlyInterpretedClause() {
        var error = "blaah";

        String dsl = """
                INDIKATION = "C10BA03" eller INDIKATION i ["C10BA02", "C10BA05"] og (EKSISTERENDE_LÆGEMIDDEL = {FORM = "TEST"} eller ALDER >= 13 og (LÆGESPECIALE = "LÆGE" eller LÆGESPECIALE i ["KÆBEKIRURG", "ORTOPÆDKIRURG"] og ALDER >= 18))""";

        DslInput dslInput = new DslInput().name("CLAUSE").dsl(dsl).error(error);

        var createDslResponse = api.management20250801ClausesDslPost(dslInput, true);

        Error expectedError = new Error()
                .message(error)
                .code(createDslResponse.getError().getCode());
        DslOutput dslOutput = new DslOutput().dsl(dsl).error(expectedError).uuid(createDslResponse.getUuid());
        assertEquals(dslOutput.getDsl(), createDslResponse.getDsl(), "Expected the input dsl to match the dsl in the response");

        var getClauseResponse = api.management20250801ClausesIdGet(dslOutput.getUuid());

        ClauseOutput clauseOutput = new ClauseOutput().name("CLAUSE").expression(new BinaryExpression()
                        .type(ExpressionType.BINARY)
                        .left(new IndicationCondition()
                                .type(ExpressionType.INDICATION)
                                .value("C10BA03")
                        )
                        .operator(BinaryOperator.OR)
                        .right(new BinaryExpression()
                                .type(ExpressionType.BINARY)
                                .left(new BinaryExpression()
                                        .type(ExpressionType.BINARY)
                                        .left(new IndicationCondition()
                                                .type(ExpressionType.INDICATION)
                                                .value("C10BA02")
                                        )
                                        .operator(BinaryOperator.OR)
                                        .right(new IndicationCondition()
                                                .type(ExpressionType.INDICATION)
                                                .value("C10BA05")
                                        )
                                )
                                .operator(BinaryOperator.AND)
                                .right(new BinaryExpression()
                                        .type(ExpressionType.BINARY)
                                        .left(new ExistingDrugMedicationCondition()
                                                .type(ExpressionType.EXISTING_DRUG_MEDICATION)
                                                .formCode("TEST")
                                                .routeOfAdministrationCode("*")
                                                .atcCode("*")
                                        )
                                        .operator(BinaryOperator.OR)
                                        .right(new BinaryExpression()
                                                .type(ExpressionType.BINARY)
                                                .left(new AgeCondition()
                                                        .type(ExpressionType.AGE)
                                                        .operator(Operator.GREATER_THAN_OR_EQUAL_TO)
                                                        .value(13))
                                                .operator(BinaryOperator.AND)
                                                .right(new BinaryExpression()
                                                        .type(ExpressionType.BINARY)
                                                        .left(new DoctorSpecialityCondition()
                                                                .type(ExpressionType.DOCTOR_SPECIALITY)
                                                                .value("LÆGE"))
                                                        .operator(BinaryOperator.OR)
                                                        .right(new BinaryExpression()
                                                                .type(ExpressionType.BINARY)
                                                                .left(new BinaryExpression()
                                                                        .type(ExpressionType.BINARY)
                                                                        .left(new DoctorSpecialityCondition()
                                                                                .type(ExpressionType.DOCTOR_SPECIALITY)
                                                                                .value("KÆBEKIRURG"))
                                                                        .operator(BinaryOperator.OR)
                                                                        .right(new DoctorSpecialityCondition()
                                                                                .type(ExpressionType.DOCTOR_SPECIALITY)
                                                                                .value("ORTOPÆDKIRURG")))
                                                                .operator(BinaryOperator.AND)
                                                                .right(new AgeCondition()
                                                                        .type(ExpressionType.AGE)
                                                                        .operator(Operator.GREATER_THAN_OR_EQUAL_TO)
                                                                        .value(18))
                                                        ))))))
                .error(expectedError)
                .uuid(dslOutput.getUuid())
                .status(ClauseStatus.DRAFT)
                .createdBy(USER_ID)
                .createdTime(getClauseResponse.getCreatedTime());

        assertEquals(clauseOutput, getClauseResponse, "Expected the clause to match the dsl initially created");

    }

    @Test
    void testApproveAndResetSkippedValidationOfExistingClause() {
        var clauseCreated1 = api.management20250801ClausesPost(CLAUSE_1_INPUT, true);
        var draftRead1 = clauseRepository.read(clauseCreated1.getUuid()).orElseThrow();
        Assertions.assertEquals(dk.kvalitetsit.itukt.common.model.Clause.Status.DRAFT, draftRead1.status());
        UUID approvedUuid1 = api.management20250801ClausesDraftsIdStatusPut(clauseCreated1.getUuid(), new DraftClauseStatusInput().status(DraftClauseStatusInput.StatusEnum.ACTIVE).resetSkippedValidations(false)).getUuid();
        var activeClause1 = clauseRepository.read(approvedUuid1).orElseThrow();
        Assertions.assertEquals(dk.kvalitetsit.itukt.common.model.Clause.Status.ACTIVE, activeClause1.status());
        SkippedValidationEntity skippedValidation1 = new SkippedValidationEntity(activeClause1.id(), "blaah", "blaaaaah");
        skippedValidationRepository.create(List.of(skippedValidation1));
        Assertions.assertTrue(skippedValidationRepository.exists(skippedValidation1));

        var clauseCreated2 = api.management20250801ClausesPost(CLAUSE_1_INPUT, true);
        var draftRead2 = clauseRepository.read(clauseCreated2.getUuid()).orElseThrow();
        Assertions.assertEquals(dk.kvalitetsit.itukt.common.model.Clause.Status.DRAFT, draftRead2.status());
        UUID approvedUuid2 = api.management20250801ClausesDraftsIdStatusPut(clauseCreated2.getUuid(), new DraftClauseStatusInput().status(DraftClauseStatusInput.StatusEnum.ACTIVE).resetSkippedValidations(false)).getUuid();
        var activeClause2 = clauseRepository.read(approvedUuid2).orElseThrow();
        Assertions.assertEquals(dk.kvalitetsit.itukt.common.model.Clause.Status.ACTIVE, activeClause2.status());
        SkippedValidationEntity skippedValidation2 = new SkippedValidationEntity(activeClause2.id(), skippedValidation1.actorId(), skippedValidation1.personId());
        Assertions.assertTrue(skippedValidationRepository.exists(skippedValidation2), "The entry is expected to exist since the 'resetSKippedValidations' flag was set to false and therefore the entries are supposed to be copied from the original clause");

        var clauseCreated3 = api.management20250801ClausesPost(CLAUSE_1_INPUT, true);
        var draftRead3 = clauseRepository.read(clauseCreated3.getUuid()).orElseThrow();
        Assertions.assertEquals(dk.kvalitetsit.itukt.common.model.Clause.Status.DRAFT, draftRead3.status());
        UUID approvedUuid3 = api.management20250801ClausesDraftsIdStatusPut(clauseCreated3.getUuid(), new DraftClauseStatusInput().status(DraftClauseStatusInput.StatusEnum.ACTIVE).resetSkippedValidations(true)).getUuid();
        var activeClause3 = clauseRepository.read(approvedUuid3).orElseThrow();
        Assertions.assertEquals(dk.kvalitetsit.itukt.common.model.Clause.Status.ACTIVE, activeClause3.status());
        SkippedValidationEntity skippedValidation3 = new SkippedValidationEntity(activeClause3.id(), skippedValidation1.actorId(), skippedValidation1.personId());
        Assertions.assertFalse(skippedValidationRepository.exists(skippedValidation3), "The entry is not expected to exist since the 'resetSKippedValidations' flag was set to true and therefore the entries are not supposed to be copied from the original clause");

    }

    @Test
    void testDeleteClause() {
        var clauseCreated = api.management20250801ClausesPost(CLAUSE_1_INPUT, true);
        var updateInput = new DslUpdateInput().dsl("alder=0").error("updated error");
        var updatedClause = api.management20250801ClausesDraftsNamePut(clauseCreated.getName(), updateInput, true);

        api.management20250801ClausesIdDelete(updatedClause.getUuid());

        var initialClauseAfterDeletion = clauseRepository.read(clauseCreated.getUuid());
        var updatedClauseAfterDeletion = clauseRepository.read(updatedClause.getUuid());
        var draftsAfterDeletion = api.management20250801ClausesDslGet(ClauseStatus.DRAFT);

        assertTrue(initialClauseAfterDeletion.isEmpty(), "Expected the created clause to be deleted");
        assertTrue(updatedClauseAfterDeletion.isEmpty(), "Expected the updated clause to be deleted");
        assertTrue(draftsAfterDeletion.isEmpty(), "Expected no more drafts after deletion");
    }

    @Test
    void testGetDrugCount_ForClauseWithOneDrug_Returns1() {
        String clauseName = setupStamdataClauseWithOneDrug();
        restartService();

        var drugCount = api.management20250801ClausesNameDrugCountGet(clauseName);

        assertNotNull(drugCount);
        assertEquals(1, drugCount);
    }

    @Test
    void testGetDrugCount_ForClauseWithNoDrugs_Returns0() {
        var drugCount = api.management20250801ClausesNameDrugCountGet("HEST");

        assertNotNull(drugCount);
        assertEquals(0, drugCount);
    }

    @Test
    void testGetAtcCodes_ReturnsAtcCodes() {
        String atc = "TEST";
        setupStamdataWithATCCode(atc, "TEST");
        restartService();

        var atcCodes = api.management20250801MedicationAtcCodesGet();

        assertEquals(Set.of(atc), atcCodes);
    }

    @Test
    void testGetIndications_ReturnsIndications() {
        var indication = new org.openapitools.client.model.Indication()
                .code(1234L)
                .text("TEST");
        setupStamdataWithIndicationCode(indication.getCode(), indication.getText());
        restartService();

        var indications = api.management20250801IndicationsGet();

        assertEquals(Set.of(indication), indications);
    }

    @Test
    void testGetRouteCodes_ReturnsRouteCodes() {
        String route = "R1";
        setupStamdataWithRouteCode(route, "TEST");
        restartService();

        var routeCodes = api.management20250801MedicationRouteCodesGet();

        assertEquals(Set.of(route), routeCodes);
    }

    @Test
    void testGetDoctorSpecialities_ReturnsDoctorSpecialities() {
        String speciality1 = "TEST1";
        String speciality2 = "TEST2";
        String speciality3 = "TEST3";
        setupStamdataWithDoctorSpecialities(speciality1, speciality2, speciality3);
        restartService();

        var doctorSpecialities = api.management20250801DoctorSpecialitiesGet();

        assertEquals(Set.of(speciality1, speciality2, speciality3), doctorSpecialities);
    }

    @Test
    void getDepartmentSpecialities() {
        String speciality = "SPECIALITY1";
        setupStamdataWithDepartmentSpeciality(speciality);
        restartService();

        var specialities = api.management20250801DepartmentSpecialitiesGet();

        assertEquals(1, specialities.size());
        assertTrue(specialities.contains(speciality));
    }

    @Test
    void getFormCodes() {
        String formCode = "FORM1";
        setupStamdataWithFormCode(formCode, "TEST");
        restartService();

        var formCodes = api.management20250801MedicationFormCodesGet();

        assertEquals(1, formCodes.size());
        assertTrue(formCodes.contains(formCode));
    }

    private static String setupStamdataClauseWithOneDrug() {
        String clauseName = "TEST";
        var stamdataDatasource = stamDatabase.getDatasource();
        var laegemiddelRepository = new LaegemiddelRepository(stamdataDatasource);
        var pakningRepository = new PakningRepository(stamdataDatasource);
        var klausuleringRepository = new KlausuleringRepository(stamdataDatasource);

        var laegemiddel = new DrugClauseView.Laegemiddel(1L, "drug1");
        var pakning = new Pakning(laegemiddel.DrugId(), clauseName, 1L);
        var klausulering = new DrugClauseView.Klausulering(clauseName, "test");
        laegemiddelRepository.insert(laegemiddel, IN_THE_PAST, IN_THE_FUTURE);
        pakningRepository.insert(pakning, IN_THE_PAST, IN_THE_FUTURE);
        klausuleringRepository.insert(klausulering, IN_THE_PAST, IN_THE_FUTURE);
        return clauseName;
    }

    private static void setupStamdataWithDepartmentSpeciality(String speciality) {
        var sorEntityRepository = new SorEntityRepository(stamDatabase.getDatasource());
        var department = new DepartmentEntity("1", "2", speciality, "", "", "", "", "", "", "");
        sorEntityRepository.insert(department, IN_THE_PAST, IN_THE_FUTURE, IN_THE_PAST, IN_THE_FUTURE);
    }

    private static void setupStamdataWithDoctorSpecialities(String speciality1, String speciality2, String speciality3) {
        var autorisationRepository = new Autorisation3Repository(stamDatabase.getDatasource());
        var doctorSpeciality1 = new DoctorSpeciality(speciality1);
        var doctorSpeciality2 = new DoctorSpeciality(speciality2);
        var doctorSpeciality3 = new DoctorSpeciality(speciality3);
        autorisationRepository.insert(Optional.of(doctorSpeciality1), Optional.of(doctorSpeciality2), Optional.of(doctorSpeciality3), IN_THE_PAST, IN_THE_FUTURE);
    }

    private static void setupStamdataWithFormCode(String code, String text) {
        var formbetegnelseRepository = new FormbetegnelseRepository(stamDatabase.getDatasource());
        Medication.Form form = new Medication.Form(code, text);
        formbetegnelseRepository.insert(form, IN_THE_PAST, IN_THE_FUTURE);
    }

    private static void setupStamdataWithATCCode(String code, String text) {
        var atcRepository = new ATCRepository(stamDatabase.getDatasource());
        var atc = new Medication.ATC(code, text);
        atcRepository.insert(atc, IN_THE_PAST, IN_THE_FUTURE);
    }

    private static void setupStamdataWithIndicationCode(long code, String text) {
        var indicationRepository = new IndikationRepository(stamDatabase.getDatasource());
        var indication = new Indication(code, text);
        indicationRepository.insert(indication, IN_THE_PAST, IN_THE_FUTURE);
    }

    private static void setupStamdataWithRouteCode(String code, String text) {
        var administrationsvejRepository = new AdministrationsvejRepository(stamDatabase.getDatasource());
        var route = new Medication.Route(code, text);
        administrationsvejRepository.insert(route, IN_THE_PAST, IN_THE_FUTURE);
    }

}
