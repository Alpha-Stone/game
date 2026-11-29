package com.drdo.game.coordinnates;

import org.geolatte.geom.G2D;
import org.geolatte.geom.Point;
import org.geolatte.geom.Geometries;
import org.geolatte.geom.crs.CoordinateReferenceSystems;

public final class CoordinateUtil {

    private CoordinateUtil() {}

    public static Point<G2D> toPoint(double lat, double lon) {
        if ( !Double.isFinite(lat) || !Double.isFinite(lon) ||
                lat < -90 || lat > 90 || lon < -180 || lon > 180) {
            throw new IllegalArgumentException("Latitude/longitude out of range");
        }
        return Geometries.mkPoint(new G2D(lon, lat), CoordinateReferenceSystems.WGS84);
    }
}