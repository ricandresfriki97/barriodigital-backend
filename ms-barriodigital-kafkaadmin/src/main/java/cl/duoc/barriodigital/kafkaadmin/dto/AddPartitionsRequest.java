package cl.duoc.barriodigital.kafkaadmin.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record AddPartitionsRequest(
        @NotNull(message = "totalPartitions es obligatorio") @Min(value = 1, message = "totalPartitions debe ser >= 1")
        Integer totalPartitions) {}
