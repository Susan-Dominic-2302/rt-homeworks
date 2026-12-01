import java.util.concurrent.BlockingQueue;

public class AscultaComanda implements Runnable {

    private final BlockingQueue<String> inbox;
    private final AplicatieJava app;

    public AscultaComanda(BlockingQueue<String> inbox, AplicatieJava app) {
        this.inbox = inbox;
        this.app = app;
    }

    @Override
    public void run() {
        while (true) {
            try {
                String msg = inbox.take();
                System.out.println("Comanda primita: " + msg);
                if ("PRESSED".equalsIgnoreCase(msg.trim())) {
                    app.opresteMonitorizarea();
                }
            } catch (InterruptedException e) {
                return;
            }
        }
    }
}