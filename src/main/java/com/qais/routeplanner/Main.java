package com.qais.routeplanner;

import javax.swing.SwingUtilities;
import java.awt.GraphicsEnvironment;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.Locale;
import java.util.Optional;

public final class Main {
    private Main() { }

    public static void main(String[] args) {
        try {
            if (args.length == 0 || (args.length == 1 && args[0].equals("--gui"))) {
                if (GraphicsEnvironment.isHeadless()) {
                    System.out.println("No graphical display found. Use --help for CLI commands.");
                } else {
                    SwingUtilities.invokeLater(() -> new RoutePlannerWindow().setVisible(true));
                }
                return;
            }
            CityGraph city = DemoCity.build();
            if (args.length == 1 && args[0].equals("--help")) {
                help();
                return;
            }
            if (args.length == 1 && args[0].equals("--list")) {
                city.locations().forEach(place -> System.out.println("• " + place.name()));
                return;
            }
            Map<String, String> options = parseOptions(args);
            String from = options.getOrDefault("--from", "Downtown");
            String to = options.getOrDefault("--to", "University");
            String mode = options.getOrDefault("--mode", "shortest").toLowerCase(Locale.ROOT);
            double budget = Double.parseDouble(options.getOrDefault("--risk-budget", "8"));
            RouteEngine engine = new RouteEngine(city);
            Optional<Route> route = switch (mode) {
                case "shortest" -> engine.shortest(from, to);
                case "safest" -> engine.safest(from, to);
                case "balanced" -> engine.withinRiskBudget(from, to, budget);
                default -> throw new IllegalArgumentException("Unknown mode: " + mode);
            };
            System.out.println(route.map(Route::describe)
                    .orElse("No route satisfies the requested conditions."));
        } catch (IllegalArgumentException error) {
            System.err.println("Error: " + error.getMessage());
            System.exit(2);
        }
    }

    static Map<String, String> parseOptions(String[] args) {
        Set<String> flags = Set.of("--from", "--to", "--mode", "--risk-budget");
        Map<String, String> options = new HashMap<>();
        for (int i = 0; i < args.length; i += 2) {
            String flag = args[i];
            if (!flags.contains(flag)) throw new IllegalArgumentException("Unknown option: " + flag);
            if (i + 1 == args.length || args[i + 1].startsWith("--")) {
                throw new IllegalArgumentException("Missing value for " + flag);
            }
            if (options.put(flag, args[i + 1]) != null) {
                throw new IllegalArgumentException("Duplicate option: " + flag);
            }
        }
        return options;
    }

    private static void help() {
        System.out.println("""
            RouteLab — Dijkstra route planning with a fictional city map
              java -cp build/classes com.qais.routeplanner.Main --gui
              java -cp build/classes com.qais.routeplanner.Main --list
              java -cp build/classes com.qais.routeplanner.Main --from Downtown --to University --mode shortest
              java -cp build/classes com.qais.routeplanner.Main --from Downtown --to University --mode safest
              java -cp build/classes com.qais.routeplanner.Main --from Downtown --to University --mode balanced --risk-budget 8
            Modes: shortest = minimum distance; safest = minimum risk;
                   balanced = shortest feasible path found with LARAC approximation.
            Use quotes for location names containing spaces. Values are illustrative only.
            """);
    }
}
