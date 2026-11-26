package com.drdo.game.coordinnates;

import org.springframework.stereotype.Component;

@Component
public class Mapper {

    public MetDataEntity toEntity(ReqDto r) {
        double lat = DmsParser.parse(r.latitude(), DmsParser.Axis.LAT);
        double lon = DmsParser.parse(r.longitude(), DmsParser.Axis.LON);

        MetDataEntity e = new MetDataEntity();
        e.setGameId(r.gameId());
        e.setPlatformId(r.platformId());
        e.setForceId(r.forceId());
        e.setObservedAt(r.observedAt());
        e.setLocation(CoordinateUtil.toPoint(lat, lon));
        e.setRadiusM(r.radiusM());
        e.setAltitudeM(r.altitudeM());
        e.setWindSpeedMps(r.windSpeedMps());
        e.setWindDirectionDeg(r.windDirectionDeg());
        e.setAirTemperatureC(r.airTemperatureC());
        e.setAirPressureHpa(r.airPressureHpa());

        return e;
    }
}
