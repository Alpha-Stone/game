package com.drdo.game.coordinnates;

import org.geolatte.geom.G2D;
import org.geolatte.geom.Point;
import org.geolatte.geom.Geometries;
import org.geolatte.geom.crs.CoordinateReferenceSystems;

import java.math.BigDecimal;

public final class CoordinateUtil {

    private CoordinateUtil() {}

    public static double dmsToDecimal(int deg, int min, BigDecimal sec, char hemisphere) {
        if (min < 0 || min >= 60 || sec.signum() < 0 || sec.compareTo(BigDecimal.valueOf(60)) >= 0) {
            throw new IllegalArgumentException("Invalid minutes/seconds");
        }
        double dd = Math.abs(deg) + min / 60.0 + sec.doubleValue() / 3600.0;
        return (hemisphere == 'S' || hemisphere == 'W') ? -dd : dd;
    }

    public static Point<G2D> toPoint(double lat, double lon) {
        if (lat < -90 || lat > 90 || lon < -180 || lon > 180) {
            throw new IllegalArgumentException("Latitude/longitude out of range");
        }
        return Geometries.mkPoint(new G2D(lon, lat), CoordinateReferenceSystems.WGS84);
    }
}