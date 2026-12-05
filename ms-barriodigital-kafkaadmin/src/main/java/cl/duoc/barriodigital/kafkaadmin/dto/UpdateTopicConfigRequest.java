package cl.duoc.barriodigital.kafkaadmin.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;

/** Configuraciones administrables (todas opcionales; debe venir al menos una). */
public record UpdateTopicConfigRequest(
        @Min(value = -1, message = "retentionMs debe ser >= -1 (-1 = sin limite)")
        Long retentionMs,
        @Pattern(regexp = "^(delete|compact|compact,delete|delete,compact)$", message = "cleanupPolicy debe ser delete, compact o compact,delete")
        String cleanupPolicy,
        @Min(value = 1, message = "minInsyncReplicas debe ser >= 1") @Max(value = 10, message = "minInsyncReplicas debe ser <= 10")
        Integer minInsyncReplicas) {}
