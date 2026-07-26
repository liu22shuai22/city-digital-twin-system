package com.citydt.service.impl;

import com.citydt.mapper.RoadEdgeMapper;
import com.citydt.mapper.RoadNodeMapper;
import com.citydt.model.dto.GraphNodeDto;
import com.citydt.model.entity.RoadEdge;
import com.citydt.model.entity.RoadNode;
import com.citydt.service.GraphService;
import com.citydt.util.GeometrySupport;
import jakarta.annotation.PostConstruct;
import org.jgrapht.Graph;
import org.jgrapht.GraphPath;
import org.jgrapht.alg.interfaces.ShortestPathAlgorithm.SingleSourcePaths;
import org.jgrapht.alg.shortestpath.DijkstraShortestPath;
import org.jgrapht.graph.DefaultDirectedWeightedGraph;
import org.jgrapht.graph.DefaultWeightedEdge;
import org.jgrapht.traverse.ClosestFirstIterator;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.MultiPoint;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.index.strtree.ItemBoundable;
import org.locationtech.jts.index.strtree.STRtree;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class GraphServiceImpl implements GraphService {

    private static final GeometryFactory GEOMETRY_FACTORY = GeometrySupport.geometryFactory();

    @Autowired
    private RoadNodeMapper roadNodeMapper;

    @Autowired
    private RoadEdgeMapper roadEdgeMapper;

    private Graph<Long, DefaultWeightedEdge> graph;
    private Map<Long, GraphNodeDto> nodeMap;
    private STRtree spatialIndex;
    private boolean initialized = false;

    @PostConstruct
    @Override
    public synchronized void initializeGraph() {
        if (initialized) {
            return;
        }

        graph = new DefaultDirectedWeightedGraph<>(DefaultWeightedEdge.class);
        nodeMap = new ConcurrentHashMap<>();
        spatialIndex = new STRtree();

        List<RoadNode> nodes = roadNodeMapper.selectList(null);
        for (RoadNode node : nodes) {
            GraphNodeDto dto = parseNodeGeometry(node.getGeom());
            if (dto == null) {
                continue;
            }

            dto.setId(node.getId());
            nodeMap.put(node.getId(), dto);
            graph.addVertex(node.getId());

            Point point = GEOMETRY_FACTORY.createPoint(new Coordinate(dto.getLongitude(), dto.getLatitude()));
            spatialIndex.insert(point.getEnvelopeInternal(), node.getId());
        }
        spatialIndex.build();

        List<RoadEdge> edges = roadEdgeMapper.selectList(null);
        for (RoadEdge edge : edges) {
            Long source = edge.getNodeFrom();
            Long target = edge.getNodeTo();
            if (!nodeMap.containsKey(source) || !nodeMap.containsKey(target)) {
                continue;
            }

            DefaultWeightedEdge weightedEdge = graph.addEdge(source, target);
            if (weightedEdge != null) {
                graph.setEdgeWeight(weightedEdge, edge.getCost() != null ? edge.getCost() : 1.0);
            }
        }

        initialized = true;
    }

    @Override
    public Geometry getServiceAreaGeometry(double lng, double lat, double maxDistance) {
        if (!initialized) {
            initializeGraph();
        }

        Long nearestNodeId = findNearestNode(lng, lat);
        if (nearestNodeId == null) {
            return null;
        }

        List<Coordinate> reachableCoords = new ArrayList<>();
        ClosestFirstIterator<Long, DefaultWeightedEdge> it =
                new ClosestFirstIterator<>(graph, nearestNodeId, maxDistance);

        while (it.hasNext()) {
            Long nodeId = it.next();
            GraphNodeDto node = nodeMap.get(nodeId);
            if (node != null) {
                reachableCoords.add(new Coordinate(node.getLongitude(), node.getLatitude()));
            }
        }

        if (reachableCoords.isEmpty()) {
            GraphNodeDto startNode = nodeMap.get(nearestNodeId);
            if (startNode == null) {
                return null;
            }
            return GEOMETRY_FACTORY.createPoint(new Coordinate(startNode.getLongitude(), startNode.getLatitude()));
        }

        MultiPoint multiPoint = GEOMETRY_FACTORY.createMultiPointFromCoords(reachableCoords.toArray(new Coordinate[0]));
        Geometry hull = multiPoint.convexHull();
        hull.setSRID(4326);
        return hull;
    }

    @Override
    public Long findNearestNode(double lng, double lat) {
        if (!initialized) {
            initializeGraph();
        }

        Coordinate coord = new Coordinate(lng, lat);
        Point point = GEOMETRY_FACTORY.createPoint(coord);
        
        // 使用 STRtree 的 nearestNeighbour 查找最近点
        // b1 是树中的节点 (ItemBoundable)，b2 是搜索目标
        Object nearest = spatialIndex.nearestNeighbour(
                point.getEnvelopeInternal(),
                point,
                (b1, b2) -> {
                    Long id = (Long) b1.getItem();
                    GraphNodeDto node = nodeMap.get(id);
                    if (node == null) return Double.MAX_VALUE;
                    return GeometrySupport.haversineDistance(lng, lat, node.getLongitude(), node.getLatitude());
                }
        );

        return (Long) nearest;
    }

    @Override
    public double getShortestDistanceBetweenNodes(Long sourceNodeId, Long targetNodeId) {
        if (!initialized) {
            initializeGraph();
        }
        if (sourceNodeId == null || targetNodeId == null) {
            return Double.POSITIVE_INFINITY;
        }
        if (!graph.containsVertex(sourceNodeId) || !graph.containsVertex(targetNodeId)) {
            return Double.POSITIVE_INFINITY;
        }
        if (sourceNodeId.equals(targetNodeId)) {
            return 0.0;
        }

        GraphPath<Long, DefaultWeightedEdge> path =
                new DijkstraShortestPath<>(graph).getPath(sourceNodeId, targetNodeId);
        return path == null ? Double.POSITIVE_INFINITY : path.getWeight();
    }

    @Override
    public Map<Long, Double> getShortestDistancesFromNode(Long sourceNodeId) {
        if (!initialized) {
            initializeGraph();
        }
        if (sourceNodeId == null || !graph.containsVertex(sourceNodeId)) {
            return Collections.emptyMap();
        }

        SingleSourcePaths<Long, DefaultWeightedEdge> paths =
                new DijkstraShortestPath<>(graph).getPaths(sourceNodeId);
        Map<Long, Double> distances = new HashMap<>();

        for (Long nodeId : nodeMap.keySet()) {
            GraphPath<Long, DefaultWeightedEdge> path = paths.getPath(nodeId);
            if (path != null) {
                distances.put(nodeId, path.getWeight());
            }
        }
        distances.put(sourceNodeId, 0.0);
        return distances;
    }

    private GraphNodeDto parseNodeGeometry(String geomWkt) {
        Geometry geometry = GeometrySupport.readWgs84Geometry(geomWkt);
        if (geometry == null || geometry.isEmpty()) {
            return null;
        }

        Coordinate coordinate = geometry.getCoordinate();
        GraphNodeDto dto = new GraphNodeDto();
        dto.setLongitude(coordinate.x);
        dto.setLatitude(coordinate.y);
        return dto;
    }
}
