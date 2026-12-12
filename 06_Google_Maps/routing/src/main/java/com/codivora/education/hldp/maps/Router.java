package com.codivora.education.hldp.maps;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

final class Router {
  private static final double INFINITY = Double.MAX_VALUE;
  private static final double MAX_SPEED_KMPH = 100.0;

  private final RoadGraph graph;

  Router(RoadGraph graph) {
    this.graph = graph;
  }

  PathResult dijkstra(String source, String target) {
    Map<String, Double> dist = new HashMap<>();
    Map<String, String> previous = new HashMap<>();
    Set<String> settled = new HashSet<>();
    PriorityQueue<String> frontier =
        new PriorityQueue<>(Comparator.comparingDouble(node -> dist.getOrDefault(node, INFINITY)));
    dist.put(source, 0.0);
    frontier.add(source);

    while (!frontier.isEmpty()) {
      String current = frontier.poll();
      if (!settled.add(current)) {
        continue;
      }
      if (current.equals(target)) {
        break;
      }
      for (Edge edge : graph.edgesFrom(current)) {
        double candidate = dist.get(current) + edge.travelMinutes();
        if (candidate < dist.getOrDefault(edge.to(), INFINITY)) {
          dist.put(edge.to(), candidate);
          previous.put(edge.to(), current);
          frontier.add(edge.to());
        }
      }
    }
    return build(previous, dist, source, target, settled.size());
  }

  PathResult astar(String source, String target) {
    Node goal = graph.node(target);
    Map<String, Double> gScore = new HashMap<>();
    Map<String, String> previous = new HashMap<>();
    Set<String> settled = new HashSet<>();
    PriorityQueue<String> frontier =
        new PriorityQueue<>(
            Comparator.comparingDouble(
                node -> gScore.getOrDefault(node, INFINITY) + heuristic(node, goal)));
    gScore.put(source, 0.0);
    frontier.add(source);

    while (!frontier.isEmpty()) {
      String current = frontier.poll();
      if (!settled.add(current)) {
        continue;
      }
      if (current.equals(target)) {
        break;
      }
      for (Edge edge : graph.edgesFrom(current)) {
        double candidate = gScore.get(current) + edge.travelMinutes();
        if (candidate < gScore.getOrDefault(edge.to(), INFINITY)) {
          gScore.put(edge.to(), candidate);
          previous.put(edge.to(), current);
          frontier.add(edge.to());
        }
      }
    }
    return build(previous, gScore, source, target, settled.size());
  }

  private double heuristic(String node, Node goal) {
    return graph.node(node).distanceKmTo(goal) / MAX_SPEED_KMPH * 60.0;
  }

  private PathResult build(
      Map<String, String> previous,
      Map<String, Double> cost,
      String source,
      String target,
      int settled) {
    if (!cost.containsKey(target)) {
      return new PathResult(List.of(), INFINITY, settled);
    }
    List<String> path = new ArrayList<>();
    String step = target;
    while (step != null) {
      path.add(step);
      step = step.equals(source) ? null : previous.get(step);
    }
    return new PathResult(path.reversed(), cost.get(target), settled);
  }
}
