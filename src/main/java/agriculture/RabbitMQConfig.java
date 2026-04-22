package agriculture;

import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;

/**
 * Configuração centralizada da conexão com o broker RabbitMQ.
 * Todos os componentes do sistema compartilham estas constantes.
 */
public class RabbitMQConfig {

    // Nome do exchange do tipo "topic" usado por todos os componentes
    public static final String EXCHANGE_NAME = "agricultura";
    public static final String EXCHANGE_TYPE = "topic";

    // Routing keys dos tópicos
    public static final String TOPIC_TEMPERATURE = "sensor.temperature";
    public static final String TOPIC_HUMIDITY    = "sensor.humidity";
    public static final String TOPIC_IRRIGATOR   = "actuator.irrigator";
    public static final String TOPIC_ALL_SENSORS = "sensor.*";

    // Limiar de umidade (%) abaixo do qual o irrigador é acionado
    public static final double HUMIDITY_THRESHOLD = 30.0;

    /**
     * Cria e retorna uma conexão com o RabbitMQ local (padrão Docker).
     */
    public static Connection createConnection() throws Exception {
        ConnectionFactory factory = new ConnectionFactory();
        factory.setHost("localhost");
        factory.setPort(5672);
        factory.setUsername("guest");
        factory.setPassword("guest");
        return factory.newConnection();
    }
}
