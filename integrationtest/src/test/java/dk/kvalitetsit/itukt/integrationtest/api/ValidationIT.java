package dk.kvalitetsit.itukt.integrationtest.api;

import dk.kvalitetsit.itukt.common.model.*;
import dk.kvalitetsit.itukt.common.model.BinaryExpression;
import dk.kvalitetsit.itukt.common.model.Indication;
import dk.kvalitetsit.itukt.common.model.Operator;
import dk.kvalitetsit.itukt.integrationtest.BaseTest;
import dk.kvalitetsit.itukt.integrationtest.repository.stamdata.*;
import dk.kvalitetsit.itukt.integrationtest.repository.stamdata.entity.Pakning;
import dk.kvalitetsit.itukt.management.repository.ClauseRepositoryImpl;
import dk.kvalitetsit.itukt.management.repository.ExpressionRepositoryImpl;
import dk.kvalitetsit.itukt.management.repository.entity.ClauseEntityInput;
import dk.kvalitetsit.itukt.management.repository.entity.ExpressionEntity;
import dk.kvalitetsit.itukt.validation.stamdata.repository.entity.DepartmentEntity;
import dk.kvalitetsit.itukt.validation.stamdata.repository.entity.DrugClauseView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openapitools.client.api.ValidationApi;
import org.openapitools.client.model.*;
import org.openapitools.client.model.Clause;
import org.openapitools.client.model.ValidationError;
import org.openapitools.client.model.ValidationFailed;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Date;
import java.util.List;

import static dk.kvalitetsit.itukt.common.model.BinaryExpression.Operator.AND;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

public class ValidationIT extends BaseTest {

    private static final DrugClauseView.Laegemiddel DRUG = new DrugClauseView.Laegemiddel(1234L, "TestDrug");
    private static final String CLAUSE_NAME = "TEST";
    private static final String CLAUSE_TEXT = "Test clause";
    private static final String CLAUSE_ERROR_MESSAGE = "message";
    private static final String ELEMENT_PATH = "path";
    private static int CLAUSE_ERROR_CODE;

    private static final int VALID_AGE = 51;
    private static final Indication VALID_INDICATION = new Indication(313, "Valid indication");
    private static final Indication INVALID_INDICATION = new Indication(390, "Invalid indication");
    private static final String VALID_DEPARTMENT_SOR = "1111";
    private static final String INVALID_DEPARTMENT_SOR = "2222";
    private static final String VALID_DEPARTMENT_SPECIALITY = "infektionsmedicin";
    private static final String VALID_DOCTOR_SPECIALITY = "ortopædkirurg";
    private static final Medication.ATC VALID_ATC = new Medication.ATC("ATC123", "Valid ATC");
    private static final Medication.Form VALID_FORM = new Medication.Form("FORM123", "Valid form");
    private static final Medication.Route VALID_ROUTE = new Medication.Route("R0", "Valid route");
    private static final Date IN_THE_PAST = Date.from(Instant.now().minusSeconds(1));
    private static final Date IN_THE_FUTURE = Date.from(Instant.now().plusSeconds(1000));
    private static final ValidationApi validationApi = new ValidationApi(client);
    private static final ClauseRepositoryImpl clauseRepository = new ClauseRepositoryImpl(appDatabase.getDatasource(), new ExpressionRepositoryImpl(appDatabase.getDatasource()));

    private static void setupClauses() {
        var ageAndIndication = new ExpressionEntity.BinaryExpressionEntity(
                new ExpressionEntity.NumberConditionEntity(Field.AGE, Operator.GREATER_THAN, 50),
                AND,
                new ExpressionEntity.StringConditionEntity(Field.INDICATION, VALID_INDICATION.code() + ""));

        var departmentSpecialityRequirement = new ExpressionEntity.StringConditionEntity(Field.DEPARTMENT_SPECIALITY, VALID_DEPARTMENT_SPECIALITY);

        var existingDrugMedication = new ExpressionEntity.ExistingDrugMedicationConditionEntity(1L, VALID_ATC.code(), VALID_FORM.code(), VALID_ROUTE.code());
        var orExpression = new ExpressionEntity.BinaryExpressionEntity(
                ageAndIndication,
                BinaryExpression.Operator.OR,
                existingDrugMedication
        );

        var createdByExpression = new ExpressionEntity.StringConditionEntity(Field.DOCTOR_SPECIALITY, VALID_DOCTOR_SPECIALITY);
        ExpressionEntity.BinaryExpressionEntity specialityConditions = new ExpressionEntity.BinaryExpressionEntity(2L, createdByExpression, AND, departmentSpecialityRequirement);
        var expression = new ExpressionEntity.BinaryExpressionEntity(orExpression, AND, specialityConditions);
        var clauseInput = new ClauseEntityInput(CLAUSE_NAME, expression, CLAUSE_ERROR_MESSAGE, dk.kvalitetsit.itukt.common.model.Clause.Status.ACTIVE, "tester", null, null);

        var clause = clauseRepository.create(clauseInput);
        CLAUSE_ERROR_CODE = clause.errorCode();
    }

