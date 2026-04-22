package agriculture;

import com.rabbitmq.client.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Atuador Virtual de Irrigação.
 *
 * Assina o tópico "actuator.irrigator" e, ao receber um comando,
 * simula a ativação do sistema de irrigação por N segundos.
 *
 * Execução: java -cp ... agriculture.IrrigatorActuator
 */
public class IrrigatorActuator {

    private static final DateTimeFormatter fmt =
            DateTimeFormatter.ofPattern("HH:mm:ss");

    public static void main(String[] args) throws Exception {
        System.out.println("┌─────────────────────────────────────────┐");
        System.out.println("│        IRRIGADOR VIRTUAL INICIADO       │");
        System.out.println("│  Tópico: " + RabbitMQConfig.TOPIC_IRRIGATOR + "          │");
        System.out.println("│  Aguardando comandos do dashboard...    │");
        System.out.println("└─────────────────────────────────────────┘");

        Connection connection = RabbitMQConfig.createConnection();
        Channel channel = connection.createChannel();

        channel.exchangeDeclare(
            RabbitMQConfig.EXCHANGE_NAME,
            RabbitMQConfig.EXCHANGE_TYPE,
            true
        );

        // Fila exclusiva e temporária para este consumidor
        String queueName = channel.queueDeclare().getQueue();
        channel.queueBind(queueName, RabbitMQConfig.EXCHANGE_NAME, RabbitMQConfig.TOPIC_IRRIGATOR);

        System.out.println("[" + LocalDateTime.now().format(fmt) + "] Conectado ao broker. Ouvindo...\n");

        DeliverCallback deliverCallback = (consumerTag, delivery) -> {
            String message = new String(delivery.getBody(), "UTF-8");
            String now = LocalDateTime.now().format(fmt);

            // Extrai duração e umidade do JSON simples
            int duration = extractInt(message, "duration", 30);
            double humidity = extractDouble(message, "humidity", 0.0);

            System.out.println("╔══════════════════════════════════════════╗");
            System.out.println("║           IRRIGADOR ATIVADO!             ║");
            System.out.printf( "║  Horário  : %-29s║%n", now);
            System.out.printf( "║  Umidade  : %-28s║%n", String.format("%.1f%%", humidity));
            System.out.printf( "║  Duração  : %-28s║%n", duration + " segundos");
            System.out.println("╚══════════════════════════════════════════╝");

            // Simula irrigação
            try {
                System.out.println("  → Irrigando por " + duration + "s...");
                Thread.sleep(duration * 100L); // simulado em 1/10 do tempo real
                System.out.println("  → Irrigação concluída!\n");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        };

        channel.basicConsume(queueName, true, deliverCallback, consumerTag -> {});

        // Mantém o processo vivo aguardando mensagens
        while (!Thread.currentThread().isInterrupted()) {
            Thread.sleep(500);
        }
    }

    /** Extrai um int de um campo JSON simples: "campo":valor */
    private static int extractInt(String json, String field, int defaultVal) {
        try {
            int idx = json.indexOf("\"" + field + "\":");
            if (idx == -1) return defaultVal;
            int start = idx + field.length() + 3;
            int end = json.indexOf(",", start);
            if (end == -1) end = json.indexOf("}", start);
            return Integer.parseInt(json.substring(start, end).trim());
        } catch (Exception e) {
            return defaultVal;
        }
    }

    /** Extrai um double de um campo JSON simples: "campo":valor */
    private static double extractDouble(String json, String field, double defaultVal) {
        try {
            int idx = json.indexOf("\"" + field + "\":");
            if (idx == -1) return defaultVal;
            int start = idx + field.length() + 3;
            int end = json.indexOf(",", start);
            if (end == -1) end = json.indexOf("}", start);
            return Double.parseDouble(json.substring(start, end).trim());
        } catch (Exception e) {
            return defaultVal;
        }
    }
}
