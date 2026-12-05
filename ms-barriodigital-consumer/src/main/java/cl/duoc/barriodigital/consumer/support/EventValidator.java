package cl.duoc.barriodigital.consumer.support;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.stream.Collectors;

/** Valida el contenido recibido ANTES de procesarlo (Bean Validation sobre los DTO). */
@Component
@RequiredArgsConstructor
public class EventValidator {

    private final Validator validator;

    public <T> void validate(T evento) {
        if (evento == null) {
            throw new EventValidationException("el mensaje no tiene contenido (valor nulo)");
        }
        Set<ConstraintViolation<T>> violaciones = validator.validate(evento);
        if (!violaciones.isEmpty()) {
            throw new EventValidationException(violaciones.stream()
                    .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                    .sorted()
                    .collect(Collectors.joining("; ")));
        }
    }
}