    private static void setupStamdata() {
        var stamdataDatasource = stamDatabase.getDatasource();
        var laegemiddelRepository = new LaegemiddelRepository(stamdataDatasource);
        var pakningRepository = new PakningRepository(stamdataDatasource);
        var klausuleringRepository = new KlausuleringRepository(stamdataDatasource);
        var sorEntityRepository = new SorEntityRepository(stamdataDatasource);

        var pakning = new Pakning(DRUG.DrugId(), CLAUSE_NAME, 1L);
        var klausulering = new DrugClauseView.Klausulering(CLAUSE_NAME, CLAUSE_TEXT);
        laegemiddelRepository.insert(DRUG, IN_THE_PAST, IN_THE_FUTURE);
        pakningRepository.insert(pakning, IN_THE_PAST, IN_THE_FUTURE);
        klausuleringRepository.insert(klausulering, IN_THE_PAST, IN_THE_FUTURE);
        var sorEntity1 = new DepartmentEntity(VALID_DEPARTMENT_SOR, null, VALID_DEPARTMENT_SPECIALITY, null, null, null, null, null, null, null);
        var sorEntity2 = new DepartmentEntity(INVALID_DEPARTMENT_SOR, null, null, null, null, null, "some other speciality", null, null, null);
        sorEntityRepository.insert(sorEntity1, IN_THE_PAST, IN_THE_FUTURE, IN_THE_PAST, IN_THE_FUTURE);
        sorEntityRepository.insert(sorEntity2, IN_THE_PAST, IN_THE_FUTURE, IN_THE_PAST, IN_THE_FUTURE);
    }

    private static void setupStamdataWithIndication() {
        var indicationRepository = new IndikationRepository(stamDatabase.getDatasource());
        indicationRepository.insert(VALID_INDICATION, IN_THE_PAST, IN_THE_FUTURE);
    }

    private static void setupStamdataWithAtc() {
        var atcRepository = new ATCRepository(stamDatabase.getDatasource());
        atcRepository.insert(VALID_ATC, IN_THE_PAST, IN_THE_FUTURE);
    }

    private static void setupStamdataWithForm() {
        var formRepository = new FormbetegnelseRepository(stamDatabase.getDatasource());
        formRepository.insert(VALID_FORM, IN_THE_PAST, IN_THE_FUTURE);
    }

    private static void setupStamdataWithRoute() {
        var routeRepository = new AdministrationsvejRepository(stamDatabase.getDatasource());
        routeRepository.insert(VALID_ROUTE, IN_THE_PAST, IN_THE_FUTURE);
    }

    @BeforeEach
    void setUp() {
        setupStamdata();
        setupStamdataWithIndication();
        setupStamdataWithAtc();
        setupStamdataWithForm();
        setupStamdataWithRoute();
        setupClauses();
        restartService();
    }

    @Test
    void validation20250801ValidatePost_WithoutExistingDrugMedicationWithInputThatMatchesClauseAndValidatesAgeAndIndication_ReturnsSuccess() {
        var request = createValidationRequest(VALID_AGE, VALID_INDICATION, null, VALID_DOCTOR_SPECIALITY, VALID_DEPARTMENT_SOR);

        var response = validationApi.validation20250801ValidatePost(request);

        assertInstanceOf(ValidationSuccess.class, response);
    }

    @Test
    void validation20250801ValidatePost_WithoutExistingDrugMedicationWhenItIsRequired_ReturnsValidationNotPossible() {
        int age = 20;  // Hardcoded clause in cache requires age > 50 or existing drug medication
        var request = createValidationRequest(age, VALID_INDICATION, null, VALID_DOCTOR_SPECIALITY, VALID_DEPARTMENT_SOR);

        var response = validationApi.validation20250801ValidatePost(request);

        var validationNotPossible = assertInstanceOf(ValidationNotPossible.class, response,
                "Validation should not be possible when existing drug medication is required but not provided");
        assertEquals(ValidationNotPossible.ReasonEnum.EXISTING_DRUG_MEDICATIONS_REQUIRED, validationNotPossible.getReason(),
                "Reason should be that existing drug medications are required");
    }

