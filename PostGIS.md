
how to store coordinates data in postgres using a spring boot application?
the data we get from FE side is lat/long with degreess, minutes and seconds. and also there is a column in which we store the time. how can we store these things?
give me different approacges we can store these and the best of them.

Comparing ways to store coordinates and times
Storing DMS coordinates and a timestamp in Postgres
Don’t store DMS as-is for querying. Convert it to decimal degrees at the service boundary, and decide how much of the original input you need to keep.

Converting DMS to decimal degrees
java
public final class CoordinateUtil {

    /** hemisphere: 'N','S','E','W' */
    public static double dmsToDecimal(int deg, int min, BigDecimal sec, char hemisphere) {
        if (min < 0 || min >= 60 || sec.signum() < 0 || sec.compareTo(BigDecimal.valueOf(60)) >= 0)
            throw new IllegalArgumentException("Invalid minutes/seconds");

        double dd = Math.abs(deg) + min / 60.0 + sec.doubleValue() / 3600.0;
        return (hemisphere == 'S' || hemisphere == 'W') ? -dd : dd;
    }
}
Validate ranges: latitude is within ±90 and longitude within ±180. Use an explicit hemisphere field rather than a signed degree. A value like -0°30' loses its sign if you only store -0 as an int.

Approaches
1. Two decimal columns (lat, lon)

sql
latitude  NUMERIC(9,6)  NOT NULL,  -- or DOUBLE PRECISION
longitude NUMERIC(10,6) NOT NULL,
recorded_at TIMESTAMPTZ NOT NULL
Simple, portable, and easy to map in JPA.
6 decimals is about 0.1 m precision; use NUMERIC(10,7) for about 1 cm.
No spatial indexing, so “find points within 5 km” needs hand-written haversine math and is slow at scale.
2. Raw DMS columns (deg, min, sec, hemisphere)

sql
lat_deg SMALLINT, lat_min SMALLINT, lat_sec NUMERIC(8,5), lat_dir CHAR(1), ...
Preserves exactly what the user entered.
Painful to query, sort or compare, and you must convert every time you use it.
Only worth it as an addition to approach 1 or 3 if you need an audit trail of the original input.
3. PostGIS geography(Point, 4326)

sql
CREATE EXTENSION IF NOT EXISTS postgis;

