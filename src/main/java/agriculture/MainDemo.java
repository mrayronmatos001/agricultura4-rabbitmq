package agriculture;

import com.rabbitmq.client.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Random;

/**
 * Demo Integrado — executa todos os componentes em threads separadas
 * dentro de um único processo JVM.
 *
 * Útil para demonstração rápida sem precisar de múltiplos terminais.
 *
 * Execução: java -cp ... agriculture.MainDemo
 */
public class MainDemo {

    public static void main(String[] args) throws Exception {
        System.out.println("╔══════════════════════════════════════════════════╗");
        System.out.println("║    DEMO INTEGRADO — Agricultura 4.0 com RabbitMQ ║");
        System.out.println("╚══════════════════════════════════════════════════╝");
        System.out.println("Iniciando componentes...\n");
        Thread.sleep(500);

        // 1. Painel de monitoramento (subscriber + publisher de comandos)
        Thread dashboardThread = new Thread(MainDemo::runDashboard, "Dashboard");

        // 2. Atuador irrigador (subscriber)
        Thread irrigatorThread = new Thread(MainDemo::runIrrigator, "Irrigador");

        // 3. Sensores (publishers)
        Thread tempThread     = new Thread(MainDemo::runTemperatureSensor,  "Sensor-Temp");
        Thread humidityThread = new Thread(MainDemo::runHumiditySensor,     "Sensor-Umidade");

        // Inicia consumidores primeiro, depois produtores
        dashboardThread.start();
        irrigatorThread.start();
        Thread.sleep(1000); // aguarda consumers conectarem
        tempThread.start();
        humidityThread.start();

        // Aguarda threads (rodam indefinidamente)
        dashboardThread.join();
    }

    // ─── Wrappers inline para rodar em threads ──────────────────────────────

    private static void runDashboard() {
        try {
            MonitoringDashboard.main(new String[]{});
        } catch (Exception e) {
            System.err.println("[Dashboard] Erro: " + e.getMessage());
        }
    }

    private static void runIrrigator() {
        try {
            IrrigatorActuator.main(new String[]{});
        } catch (Exception e) {
            System.err.println("[Irrigador] Erro: " + e.getMessage());
        }
    }

    private static void runTemperatureSensor() {
        try {
            TemperatureSensor.main(new String[]{});
        } catch (Exception e) {
            System.err.println("[Sensor Temp] Erro: " + e.getMessage());
        }
    }

    private static void runHumiditySensor() {
        try {
            SoilHumiditySensor.main(new String[]{});
        } catch (Exception e) {
            System.err.println("[Sensor Umidade] Erro: " + e.getMessage());
        }
    }
}
