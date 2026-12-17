package com.qais.routeplanner;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.function.ToDoubleFunction;

public final class RouteEngine {
    private static final int MAX_LARAC_ITERATIONS = 200;
    private final CityGraph graph;

    public RouteEngine(CityGraph graph) {
        this.graph = graph;
    }

    /** Find minimum distance in kilometers (Dijkstra). */
    public Optional<Route> shortest(String source, String destination) {
        return dijkstra(source, destination, Road::distanceKm);
    }

    /** Find minimum total fictional risk (Dijkstra with another edge weight). */
    public Optional<Route> safest(String source, String destination) {
        return dijkstra(source, destination, Road::risk);
    }

    // LARAC keeps one route on each side of the budget. The feasible one
    // is our fallback if changing the risk penalty stops improving the route.
    public Optional<Route> withinRiskBudget(String source, String destination, double budget) {
        if (!Double.isFinite(budget) || budget < 0) {
            throw new IllegalArgumentException("Risk budget must be a finite nonnegative number");
        }
        Optional<Route> direct = shortest(source, destination);
        if (direct.isEmpty() || direct.get().totalRisk() <= budget) return direct;
        Optional<Route> leastRisk = safest(source, destination);
        if (leastRisk.isEmpty() || leastRisk.get().totalRisk() > budget) return Optional.empty();

        Route infeasible = direct.get();
        Route feasible = leastRisk.get();
        Set<List<String>> seen = new HashSet<>();
        seen.add(infeasible.stops());
        seen.add(feasible.stops());
        for (int i = 0; i < MAX_LARAC_ITERATIONS; i++) {
            double denominator = infeasible.totalRisk() - feasible.totalRisk();
            if (denominator <= 0) break;
            // At this penalty the two routes have equal weighted cost.
            double penalty = (feasible.distanceKm() - infeasible.distanceKm()) / denominator;
            if (!Double.isFinite(penalty) || penalty <= 0) break;
            Optional<Route> next = dijkstra(source, destination, road -> road.distanceKm() + penalty * road.risk());
            if (next.isEmpty()) break;
            Route candidate = next.get();
            if (!seen.add(candidate.stops())) break;
            if (candidate.totalRisk() <= budget) {
                if (candidate.distanceKm() < feasible.distanceKm()) feasible = candidate;
            } else {
                infeasible = candidate;
            }
        }
        return Optional.of(feasible);
    }

    private record QueueItem(String name, double cost, long order) implements Comparable<QueueItem> {
        public int compareTo(QueueItem other) {
            int cmp = Double.compare(cost, other.cost);
            return cmp != 0 ? cmp : Long.compare(order, other.order);
        }
    }

    /** Nonnegative edges only; O((V+E) log V) with a binary heap. */
    private Optional<Route> dijkstra(String source, String destination, ToDoubleFunction<Road> costFn) {
        graph.requireLocation(source);
        graph.requireLocation(destination);
        if (source.equals(destination)) return Optional.of(new Route(List.of(source), 0, 0));
        Map<String, Double> distances = new HashMap<>();
        Map<String, Road> previousRoad = new HashMap<>();
        PriorityQueue<QueueItem> queue = new PriorityQueue<>();
        Set<String> visited = new HashSet<>();
        long order = 0;
        distances.put(source, 0.0);
        queue.add(new QueueItem(source, 0, order++));
        while (!queue.isEmpty()) {
            QueueItem current = queue.poll();
            if (!visited.add(current.name())) continue;
            if (current.name().equals(destination)) break;
            for (Road road : graph.adjacent(current.name())) {
                String neighbor = road.other(current.name());
                double weight = costFn.applyAsDouble(road);
                if (!Double.isFinite(weight) || weight < 0) {
                    throw new IllegalArgumentException("Dijkstra requires finite, nonnegative edge weights");
                }
                double newCost = current.cost() + weight;
                if (!visited.contains(neighbor) && newCost < distances.getOrDefault(neighbor, Double.POSITIVE_INFINITY)) {
                    distances.put(neighbor, newCost);
                    previousRoad.put(neighbor, road);
                    queue.add(new QueueItem(neighbor, newCost, order++));
                }
            }
        }
        if (!distances.containsKey(destination)) return Optional.empty();
        return Optional.of(reconstruct(source, destination, previousRoad));
    }

    private Route reconstruct(String source, String destination, Map<String, Road> previousRoad) {
        List<String> nodes = new ArrayList<>();
        double totalDistance = 0;
        double totalRisk = 0;
        String node = destination;
        while (!node.equals(source)) {
            nodes.add(node);
            Road road = previousRoad.get(node);
            totalDistance += road.distanceKm();
            totalRisk += road.risk();
            node = road.other(node);
        }
        nodes.add(source);
        Collections.reverse(nodes);
        return new Route(nodes, totalDistance, totalRisk);
    }
}
