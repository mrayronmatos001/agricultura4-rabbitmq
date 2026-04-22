package agriculture;

import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Random;

/**
 * Sensor Virtual de Umidade do Solo.
 *
 * Simula leituras de umidade do solo entre 10% e 80%,
 * publicando uma mensagem a cada 4 segundos no tópico "sensor.humidity".
 *
 * Quando a umidade está abaixo de 30%, o MonitoringDashboard
 * aciona automaticamente o irrigador.
 *
 * Execução: java -cp ... agriculture.SoilHumiditySensor
 */
public class SoilHumiditySensor {

    private static final Random random = new Random();
    private static final DateTimeFormatter fmt =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public static void main(String[] args) throws Exception {
        System.out.println("┌─────────────────────────────────────────┐");
        System.out.println("│    SENSOR DE UMIDADE DO SOLO INICIADO   │");
        System.out.println("│  Tópico: " + RabbitMQConfig.TOPIC_HUMIDITY + "               │");
        System.out.println("│  Intervalo: 4 segundos                  │");
        System.out.println("│  Limiar p/ irrigação: < 30%             │");
        System.out.println("└─────────────────────────────────────────┘");

        try (Connection connection = RabbitMQConfig.createConnection();
             Channel channel = connection.createChannel()) {

            channel.exchangeDeclare(
                RabbitMQConfig.EXCHANGE_NAME,
                RabbitMQConfig.EXCHANGE_TYPE,
                true
            );

            while (true) {
                // Gera valor tendendo a ficar abaixo do limiar com ~40% de probabilidade
                double humidity = 10.0 + random.nextDouble() * 70.0; // 10–80 %
                String timestamp = LocalDateTime.now().format(fmt);

                String message = String.format(
                    "{\"sensor\":\"humidity\",\"value\":%.1f,\"unit\":\"%%\",\"timestamp\":\"%s\"}",
                    humidity, timestamp
                );

                channel.basicPublish(
                    RabbitMQConfig.EXCHANGE_NAME,
                    RabbitMQConfig.TOPIC_HUMIDITY,
                    null,
                    message.getBytes("UTF-8")
                );

                String alerta = humidity < RabbitMQConfig.HUMIDITY_THRESHOLD ? "  ⚠ BAIXA!" : "";
                System.out.printf("[%s] Umidade publicada: %.1f%%%s%n",
                    LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")),
                    humidity, alerta);

                Thread.sleep(4000);
            }
        }
    }
}
