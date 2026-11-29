package com.drdo.game.coordinnates;

import jakarta.persistence.criteria.CriteriaBuilder;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

public record MetDataResp(
        Integer id,
        Integer gameId,
        Integer platformId,
        Integer forceId,
        LocalDate date,
        LocalTime time,
        double latitude,
        double longitude,
        Double radiusM,
        Double altitudeM,
        Double windSpeedMps,
        Double windDirectionDeg,
        Double airTemperatureC,
        Double airPressureHpa
) {
}
