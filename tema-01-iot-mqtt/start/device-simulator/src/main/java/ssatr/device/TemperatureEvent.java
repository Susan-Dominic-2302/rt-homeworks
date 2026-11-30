package ssatr.device;

public class TemperatureEvent {
    public final Double temperature;
    public final long time;
    public final double threshold;

    public TemperatureEvent(Double temperature, long time, double threshold) {
        this.temperature = temperature;
        this.time = time;
        this.threshold = threshold;
    }
}
