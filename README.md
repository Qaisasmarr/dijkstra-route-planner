# RouteLab

I rebuilt the route-planning idea from ConUHacks 9 to explore a question:
how much farther would I travel to avoid a high-risk road?

This is a separate Java implementation of the idea. The original hackathon
submission isn't in this repository. The nine locations, road lengths and
risk scores are fictional.

![RouteLab showing a route across the demo map](docs/preview.png)

## Try it

Install JDK 17 or later. From the project folder, run:

```bash
bash scripts/run.sh
```

Choose a start and destination, pick a routing mode and click **Find route**.
For **Distance within risk budget**, enter the maximum total risk first.

You can also use the terminal. The default trip is Downtown to University.

```bash
bash scripts/run.sh --list
bash scripts/run.sh --mode shortest
bash scripts/run.sh --mode safest
bash scripts/run.sh --mode balanced --risk-budget 6
bash scripts/run.sh --from "Old Port" --to Hospital --mode shortest
```

On Windows, compile and run from PowerShell:

```powershell
New-Item -ItemType Directory -Force build/classes | Out-Null
$sources = Get-ChildItem src/main/java/com/qais/routeplanner -Filter *.java | ForEach-Object FullName
javac --release 17 -encoding UTF-8 -d build/classes $sources
java -cp build/classes com.qais.routeplanner.Main --gui
```

## Downtown to University

| Mode | Intermediate stops | Distance | Risk |
| --- | --- | ---: | ---: |
| Shortest | Central Station | 4.50 km | 16 |
| Lowest risk | Museum → Park | 5.80 km | 5 |
| Budget of 6 | Museum → Park | 5.80 km | 5 |

Going through the park adds 1.30 km and cuts the score by 11. Try lowering
the budget to 4. Even the lowest-risk route exceeds that limit.

## How the search works

[CityGraph](src/main/java/com/qais/routeplanner/CityGraph.java) stores each
two-way road in both endpoints' adjacency lists. The map coordinates only
control where a location appears on screen.

[RouteEngine](src/main/java/com/qais/routeplanner/RouteEngine.java) runs
Dijkstra's algorithm with a priority queue. Changing the weight from road
length to risk gives the two basic modes. The search remembers the road
used to reach each location so it can trace the route back at the end.

For a risk budget, I first check whether the shortest route fits and
whether the lowest-risk route is feasible. If only the second fits,
the search tries different penalties for risk using the weighted cost
`distance + penalty × risk`. This LARAC-style approximation can miss the
shortest feasible route. It keeps a route within budget as a fallback.

## Tests

```bash
bash scripts/test.sh
```

The tests cover disconnected locations, invalid inputs, small differences
in path length, risk limits, and a case where the best trade-off is a third
route between the two extremes.

[Qais Alasmar](https://github.com/Qaisasmarr) · Computer Science, Concordia University
