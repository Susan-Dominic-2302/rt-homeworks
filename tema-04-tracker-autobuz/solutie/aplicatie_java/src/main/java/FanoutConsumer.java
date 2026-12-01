import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.*;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeoutException;

public class FanoutConsumer implements Runnable {
    private static final String EXCHANGE_NAME = "cluj.vehicles";
    public ConcurrentHashMap<Integer,DateLinie> dateLinii;

    public FanoutConsumer(ConcurrentHashMap<Integer,DateLinie> dateLinii){
        this.dateLinii=dateLinii;
    }

    public static void main(String[] argv) throws Exception {
//        if (argv.length < 1) {
//            System.err.println("Usage: FanoutConsumer <queue_name>");
//            System.exit(1);
//        }
//
//        String queueName = argv[0]; // Queue name is passed as a parameter

        String queueName = "queue-1711-susan-dominic"; // Queue name is passed as a parameter

        ConnectionFactory factory = new ConnectionFactory();
        factory.setHost("control.aut.utcluj.ro");
        factory.setPort(11156);
        factory.setUsername("student");
        factory.setPassword("student123");
        Connection connection = factory.newConnection();
        Channel channel = connection.createChannel();

        // Declare the exchange
        channel.exchangeDeclare(EXCHANGE_NAME, "fanout");

        // Declare a persistent queue with the given name
        channel.queueDeclare(queueName, true, false, false, null);

        // Bind the queue to the exchange
        channel.queueBind(queueName, EXCHANGE_NAME, "");

        System.out.println(" [*] Waiting for messages on queue: " + queueName);

        // Set up the delivery callback
        DeliverCallback deliverCallback = (consumerTag, delivery) -> {
            String message = new String(delivery.getBody(), "UTF-8");
            ObjectMapper mapper = new ObjectMapper();
            DateLinie linie = mapper.readValue(message, DateLinie.class);
            System.out.println(" [x] Received in " + queueName + ": '" + linie.toString() + "'");
        };

        // Start consuming messages
        channel.basicConsume(queueName, true, deliverCallback, consumerTag -> {        });

    }

    @Override
    public void run() {
//        if (argv.length < 1) {
//            System.err.println("Usage: FanoutConsumer <queue_name>");
//            System.exit(1);
//        }
//
//        String queueName = argv[0]; // Queue name is passed as a parameter

        String queueName = "queue-1711-susan-dominic"; // Queue name is passed as a parameter

        ConnectionFactory factory = new ConnectionFactory();
        factory.setHost("control.aut.utcluj.ro");
        factory.setPort(11156);
        factory.setUsername("student");
        factory.setPassword("student123");
        Connection connection = null;
        try {
            connection = factory.newConnection();

        Channel channel = connection.createChannel();

        // Declare the exchange
        channel.exchangeDeclare(EXCHANGE_NAME, "fanout");

        // Declare a persistent queue with the given name
        channel.queueDeclare(queueName, true, false, false, null);

        // Bind the queue to the exchange
        channel.queueBind(queueName, EXCHANGE_NAME, "");

        System.out.println(" [*] Waiting for messages on queue: " + queueName);

        // Set up the delivery callback
        DeliverCallback deliverCallback = (consumerTag, delivery) -> {
            String message = new String(delivery.getBody(), "UTF-8");
            ObjectMapper mapper = new ObjectMapper();
            DateLinie linie = mapper.readValue(message, DateLinie.class);
            //dateLinii.put(linie.routeId,linie);
            dateLinii.put(linie.id, linie);
            System.out.println(" [x] Received in " + queueName + ": '" + linie.toString() + "'");
        };

        // Start consuming messages
        channel.basicConsume(queueName, true, deliverCallback, consumerTag -> {        });
        } catch (IOException e) {
            throw new RuntimeException(e);
        } catch (TimeoutException e) {
            throw new RuntimeException(e);
        }
    }
}

