package com.codivora.education.hldp.maps;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

final class RoadGraph {
  private final Map<String, Node> nodes = new ConcurrentHashMap<>();
  private final Map<String, List<Edge>> adjacency = new ConcurrentHashMap<>();

  void addNode(String id, double x, double y) {
    nodes.put(id, new Node(id, x, y));
    adjacency.putIfAbsent(id, new ArrayList<>());
  }

  void addRoad(String a, String b, double speedKmph) {
    addOneWay(a, b, speedKmph);
    addOneWay(b, a, speedKmph);
  }

  void addOneWay(String from, String to, double speedKmph) {
    double distanceKm = nodes.get(from).distanceKmTo(nodes.get(to));
    adjacency.get(from).add(new Edge(from, to, distanceKm, speedKmph));
  }

  List<Edge> edgesFrom(String id) {
    return adjacency.getOrDefault(id, List.of());
  }

  Node node(String id) {
    return nodes.get(id);
  }

  void congest(String from, String to, double newSpeedKmph) {
    edge(from, to).ifPresent(edge -> edge.setSpeedKmph(newSpeedKmph));
    edge(to, from).ifPresent(edge -> edge.setSpeedKmph(newSpeedKmph));
  }

  private Optional<Edge> edge(String from, String to) {
    return edgesFrom(from).stream().filter(edge -> edge.to().equals(to)).findFirst();
  }
}