    @Test
    void validation20250801ValidatePost_WithInputThatMatchesClauseAndValidatesExistingDrugMedication_ReturnsSuccess() {
        int age = 1;  // Hardcoded clause in cache requires age > 50
        var existingDrugMedication = new ExistingDrugMedicationInput()
                .drugIdentifier(0L)
                .atcCode(VALID_ATC.code())
                .formCode(VALID_FORM.code())
                .routeOfAdministrationCode(VALID_ROUTE.code());
        var request = createValidationRequest(age, VALID_INDICATION, List.of(existingDrugMedication), VALID_DOCTOR_SPECIALITY, VALID_DEPARTMENT_SOR);

        var response = validationApi.validation20250801ValidatePost(request);

        assertInstanceOf(ValidationSuccess.class, response);
    }

    @Test
    void validation20250801ValidatePost_WithInputThatMatchesClauseAndFailsValidation_ReturnsValidationError() {
        int age = 50;  // Hardcoded clause in cache requires age > 50
        var request = createValidationRequest(age, VALID_INDICATION, List.of(), VALID_DOCTOR_SPECIALITY, VALID_DEPARTMENT_SOR);
        var response = validationApi.validation20250801ValidatePost(request);
        assertValidationError(response,
                "Alder skal være større end '50' eller tidligere medicinsk behandling med følgende påkrævet: ATC = '%s' (%s), Form = '%s' (%s), Administrationsvej = '%s' (%s)"
                        .formatted(VALID_ATC.text(), VALID_ATC.code(), VALID_FORM.text(), VALID_FORM.code(), VALID_ROUTE.text(), VALID_ROUTE.code()));
    }

    @Test
    void validation20250801ValidatePost_WithInputThatMatchesClauseAndFailsIndicationValidation_ReturnsValidationError() {
        var request = createValidationRequest(VALID_AGE, INVALID_INDICATION, List.of(), VALID_DOCTOR_SPECIALITY, VALID_DEPARTMENT_SOR);
        var response = validationApi.validation20250801ValidatePost(request);
        assertValidationError(response,
                "Indikation påkrævet: '%s' eller tidligere medicinsk behandling med følgende påkrævet: ATC = '%s' (%s), Form = '%s' (%s), Administrationsvej = '%s' (%s)"
                        .formatted(VALID_INDICATION.text(), VALID_ATC.text(), VALID_ATC.code(), VALID_FORM.text(), VALID_FORM.code(), VALID_ROUTE.text(), VALID_ROUTE.code()));
    }

    @Test
    void validation20250801ValidatePost_WithInputThatMatchesClauseAndFailsDoctorSpecialityValidation_ReturnsValidationError() {
        var request = createValidationRequest(VALID_AGE, VALID_INDICATION, List.of(), "invalid speciale", VALID_DEPARTMENT_SOR);
        var response = validationApi.validation20250801ValidatePost(request);
        assertValidationError(response, "Lægespeciale påkrævet: '" + VALID_DOCTOR_SPECIALITY + "'");
    }

    @Test
    void validation20250801ValidatePost_WithInputThatMatchesClauseAndValidatesReportedByValidation_ReturnsSuccess() {
        var request = createValidationRequest(VALID_AGE, VALID_INDICATION, List.of(), "invalid speciale", VALID_DOCTOR_SPECIALITY, VALID_DEPARTMENT_SOR);
        var response = validationApi.validation20250801ValidatePost(request);
        assertInstanceOf(ValidationSuccess.class, response);
    }

    @Test
    void validation20250801ValidatePost_WithInputThatFailsValidationButErrorCodeSkipped_ReturnsSuccess() {
        int age = 20;  // Hardcoded clauses in cache requires age > 50 or existing drug medication
        var request = createValidationRequest(age, INVALID_INDICATION, List.of(), VALID_DOCTOR_SPECIALITY, VALID_DEPARTMENT_SOR)
                .addSkipValidationsItem(10800); // Hardcoded error code in clause cache

        var successfulResponse = validationApi.validation20250801ValidatePost(request);

        assertInstanceOf(ValidationSuccess.class, successfulResponse, "Validation should succeed when error code is skipped");
    }

