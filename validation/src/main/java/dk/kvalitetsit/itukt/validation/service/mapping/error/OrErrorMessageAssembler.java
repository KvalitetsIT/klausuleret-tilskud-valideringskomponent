package dk.kvalitetsit.itukt.validation.service.mapping.error;

import dk.kvalitetsit.itukt.common.model.ValidationError;

import java.util.List;
import java.util.stream.Stream;

public class OrErrorMessageAssembler implements ErrorMessageAssembler<ValidationError.OrError> {
    private final MergingErrorMessageAssembler<ValidationError> combinedErrorMessageAssembler;

    public OrErrorMessageAssembler(MergingErrorMessageAssembler<ValidationError> combinedErrorMessageAssembler) {
        this.combinedErrorMessageAssembler = combinedErrorMessageAssembler;
    }

    @Override
    public String assemble(ValidationError.OrError error) {
        List<ValidationError> orChainedErrors = getOrChainedErrors(error);
        return orChainedErrors.isEmpty()
                ? combinedErrorMessageAssembler.assemble(error.e1()) + " eller " + combinedErrorMessageAssembler.assemble(error.e2())
                : combinedErrorMessageAssembler.merge(orChainedErrors);
    }

    private List<ValidationError> getOrChainedErrors(ValidationError.OrError error) {
        var leftChainedErrors = getOrChainedErrors(error.e1());
        var rightChainedErrors = getOrChainedErrors(error.e2());
        if (leftChainedErrors.isEmpty() || rightChainedErrors.isEmpty()) return List.of();
        return Stream.concat(leftChainedErrors.stream(), rightChainedErrors.stream()).toList();
    }

    private List<ValidationError> getOrChainedErrors(ValidationError error) {
        return switch (error) {
            case ValidationError.AndError _ -> List.of();
            case ValidationError.OrError orError -> getOrChainedErrors(orError);
            default -> List.of(error);
        };
    }
}
