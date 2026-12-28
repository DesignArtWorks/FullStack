package com.escala.authservice.dto.scheduling;

import jakarta.validation.constraints.Size;

/** {@code previewReference} vem da previa. Sem ela, a publicacao nao confere se a escala mudou. */
public record PublishCycleRequest(@Size(max = 64) String previewReference) {
}
