package agriculture;

import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Random;

/**
 * Sensor Virtual de Temperatura.
 *
 * Simula leituras de temperatura do ambiente entre 20°C e 40°C,
 * publicando uma mensagem a cada 3 segundos no tópico "sensor.temperature".
 *
 * Execução: java -cp ... agriculture.TemperatureSensor
 */
public class TemperatureSensor {

    private static final Random random = new Random();
    private static final DateTimeFormatter fmt =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public static void main(String[] args) throws Exception {
        System.out.println("┌─────────────────────────────────────────┐");
        System.out.println("│      SENSOR DE TEMPERATURA INICIADO     │");
        System.out.println("│  Tópico: " + RabbitMQConfig.TOPIC_TEMPERATURE + "             │");
        System.out.println("│  Intervalo: 3 segundos                  │");
        System.out.println("└─────────────────────────────────────────┘");

        try (Connection connection = RabbitMQConfig.createConnection();
             Channel channel = connection.createChannel()) {

            // Declara o exchange (cria se não existir, idempotente)
            channel.exchangeDeclare(
                RabbitMQConfig.EXCHANGE_NAME,
                RabbitMQConfig.EXCHANGE_TYPE,
                true  // durable
            );

            while (true) {
                double temperature = 20.0 + random.nextDouble() * 20.0; // 20–40 °C
                String timestamp = LocalDateTime.now().format(fmt);

                String message = String.format(
                    "{\"sensor\":\"temperature\",\"value\":%.1f,\"unit\":\"C\",\"timestamp\":\"%s\"}",
                    temperature, timestamp
                );

                channel.basicPublish(
                    RabbitMQConfig.EXCHANGE_NAME,
                    RabbitMQConfig.TOPIC_TEMPERATURE,
                    null,
                    message.getBytes("UTF-8")
                );

                System.out.printf("[%s] Temperatura publicada: %.1f°C%n",
                    LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")),
                    temperature);

                Thread.sleep(3000);
            }
        }
    }
}
