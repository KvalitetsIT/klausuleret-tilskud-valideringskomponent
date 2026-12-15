package dk.kvalitetsit.itukt.validation.service.mapping.error;

public interface ErrorMessageAssembler<T> {
    /**
     * Assembles a validation error to a human-readable string.
     */
    String assemble(T error);
}
