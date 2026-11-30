import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public class DateLinie {
    public int id;
    public String label;
    @JsonProperty("route_id") public Integer routeId;
    @JsonProperty("trip_id") public String tripId;
    public String timestamp;
    public double lat;
    public double lon;
    public Double speed;
    public Integer age;
    public String line;
    @JsonProperty("route_name") public String routeName;
    public String headsign;
    public String type;

    @Override
    public String toString(){
        return "id ruta: "+routeId+", ....";
    }
}