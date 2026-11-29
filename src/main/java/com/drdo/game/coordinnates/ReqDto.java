package com.drdo.game.coordinnates;


import jakarta.validation.constraints.*;

import java.time.LocalDate;
import java.time.LocalTime;

public record ReqDto(
        Integer id,
        @NotNull Integer gameId,
        @NotNull Integer platformId,
        @NotNull Integer forceId,

        @NotNull LocalDate date,
        @NotNull LocalTime time,

        @NotNull @DecimalMin("-90") @DecimalMax("90") Double latitude,
        @NotNull @DecimalMin("-180") @DecimalMax("180") Double longitude,

        @NotNull @PositiveOrZero Double radiusM,
        @NotNull Double altitudeM,

        @NotNull @PositiveOrZero Double windSpeedMps,
        @NotNull @DecimalMin("0.0") @DecimalMax(value = "359.999", inclusive = false) Double windDirectionDeg,
        @NotNull @DecimalMin("-100.0") @DecimalMax("100.0") Double airTemperatureC,
        @NotNull @DecimalMin("300.0") @DecimalMax("1100.0") Double airPressureHpa
        ) {
}
