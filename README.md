# Agricultura 4.0 — Comunicação Indireta com RabbitMQ

**Disciplina:** Sistemas Distribuídos  
**UFRN — Escola Agrícola de Jundiaí**

---

## Descrição

Simulação de um ambiente de Agricultura 4.0 utilizando comunicação indireta baseada em
**RabbitMQ** com um **topic exchange**. O sistema é composto por:

| Componente              | Tipo       | Tópico AMQP          |
|-------------------------|------------|----------------------|
| Sensor de Temperatura   | Publisher  | `sensor.temperature` |
| Sensor de Umidade       | Publisher  | `sensor.humidity`    |
| Painel de Monitoramento | Sub + Pub  | `sensor.*`           |
| Irrigador Virtual       | Subscriber | `actuator.irrigator` |

### Fluxo de dados
```
TemperatureSensor  ──sensor.temperature──┐
                                          ├──► MonitoringDashboard
SoilHumiditySensor ──sensor.humidity─────┘         │
                                                     │ (umidade < 30%)
                                                     ▼
                                         IrrigatorActuator
                                         ◄──actuator.irrigator──
```

---

## Pré-requisitos

- Java 11+
- Maven 3.6+
- Docker (para o RabbitMQ)

---

## 1. Subir o RabbitMQ via Docker

```ps1
docker run -d --name rabbitmq `
  -p 5672:5672 `
  -p 15672:15672 `
  rabbitmq:3-management
```

Acesse o painel web em: http://localhost:15672  
Login: `guest` / Senha: `guest`

---

## 2. Compilar o projeto

```ps1
cd agricultura4.0
mvn clean package -q
```

Isso gera `target/agricultura4.0-1.0-SNAPSHOT.jar` e copia as dependências para `target/libs/`.

---

## 3. Executar

### Opção A — Demo integrado (1 terminal, todos os componentes)

```bash
java -cp "target/agricultura4.0-1.0-SNAPSHOT.jar;target/libs/*" agriculture.MainDemo
```

### Opção B — Terminais separados (mais realista para o vídeo)

**Terminal 1 — Painel de Monitoramento**
```bash
java -cp "target/agricultura4.0-1.0-SNAPSHOT.jar:target/libs/*" \
     agriculture.MonitoringDashboard
```

**Terminal 2 — Irrigador**
```bash
java -cp "target/agricultura4.0-1.0-SNAPSHOT.jar:target/libs/*" \
     agriculture.IrrigatorActuator
```

**Terminal 3 — Sensor de Temperatura**
```bash
java -cp "target/agricultura4.0-1.0-SNAPSHOT.jar:target/libs/*" \
     agriculture.TemperatureSensor
```

**Terminal 4 — Sensor de Umidade**
```bash
java -cp "target/agricultura4.0-1.0-SNAPSHOT.jar:target/libs/*" \
     agriculture.SoilHumiditySensor
```

> **Windows:** substitua `:` por `;` no classpath.

---

## 4. Comportamento esperado

- A cada **3 segundos** o sensor de temperatura publica uma leitura (20–40°C).
- A cada **4 segundos** o sensor de umidade publica uma leitura (10–80%).
- O painel exibe todas as leituras em tempo real.
- Quando umidade < **30%**, o painel publica um comando de irrigação.
- O irrigador recebe o comando e simula a operação por 30 segundos.
- Um cooldown de **15 segundos** evita spam de comandos.

---

## Tecnologias utilizadas

- **Java 11** — linguagem principal
- **RabbitMQ 3** — broker de mensagens AMQP
- **amqp-client 5.20** — biblioteca Java para RabbitMQ
- **Docker** — container do broker
- **Maven** — gerenciamento de dependências

---

## Estrutura do projeto

```
agricultura4.0/
├── pom.xml
├── README.md
└── src/main/java/agriculture/
    ├── RabbitMQConfig.java       # Configuração centralizada
    ├── TemperatureSensor.java    # Sensor virtual de temperatura
    ├── SoilHumiditySensor.java   # Sensor virtual de umidade do solo
    ├── IrrigatorActuator.java    # Atuador virtual de irrigação
    ├── MonitoringDashboard.java  # Painel de monitoramento (terminal)
    └── MainDemo.java             # Demo integrado (todos em threads)
```
