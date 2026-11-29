package com.drdo.game.coordinnates;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.*;
import org.geolatte.geom.G2D;
import org.geolatte.geom.Point;

import java.time.Instant;


//"""
//    curl -X POST http://localhost:8080/api/weather-observations \
//  -H "Content-Type: application/json" \
//  -d '{
//    "gameId": 101, "platformId": 7, "forceId": 3,
//    "observedAt": "2026-11-27T00:28:00+05:30",
//    "latitude": "12°58'\''15.5\"N",
//    "longitude": "77°35'\''40.2\"E",
//    "radiusM": 500, "altitudeM": 920,
//    "windSpeedMps": 6.4, "windDirectionDeg": 245,
//    "airTemperatureC": 24.5, "airPressureHpa": 913.2
//  }'
//"""


@Entity
@Table(name = "cms_acad_metData")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
@JsonIgnoreProperties(ignoreUnknown = true)
public class MetDataEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "gen")
    @SequenceGenerator(name = "gen", sequenceName = "metData_gen", allocationSize = 1)
    private Integer id;

    @Column(name = "game_id", nullable = false)
    private Integer gameId;

    @Column(name = "platform_id", nullable = false)
    private Integer platformId;

    @Column(name = "force_id", nullable = false)
    private Integer forceId;

    @Column(name = "observed_at", nullable = false)
    private Instant observedAt;

    @Column(name = "location", columnDefinition = "geography(Point,4326)", nullable = false)
    private Point<G2D> location;

    @Column(name = "radius_m")
    private Double radiusM;

    @Column(name = "altitude_m")
    private Double altitudeM;

    @Column(name = "wind_speed_mps")
    private Double windSpeedMps;

    @Column(name = "wind_direction_deg")
    private Double windDirectionDeg;

    @Column(name = "air_temperature_c")
    private Double airTemperatureC;

    @Column(name = "air_pressure_hpa")
    private Double airPressureHpa;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }
}
