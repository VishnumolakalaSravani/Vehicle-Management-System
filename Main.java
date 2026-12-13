import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Main {

    static final ParkingService service = new ParkingService();
    static final Path WEB_ROOT = Paths.get("web").toAbsolutePath().normalize();

    // Reads one string field from a flat JSON body like {"vehicleNumber":"AP07CD5678"}
    static String field(String body, String key) {
        Matcher m = Pattern.compile("\"" + key + "\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"").matcher(body);
        return m.find() ? m.group(1).replace("\\\"", "\"").replace("\\\\", "\\") : "";
    }

    static void send(HttpExchange ex, int code, String type, byte[] data) throws IOException {
        ex.getResponseHeaders().set("Content-Type", type + "; charset=UTF-8");
        ex.sendResponseHeaders(code, data.length);
        ex.getResponseBody().write(data);
        ex.close();
    }

    static void json(HttpExchange ex, int code, String body) throws IOException {
        send(ex, code, "application/json", body.getBytes(StandardCharsets.UTF_8));
    }

    static void api(HttpExchange ex) throws IOException {
        String route = ex.getRequestURI().getPath();
        String method = ex.getRequestMethod();
        String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        try {
            switch (method + " " + route) {
                case "GET /api/slots"    -> json(ex, 200, service.slots());
                case "GET /api/vehicles" -> json(ex, 200, service.vehicles());
                case "GET /api/records"  -> json(ex, 200, service.records());
                case "POST /api/vehicles" -> {
                    service.register(field(body, "vehicleNumber"), field(body, "ownerName"),
                                     field(body, "phone"), field(body, "vehicleType"));
                    json(ex, 201, "{\"message\":\"Vehicle registered.\"}");
                }
                case "POST /api/park" -> json(ex, 200, service.park(field(body, "vehicleNumber")));
                case "POST /api/exit" -> json(ex, 200, service.exit(field(body, "vehicleNumber")));
                default -> json(ex, 404, "{\"error\":\"Unknown API route.\"}");
            }
        } catch (IllegalArgumentException e) {
            json(ex, 400, "{\"error\":" + ParkingService.q(e.getMessage()) + "}");
        } catch (Exception e) {
            e.printStackTrace();
            json(ex, 500, "{\"error\":\"Database error. Check the server console.\"}");
        }
    }

    static void staticFile(HttpExchange ex) throws IOException {
        String p = ex.getRequestURI().getPath();
        if (p.equals("/")) p = "/index.html";
        Path file = WEB_ROOT.resolve(p.substring(1)).normalize();

        if (!file.startsWith(WEB_ROOT)) { ex.sendResponseHeaders(403, -1); ex.close(); return; }
        if (!Files.exists(file) || Files.isDirectory(file)) {
            send(ex, 404, "text/plain", "404 - Page Not Found".getBytes());
            return;
        }
        String type = p.endsWith(".css") ? "text/css" : p.endsWith(".js") ? "application/javascript" : "text/html";
        send(ex, 200, type, Files.readAllBytes(file));
    }

    public static void main(String[] args) {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);
            server.createContext("/api/", Main::api);
            server.createContext("/", Main::staticFile);
            server.setExecutor(null);
            server.start();

            System.out.println("==================================");
            System.out.println("Vehicle Parking Management System");
            System.out.println("Server started successfully!");
            System.out.println("Open: http://localhost:8080");
            System.out.println("==================================");
        } catch (IOException e) {
            System.out.println("Server could not start!");
            e.printStackTrace();
        }
    }
}