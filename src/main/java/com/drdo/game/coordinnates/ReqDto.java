package com.drdo.game.coordinnates;


import jakarta.validation.constraints.*;

import java.time.Instant;

public record ReqDto(
        @NotNull Long gameId,
        @NotNull Long platformId,
        @NotNull Long forceId,

        @NotNull Instant observedAt,

        @NotBlank @Size(max = 40) String latitude,
        @NotBlank @Size(max = 40) String longitude,

        @PositiveOrZero Double radiusM,
        Double altitudeM,

        @PositiveOrZero Double windSpeedMps,
        @DecimalMin("0.0") @DecimalMax(value = "360.0", inclusive = false) Double windDirectionDeg,
        @DecimalMin("-100.0") @DecimalMax("100.0") Double airTemperatureC,
        @DecimalMin("300.0") @DecimalMax("1100.0") Double airPressureHpa
        ) {
}