    @Test
    void validation20250801ValidatePost_WithoutRequiredExistingDrugMedicationButErrorCodeSkipped_ReturnsSuccess() {
        int age = 20;  // Hardcoded clauses in cache requires age > 50 or existing drug medication
        var request = createValidationRequest(age, VALID_INDICATION, null, VALID_DOCTOR_SPECIALITY, VALID_DEPARTMENT_SOR)
                .addSkipValidationsItem(10800); // Hardcoded error code in clause cache

        var successfulResponse = validationApi.validation20250801ValidatePost(request);

        assertInstanceOf(ValidationSuccess.class, successfulResponse, "Validation should succeed when error code is skipped");
    }

    @Test
    void validation20250801ValidatePost_WithInputThatMatchesClauseAndFailsDepartmentSpecialityValidation_ReturnsValidationError() {
        var request = createValidationRequest(VALID_AGE, VALID_INDICATION, List.of(), VALID_DOCTOR_SPECIALITY, INVALID_DEPARTMENT_SOR);
        var response = validationApi.validation20250801ValidatePost(request);
        assertValidationError(response, "Afdelingens speciale påkrævet: '" + VALID_DEPARTMENT_SPECIALITY + "'");
    }

    private static void assertValidationError(ValidationResponse response, String expectedErrorMessage) {
        String extendedErrorMessage = "Opfyldelse af tilskudsklausulen for '%s' kan ikke bekræftes. %s. Fejlkode: %d. Klausulkode: %s"
                .formatted(DRUG.DrugName(), expectedErrorMessage, CLAUSE_ERROR_CODE, CLAUSE_NAME);
        var failedResponse = assertInstanceOf(ValidationFailed.class, response);
        assertEquals(1, failedResponse.getValidationErrors().size());
        var validationError = failedResponse.getValidationErrors().getFirst();
        ValidationError expectedValidationError = new ValidationError()
                .elementPath(ELEMENT_PATH)
                .message(extendedErrorMessage)
                .code(10800)
                .clause(new Clause()
                        .code(CLAUSE_NAME)
                        .text(CLAUSE_TEXT)
                        .message(CLAUSE_ERROR_MESSAGE));
        assertEquals(expectedValidationError, validationError);
    }

    private ValidationRequest createValidationRequest(int age, Indication indication, List<ExistingDrugMedicationInput> existingDrugMedication, String doctorSpeciality, String departmentSorId) {
        return createValidationRequest(age, indication, existingDrugMedication, doctorSpeciality, "", departmentSorId);
    }

    private ValidationRequest createValidationRequest(int age, Indication indication, List<ExistingDrugMedicationInput> existingDrugMedication, String doctorSpeciality, String reportedByDoctorSpeciality, String departmentSorId) {
        Validate validate = createValidateElement(indication, doctorSpeciality, reportedByDoctorSpeciality, departmentSorId);
        return new ValidationRequest()
                .age(age)
                .personIdentifier("1234567890")
                .addValidateItem(validate)
                .existingDrugMedications(existingDrugMedication);
    }

    private Validate createValidateElement(Indication indication, String doctorSpeciality, String reportedByDoctorSpeciality, String departmentSorId) {
        NewDrugMedication newDrugMedication = createNewDrugMedication(indication, doctorSpeciality, reportedByDoctorSpeciality, departmentSorId);
        return new Validate()
                .action(Validate.ActionEnum.CREATE_DRUG_MEDICATION)
                .elementPath(ELEMENT_PATH)
                .newDrugMedication(newDrugMedication);
    }

    private NewDrugMedication createNewDrugMedication(Indication indication, String doctorSpeciality, String reportedByDoctorSpeciality, String departmentSorId) {
        return new NewDrugMedication()
                .drugIdentifier(DRUG.DrugId())
                .indicationCode(indication.code() + "")
                .createdBy(createActor(doctorSpeciality, departmentSorId))
                .reportedBy(createActor(reportedByDoctorSpeciality, departmentSorId))
                .createdDateTime(OffsetDateTime.now());
    }

    private static Actor createActor(String speciality, String departmentSorId) {
        return new Actor()
                .identifier("actor1")
                .specialityCodes(List.of(speciality))
                .departmentIdentifier(
                        new DepartmentIdentifier().code(departmentSorId)
                                .type(DepartmentIdentifier.TypeEnum.SOR)
                );
    }
}