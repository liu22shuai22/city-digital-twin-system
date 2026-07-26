package com.citydt.util;

import org.geotools.geometry.jts.JTSFactoryFinder;
import org.geotools.referencing.crs.DefaultGeographicCRS;
import org.geotools.util.factory.Hints;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.io.WKTReader;

public final class GeometrySupport {

    private static final int WGS84_SRID = 4326;
    private static final GeometryFactory GEOMETRY_FACTORY =
            JTSFactoryFinder.getGeometryFactory(new Hints(Hints.CRS, DefaultGeographicCRS.WGS84));

    private GeometrySupport() {
    }

    public static GeometryFactory geometryFactory() {
        return GEOMETRY_FACTORY;
    }

    public static Geometry readWgs84Geometry(String geomWkt) {
        if (geomWkt == null || geomWkt.isBlank()) {
            return null;
        }

        try {
            Geometry geometry = new WKTReader(GEOMETRY_FACTORY).read(geomWkt);
            geometry.setSRID(WGS84_SRID);
            return GEOMETRY_FACTORY.createGeometry(geometry);
        } catch (Exception e) {
            return null;
        }
    }

    public static Coordinate extractRepresentativeCoordinate(String geomWkt) {
        Geometry geometry = readWgs84Geometry(geomWkt);
        if (geometry == null || geometry.isEmpty()) {
            return null;
        }

        Geometry centroid = geometry.getCentroid();
        return centroid == null ? null : centroid.getCoordinate();
    }

    /**
     * 计算两个 WGS-84 坐标点之间的球面距离（米）
     */
    public static double haversineDistance(double lon1, double lat1, double lon2, double lat2) {
        final double earthRadius = 6371000;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return earthRadius * c;
    }
}
