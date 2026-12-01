import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.List;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.concurrent.ConcurrentHashMap;

public class ParkingClient {
    public static void main(String[] args) throws Exception {
        String base = System.getenv("URL_APLICATIE");
        String key = System.getenv("CHEIE_API");

        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder(URI.create(base + "/api/lines"))
                .header("X-API-Key", key)
                .GET()
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            System.err.println("Eroare " + response.statusCode() + ": " + response.body());
            return;
        }
        System.out.println(response.body());   // JSON; se parsează cu Jackson, Gson sau org.json

        ObjectMapper mapper = new ObjectMapper();
        JsonNode root = mapper.readTree(response.body());
        mapper.writerWithDefaultPrettyPrinter()
                .writeValue(new java.io.File("lines.json"), root);
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Sens {
        @JsonProperty("trip_id")
        public String tripId;
        @JsonProperty("direction_id")
        public int directionId;
        public String headsign;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Linie {
        @JsonProperty("route_id")
        public int routeId;
        public String line;
        public String name;
        public String type;
        public List<Sens> directions;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class RaspunsLinii {
        public List<Linie> lines;
    }


    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Statie {
        public int id;
        public String name;
        public double lat;
        public double lon;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class SensDetaliat {
        @JsonProperty("trip_id")
        public String tripId;
        @JsonProperty("direction_id")
        public int directionId;
        public String headsign;
        public List<List<Double>> shape;   // [[lat, lon], [lat, lon], ...]
        public List<Statie> stops;         // în ordinea parcurgerii
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class LinieDetaliata {
        @JsonProperty("route_id")
        public int routeId;
        public String line;
        public List<SensDetaliat> directions;
    }

    public void primireLinii(ConcurrentHashMap<Integer, Linie> linie) throws IOException, InterruptedException {
        String base = System.getenv("URL_APLICATIE");
        String key = System.getenv("CHEIE_API");

        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder(URI.create(base + "/api/lines"))
                .header("X-API-Key", key)
                .GET()
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            System.err.println("Eroare " + response.statusCode() + ": " + response.body());
            return;
        }
        System.out.println(response.body());
        ObjectMapper mapper = new ObjectMapper();
        RaspunsLinii r = mapper.readValue(response.body(), RaspunsLinii.class);


        for (Linie l : r.lines) {
            linie.put(l.routeId, l);
        }
    }

    public void primireStati(List<Statie> stati, Linie linie) throws IOException, InterruptedException {
        String base = System.getenv("URL_APLICATIE");
        String key = System.getenv("CHEIE_API");

        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder(URI.create(base + "/api/line?route_id=" + linie.routeId))
                .header("X-API-Key", key)
                .GET()
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            System.err.println("Eroare " + response.statusCode() + ": " + response.body());
            return;
        }
        System.out.println(response.body());
        ObjectMapper mapper = new ObjectMapper();
        LinieDetaliata l = mapper.readValue(response.body(), LinieDetaliata.class);

        for (SensDetaliat sens : l.directions) {
            stati.addAll(sens.stops);
        }

    }
}
