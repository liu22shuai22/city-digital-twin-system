package com.citydt.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.citydt.mapper.PoiMapper;
import com.citydt.model.dto.GeoJsonFeature;
import com.citydt.model.dto.ServiceAreaPropertiesDto;
import com.citydt.model.entity.Poi;
import com.citydt.service.AccessibilityService;
import com.citydt.service.GraphService;
import com.citydt.util.FacilityTypeSupport;
import com.citydt.util.GeometrySupport;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.geom.GeometryCollection;
import org.locationtech.jts.geom.LineString;
import org.locationtech.jts.geom.MultiLineString;
import org.locationtech.jts.geom.MultiPoint;
import org.locationtech.jts.geom.MultiPolygon;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.Polygon;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class AccessibilityServiceImpl implements AccessibilityService {

    @Autowired
    private GraphService graphService;

    @Autowired
    private PoiMapper poiMapper;

    @Autowired
    private ObjectMapper objectMapper;

    @Override
    public GeoJsonFeature<JsonNode, ServiceAreaPropertiesDto> calculateServiceArea(
            double lng, double lat, String facilityType, double maxDist) {
        ServiceAreaOrigin origin = resolveServiceAreaOrigin(lng, lat, facilityType);
        if (origin == null) {
            return null;
        }
        Geometry geometry = graphService.getServiceAreaGeometry(origin.getLng(), origin.getLat(), maxDist);
        if (geometry == null || geometry.isEmpty()) {
            return null;
        }

        ServiceAreaPropertiesDto properties =
                new ServiceAreaPropertiesDto(origin.getFacilityType(), origin.getLng(), origin.getLat(), maxDist);
        properties.setFacilityId(origin.getFacilityId());
        properties.setFacilityName(origin.getFacilityName());
        GeoJsonFeature<JsonNode, ServiceAreaPropertiesDto> feature = new GeoJsonFeature<>();
        feature.setGeometry(toGeoJsonGeometry(geometry));
        feature.setProperties(properties);
        return feature;
    }

    private ServiceAreaOrigin resolveServiceAreaOrigin(double lng, double lat, String facilityType) {
        if (facilityType == null || facilityType.isBlank()) {
            return new ServiceAreaOrigin(null, null, null, lng, lat);
        }

        List<String> availableTypes = getAvailableFacilityTypes();
        String resolvedFacilityType = FacilityTypeSupport.resolveFacilityType(facilityType, availableTypes);
        if (resolvedFacilityType == null) {
            return null;
        }

        Poi nearestFacility = poiMapper.selectNearestByCategory(lng, lat, resolvedFacilityType);
        if (nearestFacility == null) {
            return null;
        }

        return toFacilityOrigin(nearestFacility, resolvedFacilityType);
    }

    private List<String> getAvailableFacilityTypes() {
        return poiMapper.selectDistinctCategories();
    }

    private ServiceAreaOrigin toFacilityOrigin(Poi facility, String resolvedFacilityType) {
        Coordinate coordinate = GeometrySupport.extractRepresentativeCoordinate(facility.getGeom());
        if (coordinate == null) {
            return null;
        }
        return new ServiceAreaOrigin(
                facility.getId(),
                facility.getName(),
                resolvedFacilityType,
                coordinate.x,
                coordinate.y);
    }

    private JsonNode toGeoJsonGeometry(Geometry geometry) {
        ObjectNode geometryNode = objectMapper.createObjectNode();

        if (geometry instanceof Point point) {
            geometryNode.put("type", "Point");
            geometryNode.set("coordinates", toPosition(point.getCoordinate()));
            return geometryNode;
        }
        if (geometry instanceof LineString lineString) {
            geometryNode.put("type", "LineString");
            geometryNode.set("coordinates", toLineCoordinates(lineString.getCoordinates()));
            return geometryNode;
        }
        if (geometry instanceof Polygon polygon) {
            geometryNode.put("type", "Polygon");
            geometryNode.set("coordinates", toPolygonCoordinates(polygon));
            return geometryNode;
        }
        if (geometry instanceof MultiPolygon multiPolygon) {
            geometryNode.put("type", "MultiPolygon");
            ArrayNode polygons = objectMapper.createArrayNode();
            for (int i = 0; i < multiPolygon.getNumGeometries(); i++) {
                polygons.add(toPolygonCoordinates((Polygon) multiPolygon.getGeometryN(i)));
            }
            geometryNode.set("coordinates", polygons);
            return geometryNode;
        }
        if (geometry instanceof MultiLineString multiLineString) {
            geometryNode.put("type", "MultiLineString");
            ArrayNode lines = objectMapper.createArrayNode();
            for (int i = 0; i < multiLineString.getNumGeometries(); i++) {
                lines.add(toLineCoordinates(multiLineString.getGeometryN(i).getCoordinates()));
            }
            geometryNode.set("coordinates", lines);
            return geometryNode;
        }
        if (geometry instanceof MultiPoint multiPoint) {
            geometryNode.put("type", "MultiPoint");
            geometryNode.set("coordinates", toLineCoordinates(multiPoint.getCoordinates()));
            return geometryNode;
        }
        if (geometry instanceof GeometryCollection collection) {
            geometryNode.put("type", "GeometryCollection");
            ArrayNode geometries = objectMapper.createArrayNode();
            for (int i = 0; i < collection.getNumGeometries(); i++) {
                geometries.add(toGeoJsonGeometry(collection.getGeometryN(i)));
            }
            geometryNode.set("geometries", geometries);
            return geometryNode;
        }

        throw new IllegalArgumentException("Unsupported geometry type: " + geometry.getGeometryType());
    }

    private ArrayNode toPolygonCoordinates(Polygon polygon) {
        ArrayNode rings = objectMapper.createArrayNode();
        rings.add(toLineCoordinates(polygon.getExteriorRing().getCoordinates()));
        for (int i = 0; i < polygon.getNumInteriorRing(); i++) {
            rings.add(toLineCoordinates(polygon.getInteriorRingN(i).getCoordinates()));
        }
        return rings;
    }

    private ArrayNode toLineCoordinates(Coordinate[] coordinates) {
        ArrayNode positions = objectMapper.createArrayNode();
        for (Coordinate coordinate : coordinates) {
            positions.add(toPosition(coordinate));
        }
        return positions;
    }

    private ArrayNode toPosition(Coordinate coordinate) {
        ArrayNode position = objectMapper.createArrayNode();
        position.add(coordinate.x);
        position.add(coordinate.y);
        return position;
    }

    private static final class ServiceAreaOrigin {
        private final Long facilityId;
        private final String facilityName;
        private final String facilityType;
        private final double lng;
        private final double lat;

        private ServiceAreaOrigin(Long facilityId, String facilityName, String facilityType, double lng, double lat) {
            this.facilityId = facilityId;
            this.facilityName = facilityName;
            this.facilityType = facilityType;
            this.lng = lng;
            this.lat = lat;
        }

        private Long getFacilityId() {
            return facilityId;
        }

        private String getFacilityName() {
            return facilityName;
        }

        private String getFacilityType() {
            return facilityType;
        }

        private double getLng() {
            return lng;
        }

        private double getLat() {
            return lat;
        }
    }
}
