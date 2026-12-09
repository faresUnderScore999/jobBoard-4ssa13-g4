# RabbitMQ Server

This directory contains the RabbitMQ message broker setup for the Job Board microservices project.

## Services

- **rabbitmq** — RabbitMQ message broker with management UI

## Ports

| Service | Port | Description |
|---------|------|-------------|
| AMQP    | 5672 | Client connections (producers/consumers) |
| Management | 15672 | Web management UI |

## Default Credentials

| Username | Password |
|----------|----------|
| guest    | guest    |

> ⚠️ The `guest` user can only connect via `localhost` by default. For remote connections, create a dedicated user.

## Getting Started

### Prerequisites

- [Docker](https://docs.docker.com/get-docker/)
- [Docker Compose](https://docs.docker.com/compose/install/)

### Start RabbitMQ

```bash
cd /home/yamaha/Desktop/jobBoard-4ssa13-g4/Backend/RabbitMQ
docker compose up -d
```

### Stop RabbitMQ

```bash
docker compose down
```

### Stop and Remove Volumes (⚠️ deletes all data)

```bash
docker compose down -v
```

### View Logs

```bash
docker compose logs -f rabbitmq
```

### Management UI

Open the RabbitMQ management dashboard in your browser:

```
http://localhost:15672
```

Log in with the credentials from the `.env` file (default: `guest` / `guest`).

## Connecting from Spring Boot

Add the AMQP starter to your service's `pom.xml`:

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-amqp</artifactId>
</dependency>
```

Configure the connection in `application.properties`:

```properties
spring.rabbitmq.host=localhost
spring.rabbitmq.port=5672
spring.rabbitmq.username=guest
spring.rabbitmq.password=guest
```

## Volume

RabbitMQ data is persisted in the `rabbitmq_data` Docker volume so queues and messages survive container restarts.