CREATE TABLE location_event (
id          BIGSERIAL PRIMARY KEY,
location    geography(Point, 4326) NOT NULL,
recorded_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_location_event_geo ON location_event USING GIST (location);
Supports ST_DWithin, ST_Distance, nearest-neighbour search, and a GiST index for fast radius queries.
Distances come back in metres, correct on the sphere.
Needs the PostGIS extension and the Hibernate Spatial dependency. Some managed Postgres services restrict extensions, though RDS and Aurora support PostGIS.
4. Native point type or cube/earthdistance

It works, but it is awkward in Hibernate and less capable than PostGIS. I wouldn’t pick it for new work.
5. Strings or JSONB

Avoid. You can’t index or compute on it properly.
Storing the time
Use TIMESTAMPTZ in Postgres and Instant (or OffsetDateTime) in Java. Postgres stores it as UTC internally.

If the front end sends a zone-less local time, you have to know its zone, otherwise the stored instant is wrong. Ask the FE to send ISO-8601 with an offset (2026-11-25T23:05:00+05:30).
Avoid TIMESTAMP WITHOUT TIME ZONE and java.util.Date.
Set spring.jpa.properties.hibernate.jdbc.time_zone=UTC.
If this time is the time the position was captured, keep it separate from a created_at for when your service saved the row.
Spring Boot setup for PostGIS (approach 3)
xml
<dependency>
<groupId>org.hibernate.orm</groupId>
<artifactId>hibernate-spatial</artifactId>
</dependency>
java
@Entity
@Table(name = "location_event")
public class LocationEvent {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(columnDefinition = "geography(Point,4326)", nullable = false)
    private Point location;

    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt;
}
java
private static final GeometryFactory GF = new GeometryFactory(new PrecisionModel(), 4326);

public Point toPoint(double lat, double lon) {
return GF.createPoint(new Coordinate(lon, lat)); // x = LONGITUDE, y = LATITUDE
}
The most common bug here is swapping the order. JTS and PostGIS use (x=lon, y=lat).

Radius query:

java
@Query(value = """
SELECT * FROM location_event
WHERE ST_DWithin(location, CAST(ST_SetSRID(ST_MakePoint(:lon, :lat), 4326) AS geography), :meters)
""", nativeQuery = true)
List<LocationEvent> findWithin(double lat, double lon, double meters);
Manage the schema with Flyway or Liquibase rather than ddl-auto, since the geography column and GiST index are best defined explicitly.

Recommendation
Your situation	Pick
You only store and display points, with no distance or radius queries	Approach 1 (decimal lat/lon + TIMESTAMPTZ)
You will query by proximity, bounding box or distance	Approach 3 (PostGIS geography) + TIMESTAMPTZ
You also need the original user input for audit	Either of the above plus the raw DMS in a JSONB column
For most cases, PostGIS is the best choice if the extension is available. If you’re unsure whether you’ll need spatial queries later, approach 1 is a low-risk start. You can add a geography column later and backfill it with ST_MakePoint(longitude, latitude).

Whichever you choose, convert and validate in one place (a mapper or service), never in the controller or the entity, so the DMS-to-decimal logic is tested once.

already in the project we are using hibernate-spatial and geolatte.

Checking Geolatte's API details
Good, that removes the extra dependency, and I’d use Geolatte types in the entity instead of the JTS ones from my earlier example.

Entity
java
import org.geolatte.geom.G2D;
import org.geolatte.geom.Point;

@Entity
@Table(name = "location_event")
public class LocationEvent {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "location", columnDefinition = "geography(Point,4326)", nullable = false)
    private Point<G2D> location;

    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt;
}
Building the point from DMS
java
import org.geolatte.geom.Geometries;
import org.geolatte.geom.crs.CoordinateReferenceSystems;

public Point<G2D> toPoint(double lat, double lon) {
// G2D takes (longitude, latitude), same order as PostGIS
return Geometries.mkPoint(new G2D(lon, lat), CoordinateReferenceSystems.WGS84);
}
Chain it with the dmsToDecimal helper from before, then validate the ranges (lat ±90, lon ±180) once in your mapper or service. WGS84 is SRID 4326, so it matches the column.

Things to watch with Geolatte and a geography column
Axis order: new G2D(lon, lat). Swapping them is the most common bug.
Insert and read: Postgres casts geometry to geography implicitly on insert, and geography is returned as EWKB, which Hibernate Spatial reads fine. If you hit mapping or binding oddities, the fallback is geometry(Point,4326) for storage, with ::geography casts in queries. For a GiST index on that you’d need an expression index, for example USING GIST ((location::geography)).
Radius queries: HQL’s spatial dwithin works in the geometry’s units, which are degrees for 4326, so it’s not useful for metres. For “within N metres”, use a native query:
java
@Query(value = """
SELECT * FROM location_event
WHERE ST_DWithin(location, ST_SetSRID(ST_MakePoint(:lon, :lat), 4326)::geography, :meters)
""", nativeQuery = true)
List<LocationEvent> findWithin(double lat, double lon, double meters);
(Use CAST(... AS geography) rather than :: if Spring’s named-parameter parsing complains about the double colon.)

Time
This is unchanged from before: TIMESTAMPTZ with Instant in Java, and the FE sending ISO-8601 with an offset. Keep recorded_at (when the position was captured) separate from created_at (when you saved it).

Recommendation
Since the spatial stack is already there, go with PostGIS geography(Point,4326) + TIMESTAMPTZ. It costs you nothing extra and lets you add distance queries later without a migration. If you need the original DMS input for audit, add a small JSONB column holding the raw values.
