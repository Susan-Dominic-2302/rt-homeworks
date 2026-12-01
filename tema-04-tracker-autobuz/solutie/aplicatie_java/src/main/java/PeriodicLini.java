import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;

public class PeriodicLini implements Runnable {

    private final ParkingClient.Linie linie;
    private final ParkingClient.Statie statie;
    private final ConcurrentHashMap<Integer, DateLinie> dateLinii;
    private final MqttConnection mqtt;
    private final long periodMs = 2000;
    private volatile boolean activ = true;

    public PeriodicLini(ParkingClient.Linie linie, ParkingClient.Statie statie,
                        ConcurrentHashMap<Integer, DateLinie> dateLinii, MqttConnection mqtt) {
        this.linie = linie;
        this.statie = statie;
        this.dateLinii = dateLinii;
        this.mqtt = mqtt;
    }

    public void opreste() { activ = false; }

    @Override
    public void run() {
        long next = System.nanoTime();               // grilă absolută, fără derivă
        while (activ) {
            DateLinie v = celMaiApropiat();
            if (v != null) {
                double d = distantaMetri(v, statie);
                mqtt.publish(Config.distanceTopic(), String.format(Locale.US, "%.0f", d));
                System.out.println("\n Pozitie publicata = " + d + "m\n");
            }
            next += periodMs * 1_000_000L;
            long asteapta = (next - System.nanoTime()) / 1_000_000L;
            if (asteapta > 0) {
                try { Thread.sleep(asteapta); }
                catch (InterruptedException e) { return; }   // oprire curată
            }
        }
    }

    private DateLinie celMaiApropiat() {
        DateLinie best = null;
        double bestD = Double.MAX_VALUE;
        for (DateLinie v : dateLinii.values()) {
            if (v.routeId == null || v.routeId != linie.routeId) continue;
            double d = distantaMetri(v, statie);
            if (d < bestD) { bestD = d; best = v; }
        }
        return best;                                  // null dacă nu e niciun vehicul
    }

    public static double distantaMetri(DateLinie v, ParkingClient.Statie s) {
        double dy = (s.lat - v.lat) * 111_320;
        double dx = (s.lon - v.lon) * 111_320 * Math.cos(Math.toRadians(v.lat));
        return Math.sqrt(dx * dx + dy * dy);
    }
}