package dk.kvalitetsit.itukt.common.model;

public record PrescriptionValidationError(
        String drugName,
        Clause.Name clauseName,
        ValidationError content) {
}
