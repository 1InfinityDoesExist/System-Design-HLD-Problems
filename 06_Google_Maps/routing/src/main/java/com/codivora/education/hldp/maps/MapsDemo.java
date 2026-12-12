package com.codivora.education.hldp.maps;

import java.util.stream.IntStream;

public final class MapsDemo {
  private static final int GRID = 4;
  private static final double CITY_SPEED = 40.0;
  private static final double HIGHWAY_SPEED = 100.0;
  private static final String SOURCE = "n00";
  private static final String TARGET = "n33";

  private MapsDemo() {}

  public static void main(String[] args) {
    RoadGraph graph = buildCity();
    Router router = new Router(graph);

    System.out.println("=== A. Road graph: intersections=nodes, segments=edges, weight=TIME ===");
    System.out.println(
        "    "
            + GRID
            + "x"
            + GRID
            + " city grid @ "
            + CITY_SPEED
            + " km/h + a diagonal highway @ "
            + HIGHWAY_SPEED
            + " km/h (n00-n11-n22-n33)");
    System.out.println("    routing " + SOURCE + " -> " + TARGET + " (fastest by travel time)\n");

    PathResult dijkstra = router.dijkstra(SOURCE, TARGET);
    print("Dijkstra (explores in all directions)", dijkstra);

    PathResult astar = router.astar(SOURCE, TARGET);
    print("A* (heuristic guides toward the goal)", astar);

    System.out.println(
        "\n    same optimal path + cost; A* settled "
            + astar.nodesSettled()
            + " nodes vs Dijkstra's "
            + dijkstra.nodesSettled()
            + " -> fewer explored");

    System.out.println("\n=== B. Live traffic: a jam reweights an edge -> reroute ===");
    graph.congest("n11", "n22", 8.0);
    System.out.println("    incident: highway segment n11-n22 slows to 8 km/h");
    print("A* after reweighting (reroutes around the jam)", router.astar(SOURCE, TARGET));
    System.out.println(
        "    -> the topology is unchanged; only the edge weight moved, and the route adapts");
  }

  private static RoadGraph buildCity() {
    RoadGraph graph = new RoadGraph();
    IntStream.range(0, GRID)
        .forEach(
            row ->
                IntStream.range(0, GRID)
                    .forEach(col -> graph.addNode(id(row, col), col * 2.0, row * 2.0)));
    IntStream.range(0, GRID)
        .forEach(
            row ->
                IntStream.range(0, GRID)
                    .forEach(
                        col -> {
                          if (col + 1 < GRID) {
                            graph.addRoad(id(row, col), id(row, col + 1), CITY_SPEED);
                          }
                          if (row + 1 < GRID) {
                            graph.addRoad(id(row, col), id(row + 1, col), CITY_SPEED);
                          }
                        }));
    graph.addRoad("n00", "n11", HIGHWAY_SPEED);
    graph.addRoad("n11", "n22", HIGHWAY_SPEED);
    graph.addRoad("n22", "n33", HIGHWAY_SPEED);
    return graph;
  }

  private static String id(int row, int col) {
    return "n" + row + col;
  }

  private static void print(String label, PathResult result) {
    System.out.printf(
        "    %-44s -> %s  (%.2f min, %d nodes settled)%n",
        label, String.join(" -> ", result.path()), result.minutes(), result.nodesSettled());
  }
}
