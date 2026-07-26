package com.citydt.service;

import org.locationtech.jts.geom.Geometry;

import java.util.Map;

public interface GraphService {

    void initializeGraph();

    Geometry getServiceAreaGeometry(double lng, double lat, double maxDistance);

    Long findNearestNode(double lng, double lat);

    double getShortestDistanceBetweenNodes(Long sourceNodeId, Long targetNodeId);

    Map<Long, Double> getShortestDistancesFromNode(Long sourceNodeId);
}
