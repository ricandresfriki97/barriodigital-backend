package cl.duoc.barriodigital.kafkaadmin.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record CreateTopicRequest(
        @NotBlank(message = "name es obligatorio")
        @Pattern(regexp = "^[a-zA-Z0-9._-]{1,249}$", message = "name solo admite letras, numeros, '.', '_' y '-' (max 249)")
        String name,
        @NotNull(message = "partitions es obligatorio") @Min(value = 1, message = "partitions debe ser >= 1") @Max(value = 100, message = "partitions debe ser <= 100")
        Integer partitions,
        @NotNull(message = "replicationFactor es obligatorio") @Min(value = 1, message = "replicationFactor debe ser >= 1") @Max(value = 10, message = "replicationFactor debe ser <= 10")
        Integer replicationFactor,
        @Min(value = -1, message = "retentionMs debe ser >= -1 (-1 = sin limite)")
        Long retentionMs,
        @Pattern(regexp = "^(delete|compact|compact,delete|delete,compact)$", message = "cleanupPolicy debe ser delete, compact o compact,delete")
        String cleanupPolicy) {}
