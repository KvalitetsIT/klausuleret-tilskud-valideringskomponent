package dk.kvalitetsit.itukt.common.model;

public record PrescriptionValidationError(
        String drugName,
        Clause.Name clauseName,
        Clause.Error clauseError,
        ValidationError content) {
}
