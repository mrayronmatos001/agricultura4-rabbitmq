package agriculture;

import com.rabbitmq.client.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Painel de Monitoramento Agrícola (terminal).
 *
 * - Assina "sensor.*" → recebe leituras de temperatura e umidade.
 * - Exibe os dados no terminal em tempo real.
 * - Quando umidade < 30%, publica automaticamente um comando
 *   no tópico "actuator.irrigator".
 *
 * Execução: java -cp ... agriculture.MonitoringDashboard
 */
public class MonitoringDashboard {

    private static Channel publishChannel;
    private static final DateTimeFormatter fmt =
            DateTimeFormatter.ofPattern("HH:mm:ss");

    // Evita spam de comandos repetidos enquanto umidade permanece baixa
    private static long lastIrrigationCmd = 0;
    private static final long IRRIGATION_COOLDOWN_MS = 15_000; // 15s entre comandos

    public static void main(String[] args) throws Exception {
        printBanner();

        Connection connection = RabbitMQConfig.createConnection();
        Channel subscribeChannel = connection.createChannel();
        publishChannel          = connection.createChannel();

        // Declara o exchange em ambos os canais
        subscribeChannel.exchangeDeclare(
            RabbitMQConfig.EXCHANGE_NAME, RabbitMQConfig.EXCHANGE_TYPE, true);
        publishChannel.exchangeDeclare(
            RabbitMQConfig.EXCHANGE_NAME, RabbitMQConfig.EXCHANGE_TYPE, true);

        // Fila exclusiva que recebe todos os tópicos "sensor.*"
        String queueName = subscribeChannel.queueDeclare().getQueue();
        subscribeChannel.queueBind(
            queueName, RabbitMQConfig.EXCHANGE_NAME, RabbitMQConfig.TOPIC_ALL_SENSORS);

        System.out.println("[" + now() + "] Dashboard conectado. Aguardando dados dos sensores...\n");

        DeliverCallback deliverCallback = (consumerTag, delivery) -> {
            String message    = new String(delivery.getBody(), "UTF-8");
            String routingKey = delivery.getEnvelope().getRoutingKey();

            if (routingKey.equals(RabbitMQConfig.TOPIC_TEMPERATURE)) {
                double value = extractDouble(message, "value");
                System.out.printf("[%s] 🌡  Temperatura : %.1f°C%n", now(), value);

            } else if (routingKey.equals(RabbitMQConfig.TOPIC_HUMIDITY)) {
                double value = extractDouble(message, "value");
                String status = value < RabbitMQConfig.HUMIDITY_THRESHOLD ? "⚠  CRÍTICA" : "OK";
                System.out.printf("[%s] 💧 Umidade Solo: %.1f%%  [%s]%n", now(), value, status);

                if (value < RabbitMQConfig.HUMIDITY_THRESHOLD) {
                    triggerIrrigationIfCooldownPassed(value);
                }
            }
        };

        subscribeChannel.basicConsume(queueName, true, deliverCallback, tag -> {});

        while (!Thread.currentThread().isInterrupted()) {
            Thread.sleep(500);
        }
    }

    // ─── helpers ────────────────────────────────────────────────────────────

    private static void triggerIrrigationIfCooldownPassed(double humidity) {
        long now = System.currentTimeMillis();
        if (now - lastIrrigationCmd < IRRIGATION_COOLDOWN_MS) {
            return; // ainda em cooldown
        }
        lastIrrigationCmd = now;

        try {
            String timestamp = LocalDateTime.now()
                    .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            String command = String.format(
                "{\"command\":\"IRRIGATE\",\"duration\":30," +
                "\"reason\":\"low_humidity\",\"humidity\":%.1f,\"timestamp\":\"%s\"}",
                humidity, timestamp
            );

            publishChannel.basicPublish(
                RabbitMQConfig.EXCHANGE_NAME,
                RabbitMQConfig.TOPIC_IRRIGATOR,
                null,
                command.getBytes("UTF-8")
            );

            System.out.printf(
                "[%s] >>> Comando de irrigação enviado! (umidade=%.1f%%)%n%n",
                now(), humidity);

        } catch (Exception e) {
            System.err.println("Erro ao enviar comando de irrigação: " + e.getMessage());
        }
    }

    private static double extractDouble(String json, String field) {
        try {
            int idx   = json.indexOf("\"" + field + "\":");
            if (idx == -1) return 0.0;
            int start = idx + field.length() + 3;
            int end   = json.indexOf(",", start);
            if (end == -1) end = json.indexOf("}", start);
            return Double.parseDouble(json.substring(start, end).trim());
        } catch (Exception e) {
            return 0.0;
        }
    }

    private static String now() {
        return LocalDateTime.now().format(fmt);
    }

    private static void printBanner() {
        System.out.println("╔═══════════════════════════════════════════════╗");
        System.out.println("║     PAINEL DE MONITORAMENTO AGRÍCOLA 4.0      ║");
        System.out.println("║             UFRN – Sistemas Distribuídos      ║");
        System.out.println("╠═══════════════════════════════════════════════╣");
        System.out.printf( "║  Exchange  : %-32s║%n", RabbitMQConfig.EXCHANGE_NAME);
        System.out.printf( "║  Assinando : %-32s║%n", RabbitMQConfig.TOPIC_ALL_SENSORS);
        System.out.printf( "║  Limiar    : umidade < %.0f%%                    ║%n",
                           RabbitMQConfig.HUMIDITY_THRESHOLD);
        System.out.println("╚═══════════════════════════════════════════════╝");
        System.out.println();
    }
}
