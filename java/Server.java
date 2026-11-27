import com.sun.net.httpserver.*;
import java.io.*;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Crop recommender - Java backend. Run from the project root:
 *  javac java/Server.java && java -cp java Server   ->  http://localhost:8080 */
public class Server {
    record Crop(String name, String soils, String seasons, int rMin, int rMax, int tMin, int tMax, String water) {}
    record Result(Crop crop, int score, boolean[] ok) {}   // ok: soil, season, rain, temp, water

    static final List<Crop> crops = new ArrayList<>();
    static final List<String> LEVELS = List.of("low", "medium", "high");
    static final List<String> SOILS = List.of("loamy", "clay", "sandy", "black", "red");
    static final List<String> SEASONS = List.of("kharif", "rabi");

    static Result evaluate(Crop c, String soil, String season, int rain, int temp, String water) {
        boolean[] ok = new boolean[5];
        int s = 0;
        ok[0] = c.soils().contains(soil);
        ok[1] = c.seasons().contains("annual") || c.seasons().contains(season);
        ok[2] = rain >= c.rMin() && rain <= c.rMax();
        ok[3] = temp >= c.tMin() && temp <= c.tMax();
        int d = Math.abs(LEVELS.indexOf(c.water()) - LEVELS.indexOf(water));
        ok[4] = d == 0;
        if (ok[0]) s += 35;
        if (ok[1]) s += 25;
        if (ok[2]) s += 20; else if (rain >= c.rMin() * 0.75 && rain <= c.rMax() * 1.25) s += 10;
        if (ok[3]) s += 10; else if (temp >= c.tMin() - 5 && temp <= c.tMax() + 5) s += 5;
        s += d == 0 ? 10 : d == 1 ? 5 : 0;
        return new Result(c, s, ok);
    }

    static Map<String, String> query(String q) {
        Map<String, String> m = new HashMap<>();
        if (q != null) for (String p : q.split("&")) {
            String[] kv = p.split("=", 2);
            if (kv.length == 2) m.put(kv[0], kv[1]);
        }
        return m;
    }

    static void send(HttpExchange ex, int code, String type, String body) throws IOException {
        byte[] b = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", type + "; charset=utf-8");
        ex.sendResponseHeaders(code, b.length);
        try (OutputStream os = ex.getResponseBody()) { os.write(b); }
    }

    public static void main(String[] args) throws IOException {
        List<String> lines = Files.readAllLines(Path.of("data/crops.csv"));
        for (String l : lines.subList(1, lines.size())) {
            String[] p = l.split(",");
            crops.add(new Crop(p[0], p[1], p[2], Integer.parseInt(p[3]), Integer.parseInt(p[4]),
                               Integer.parseInt(p[5]), Integer.parseInt(p[6]), p[7]));
        }
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);
        server.createContext("/", ex -> send(ex, 200, "text/html", Files.readString(Path.of("web/index.html"))));
        server.createContext("/api/recommend", ex -> {
            try {
                Map<String, String> q = query(ex.getRequestURI().getRawQuery());
                String soil = q.get("soil"), season = q.get("season"), water = q.get("water");
                int rain = Integer.parseInt(q.get("rain")), temp = Integer.parseInt(q.get("temp"));
                if (!SOILS.contains(soil) || !SEASONS.contains(season) || !LEVELS.contains(water)
                        || rain < 0 || rain > 5000 || temp < -10 || temp > 50)
                    throw new IllegalArgumentException();
                List<Result> res = new ArrayList<>();
                for (Crop c : crops) res.add(evaluate(c, soil, season, rain, temp, water));
                res.sort((a, b) -> b.score() - a.score());
                StringBuilder sb = new StringBuilder("[");
                for (int i = 0; i < 5 && i < res.size(); i++) {
                    Result r = res.get(i);
                    if (i > 0) sb.append(',');
                    sb.append("{\"name\":\"").append(r.crop().name()).append("\",\"score\":").append(r.score())
                      .append(",\"ok\":").append(Arrays.toString(r.ok())).append('}');
                }
                send(ex, 200, "application/json", sb.append(']').toString());
            } catch (Exception e) {
                send(ex, 400, "application/json", "{\"error\":\"Invalid input\"}");
            }
        });
        server.start();
        System.out.println("Running at http://localhost:8080");
    }
}
