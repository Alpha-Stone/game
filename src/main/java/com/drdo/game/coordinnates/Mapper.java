package com.drdo.game.coordinnates;

import org.springframework.stereotype.Component;

import java.time.*;

@Component
public class Mapper {

    private static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");

    public MetDataEntity toEntity(ReqDto r) {
//        double lat = DmsParser.parse(String.valueOf(r.latitude()), DmsParser.Axis.LAT);
//        double lon = DmsParser.parse(String.valueOf(r.longitude()), DmsParser.Axis.LON);

        MetDataEntity e = new MetDataEntity();
        e.setGameId(r.gameId());
        e.setPlatformId(r.platformId());
        e.setForceId(r.forceId());
        e.setObservedAt(observedAt(r.date(), r.time()));
        e.setLocation(CoordinateUtil.toPoint(r.latitude(), r.longitude()));
        e.setRadiusM(r.radiusM());
        e.setAltitudeM(r.altitudeM());
        e.setWindSpeedMps(r.windSpeedMps());
        e.setWindDirectionDeg(r.windDirectionDeg());
        e.setAirTemperatureC(r.airTemperatureC());
        e.setAirPressureHpa(r.airPressureHpa());

        return e;
    }

    public MetDataResp toResponse(MetDataEntity entity) {
        return new MetDataResp(
                entity.getId(),
                entity.getGameId(),
                entity.getPlatformId(),
                entity.getForceId(),
                entity.getObservedAt().atZone(ZONE).toLocalDate(),
                entity.getObservedAt().atZone(ZONE).toLocalTime(),
                entity.getLocation().getPosition().getLat(),
                entity.getLocation().getPosition().getLon(),
                entity.getRadiusM(), entity.getAltitudeM(),
                entity.getWindSpeedMps(), entity.getWindDirectionDeg(),
                entity.getAirTemperatureC(), entity.getAirPressureHpa()
                );
    }

    public void updateEntity(MetDataEntity e, ReqDto r) {
        if (!e.getGameId().equals(r.gameId())
                || !e.getPlatformId().equals(r.platformId())
                || !e.getForceId().equals(r.forceId())) {
            throw new BadRequestException(
                    "gameId, platformId and forceId cannot be changed (id " + e.getId() + ")");
        }
        e.setObservedAt(toObservedAt(r));
        e.setLocation(CoordinateUtil.toPoint(r.latitude(), r.longitude()));
        e.setRadiusM(r.radiusM());
        e.setAltitudeM(r.altitudeM());
        e.setWindSpeedMps(r.windSpeedMps());
        e.setWindDirectionDeg(r.windDirectionDeg());
        e.setAirTemperatureC(r.airTemperatureC());
        e.setAirPressureHpa(r.airPressureHpa());
    }

    private Instant observedAt(LocalDate date, LocalTime time) {
        return LocalDateTime.of(date, time)
                .atZone(ZONE)
                .toInstant();
    }
    private Instant toObservedAt(ReqDto r) {
        return LocalDateTime.of(r.date(), r.time()).atZone(ZONE).toInstant();
    }
}
