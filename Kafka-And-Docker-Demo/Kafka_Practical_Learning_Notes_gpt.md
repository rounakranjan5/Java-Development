# Apache Kafka --- Practical Learning Notes

> Practical notes for learning Kafka with Spring Boot and Docker. The
> final section documents the Razorpay course-enrollment notification
> project.

## 1. What is Apache Kafka?

Apache Kafka is a distributed event-streaming platform. Applications use
it to publish, store, and consume events without needing to communicate
directly with one another.

Example:

``` text
Payment Service  --->  Kafka  --->  Notification Service
                         |
                    Event stream
```

When a payment succeeds, the Payment Service publishes a
`PaymentSuccessful` event. The Notification Service consumes that event
and sends an email.

Kafka is useful when: - Services should communicate asynchronously. - A
producer should not need to know which services consume its events. -
Events need to be retained and consumed independently. - A system needs
to handle bursts of messages and scale consumers.

Kafka is not automatically a replacement for a database, REST APIs, or
every synchronous service call.

## 2. Core Kafka concepts

  -----------------------------------------------------------------------
  Concept                             Meaning
  ----------------------------------- -----------------------------------
  Producer                            Application that publishes records
                                      to Kafka.

  Consumer                            Application that reads records from
                                      Kafka.

  Broker                              A Kafka server that stores and
                                      serves records.

  Cluster                             One or more Kafka brokers working
                                      together.

  Topic                               Named stream/category to which
                                      records are published.

  Partition                           An ordered, append-only log within
                                      a topic.

  Offset                              Position of a record within a
                                      partition.

  Consumer group                      Consumers that cooperate to read a
                                      topic.

  Key                                 Optional record value used to
                                      determine partition placement.

  Replication                         Copies of partition data across
                                      brokers for fault tolerance.
  -----------------------------------------------------------------------

### Topic, partition, and offset

A topic can have multiple partitions:

``` text
Topic: course-enrollment-notification

Partition 0:  [offset 0] [offset 1] [offset 2] [offset 3]
Partition 1:  [offset 0] [offset 1] [offset 2]
```

Important: - Ordering is guaranteed within a partition, not across all
partitions of a topic. - A record's offset is its position in that
partition. - Records are retained according to topic retention settings;
consuming a record does not normally delete it. - A key commonly helps
send related records to the same partition.

### Consumer groups

A consumer group allows multiple consumer instances to share the work.

``` text
                 Topic: orders
                /             \
         Partition 0         Partition 1
              |                  |
        Consumer A          Consumer B
                \             /
             Group: order-workers
```

Within one consumer group, a partition is assigned to only one consumer
at a time. If a group has more consumers than partitions, some consumers
will be idle.

Different consumer groups each receive their own view of the topic and
can independently consume its records.

## 3. Kafka delivery flow

``` text
Producer application
       |
       | publish record (key + value)
       v
Kafka broker
       |
       | append record to a topic partition
       v
Consumer group
       |
       | poll records and process them
       v
Application action
```

A producer can receive an acknowledgement from Kafka. A consumer tracks
its progress using committed offsets.

Do not assume that publishing a record means the consumer has completed
its business operation. Producer acknowledgement and consumer processing
are separate steps.

## 4. Kafka and traditional REST communication

  -----------------------------------------------------------------------
  REST call                           Kafka event
  ----------------------------------- -----------------------------------
  Usually request/response            Usually asynchronous

  Caller waits for response           Producer can continue after
                                      publishing

  Caller needs the service endpoint   Producer publishes to a topic

  Often tightly coupled to            Consumer can process later, subject
  availability of receiver            to retention and availability

  Good for immediate queries/commands Good for events and asynchronous
                                      workflows
  -----------------------------------------------------------------------

Example: A frontend can use REST to create a Razorpay order. After
payment verification, the backend can publish an event to Kafka so a
separate service can send a confirmation email.

## 5. Kafka local setup using Docker Compose

This project uses a local ZooKeeper-based Confluent Kafka setup. Newer
Kafka deployments can also run in KRaft mode without ZooKeeper; the
commands below are for the existing Compose configuration.

Example Compose file:

``` yaml
version: '2.1'

services:
  zoo1:
    image: confluentinc/cp-zookeeper:7.3.2
    hostname: zoo1
    container_name: zoo1
    ports:
      - "2181:2181"
    environment:
      ZOOKEEPER_CLIENT_PORT: 2181
      ZOOKEEPER_SERVER_ID: 1
      ZOOKEEPER_SERVERS: zoo1:2888:3888

  kafka1:
    image: confluentinc/cp-kafka:7.3.2
    hostname: kafka1
    container_name: kafka1
    ports:
      - "9092:9092"
      - "29092:29092"
    environment:
      KAFKA_ADVERTISED_LISTENERS: INTERNAL://kafka1:19092,EXTERNAL://${DOCKER_HOST_IP:-127.0.0.1}:9092,DOCKER://host.docker.internal:29092
      KAFKA_LISTENER_SECURITY_PROTOCOL_MAP: INTERNAL:PLAINTEXT,EXTERNAL:PLAINTEXT,DOCKER:PLAINTEXT
      KAFKA_INTER_BROKER_LISTENER_NAME: INTERNAL
      KAFKA_ZOOKEEPER_CONNECT: "zoo1:2181"
      KAFKA_BROKER_ID: 1
      KAFKA_OFFSETS_TOPIC_REPLICATION_FACTOR: 1
      KAFKA_TRANSACTION_STATE_LOG_MIN_ISR: 1
      KAFKA_TRANSACTION_STATE_LOG_REPLICATION_FACTOR: 1
    depends_on:
      - zoo1
```

### Start the containers

Run these commands from the directory containing `docker-compose.yml`:

``` bash
docker-compose up -d
docker ps
```

To follow container logs:

``` bash
docker logs -f kafka1
docker logs -f zoo1
```

### Connect to the Kafka container

``` bash
docker exec -it kafka1 bash
```

Inside the container, Kafka CLI commands use the internal listener:

``` text
kafka1:19092
```

Applications running directly on your Windows host use:

``` text
localhost:9092
```

These addresses are not interchangeable: use the internal address from
inside the Docker network and the external address from the host.

## 6. Practical Kafka CLI commands

Run the following commands inside the Kafka container unless the command
includes `docker exec`.

### Create a topic

``` bash
kafka-topics --bootstrap-server kafka1:19092 \
  --create \
  --topic demo-topic \
  --replication-factor 1 \
  --partitions 1
```

For a single local broker, replication factor must be `1`. A replication
factor greater than the number of available brokers will fail.

### List topics

``` bash
kafka-topics --bootstrap-server kafka1:19092 --list
```

### Describe a topic

``` bash
kafka-topics --bootstrap-server kafka1:19092 \
  --describe \
  --topic demo-topic
```

This shows partition count, replication factor, leader, and replicas.

### Start a console producer

``` bash
kafka-console-producer \
  --bootstrap-server kafka1:19092 \
  --topic demo-topic
```

Type a message and press Enter:

``` text
Hello Kafka
First practical message
Kafka with Spring Boot
```

Each line is a separate record. Use `Ctrl + C` to stop the producer.

### Start a console consumer

Open another terminal:

``` bash
docker exec -it kafka1 bash
```

Then run:

``` bash
kafka-console-consumer \
  --bootstrap-server kafka1:19092 \
  --topic demo-topic \
  --from-beginning
```

`--from-beginning` asks the consumer to read retained records from the
beginning, subject to its group offsets and command options. For a fresh
console-consumer group, it will show existing records.

To stop, press `Ctrl + C`.

### Delete a topic

``` bash
kafka-topics --bootstrap-server kafka1:19092 \
  --delete \
  --topic demo-topic
```

Topic deletion is destructive. Do this only when you are sure the
records are no longer needed and the broker allows topic deletion.

## 7. Spring Boot producer

Add Spring Kafka to the producer application's `pom.xml`:

``` xml
<dependency>
    <groupId>org.springframework.kafka</groupId>
    <artifactId>spring-kafka</artifactId>
</dependency>
```

Configure the producer in `application.properties`:

``` properties
spring.kafka.bootstrap-servers=localhost:9092

spring.kafka.producer.key-serializer=org.apache.kafka.common.serialization.StringSerializer
spring.kafka.producer.value-serializer=org.springframework.kafka.support.serializer.JsonSerializer
```

A producer can inject `KafkaTemplate` and publish an object:

``` java
@Service
public class EventPublisher {

    private final KafkaTemplate<String, EnrollmentNotification> kafkaTemplate;

    public EventPublisher(
            KafkaTemplate<String, EnrollmentNotification> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publish(String topic, String key,
                        EnrollmentNotification event) {
        kafkaTemplate.send(topic, key, event)
                .whenComplete((result, exception) -> {
                    if (exception != null) {
                        // Log the failure with the exception.
                        exception.printStackTrace();
                    } else {
                        System.out.println(
                                "Published to partition "
                                + result.getRecordMetadata().partition()
                                + " at offset "
                                + result.getRecordMetadata().offset()
                        );
                    }
                });
    }
}
```

`KafkaTemplate.send()` is asynchronous. Its returned future can be
observed to determine whether the broker acknowledged the send. Do not
report a successful publish before the send has succeeded.

## 8. Spring Boot consumer

Add the same Spring Kafka dependency to the consumer application.

Example consumer properties:

``` properties
spring.kafka.bootstrap-servers=localhost:9092
spring.kafka.consumer.group-id=demo-consumer-group
spring.kafka.consumer.auto-offset-reset=earliest

spring.kafka.consumer.key-deserializer=org.apache.kafka.common.serialization.StringDeserializer
spring.kafka.consumer.value-deserializer=org.springframework.kafka.support.serializer.JsonDeserializer
spring.kafka.consumer.properties.spring.json.trusted.packages=com.example.events
spring.kafka.consumer.properties.spring.json.value.default.type=com.example.events.EnrollmentNotification
spring.kafka.consumer.properties.spring.json.use.type.headers=false
```

Example listener:

``` java
@Service
public class EventConsumer {

    @KafkaListener(topics = "demo-topic", groupId = "demo-consumer-group")
    public void consume(EnrollmentNotification event) {
        System.out.println("Received event: " + event);
    }
}
```

The producer and consumer must agree on the message schema. The fully
qualified class in `value.default.type` must match the actual
consumer-side class. Trusted packages should be as narrow as practical;
avoid `*` unless there is a deliberate reason.

## 9. JSON serialization and deserialization

A Java object is not automatically a JSON message just because it is
passed to `KafkaTemplate`. The configured serializer determines how the
value is encoded.

Producer:

``` properties
spring.kafka.producer.value-serializer=org.springframework.kafka.support.serializer.JsonSerializer
```

Consumer:

``` properties
spring.kafka.consumer.value-deserializer=org.springframework.kafka.support.serializer.JsonDeserializer
```

For a JSON event, both sides need a compatible schema: field names,
types, and structure must agree.

Example JSON:

``` json
{
  "studentName": "Ron",
  "email": "student@example.com",
  "courseId": "java",
  "courseTitle": "Java zero to hero",
  "amtInPaise": 100,
  "razorpayOrderId": "order_example",
  "razorpayPaymentId": "pay_example"
}
```

### Type headers and type mapping

Spring Kafka's JSON serializer can add Java type information in Kafka
headers. This can be useful, but producer and consumer packages may
differ.

Two common approaches:

1.  Use type headers and configure compatible type mappings on both
    sides.
2.  Disable type-header use on the consumer and configure its explicit
    default target type.

Example consumer-side approach:

``` properties
spring.kafka.consumer.properties.spring.json.use.type.headers=false
spring.kafka.consumer.properties.spring.json.value.default.type=com.example.NotificationService.model.EnrollmentNotification
```

The target class must exist at that exact package and must be compatible
with the JSON structure.

## 10. Consumer offsets and replay

Kafka consumers track offsets to remember which records have been
processed.

-   `earliest`: when the group has no committed offset, start at the
    earliest retained record.
-   `latest`: when the group has no committed offset, start with new
    records.
-   A consumer group with existing committed offsets normally resumes
    from its stored position.
-   Changing `auto-offset-reset` does not reset an existing group's
    committed offsets.

To replay records for learning, use a new consumer group ID or
deliberately reset offsets using Kafka's consumer-group tools. Be
careful: replaying events can repeat business actions such as sending
emails.

## 11. Common errors and troubleshooting

### A. Cannot connect to Kafka

Check: - Docker containers are running: `docker ps`. - Kafka is ready in
its logs: `docker logs kafka1`. - Spring Boot on the host uses
`localhost:9092`. - CLI inside the Kafka container uses `kafka1:19092`.

### B. Topic does not exist

List topics and create the required topic:

``` bash
kafka-topics --bootstrap-server kafka1:19092 --list
```

### C. Replication factor error

A single-broker local setup requires replication factor `1`. Do not
request replication factor `3` unless at least three suitable brokers
are running.

### D. JSON deserialization exception

Typical causes: - A console producer sent plain text or a number, but
the consumer expects a JSON object. - Producer and consumer event
schemas differ. - The consumer's default target class or package is
incorrect. - Type headers point to a class unavailable to the consumer.

Check the exact failing topic, partition, and offset in the exception.
In a development topic, old test records may still be present. You can
use a fresh topic or a new consumer group for a clean test. Deleting a
topic removes its data, so do not do this to production data.

### E. Consumer receives the message but no email is sent

Trace each step separately: 1. Does the listener receive the event? 2.
Does it call the email service? 3. Is the mail-enabled flag true? 4. Are
SMTP credentials available to the running process? 5. Does SMTP accept
the message? 6. Is the email in Spam or another folder?

Log exceptions with their stack traces. An SMTP success response means
the mail server accepted the message, not that it reached the inbox.

### F. Producer send fails

Observe the future returned by `KafkaTemplate.send()`. Check the
exception, broker address, serializers, topic, and connectivity. A call
to `send()` alone does not prove that the broker stored the record.

## 12. Practical project: Razorpay payment + Kafka email notification

This section documents the working course-enrollment project.

### Project goal

When a student successfully pays for a course using Razorpay,
PaymentService verifies the payment and publishes an enrollment event to
Kafka. NotificationService consumes the event and sends a confirmation
email through Gmail SMTP.

### Architecture

``` text
                  Browser / Frontend
                         |
                         | REST: create order
                         v
                  PaymentService
                         |
                         v
                      Razorpay
                         |
                         | payment result
                         v
                  Browser / Frontend
                         |
                         | REST: verify payment
                         v
                  PaymentService
                         |
                         | verify Razorpay signature
                         | build enrollment event
                         v
                Kafka topic:
       course-enrollment-notification
                         |
                         v
                NotificationService
                         |
                         v
                    EmailService
                         |
                         v
                   Gmail SMTP
                         |
                         v
                 Student's mailbox
```

### Services and local addresses

  Component                     Local address / identifier
  ----------------------------- ----------------------------------
  PaymentService                `http://localhost:8080`
  NotificationService           `http://localhost:8081`
  Kafka from Windows host       `localhost:9092`
  Kafka from inside container   `kafka1:19092`
  Kafka topic                   `course-enrollment-notification`
  Consumer group                `notificationservice`

### Step 1 --- Start Kafka and ZooKeeper

From the folder containing the project's `docker-compose.yml`:

``` bash
docker-compose up -d
docker ps
```

Confirm `kafka1` and `zoo1` are running.

### Step 2 --- Create the project topic

``` bash
docker exec -it kafka1 kafka-topics \
  --bootstrap-server kafka1:19092 \
  --create \
  --topic course-enrollment-notification \
  --replication-factor 1 \
  --partitions 1
```

If it already exists, inspect it instead:

``` bash
docker exec -it kafka1 kafka-topics \
  --bootstrap-server kafka1:19092 \
  --describe \
  --topic course-enrollment-notification
```

### Step 3 --- Configure PaymentService

Add the Spring Kafka dependency and configure:

``` properties
spring.kafka.bootstrap-servers=localhost:9092
spring.kafka.producer.key-serializer=org.apache.kafka.common.serialization.StringSerializer
spring.kafka.producer.value-serializer=org.springframework.kafka.support.serializer.JsonSerializer
spring.kafka.producer.properties.spring.json.type.mapping=enrollment:com.example.PaymentService.Model.EnrollmentNotification

app.kafka.topic=course-enrollment-notification
```

Important: use the exact package spelling and capitalization from the
actual `EnrollmentNotification` import. Java package names are
case-sensitive.

PaymentService: 1. Creates a Razorpay order. 2. Returns the order
details to the frontend. 3. Receives the Razorpay payment ID, order ID,
and signature from the frontend. 4. Verifies the signature on the
backend. 5. Creates an `EnrollmentNotification` event. 6. Publishes the
event to Kafka.

Illustrative publishing call:

``` java
kafkaTemplate.send(
    kafkaTopic,
    request.email(),
    notification
);
```

The key is the student's email in this implementation. The value is the
`EnrollmentNotification` object.

### Step 4 --- Configure NotificationService

Add the Spring Kafka dependency and configure:

``` properties
spring.kafka.bootstrap-servers=localhost:9092

spring.kafka.consumer.key-deserializer=org.apache.kafka.common.serialization.StringDeserializer
spring.kafka.consumer.value-deserializer=org.springframework.kafka.support.serializer.JsonDeserializer
spring.kafka.consumer.properties.spring.json.use.type.headers=false
spring.kafka.consumer.properties.spring.json.value.default.type=com.example.NotificationService.model.EnrollmentNotification

app.kafka.topic=course-enrollment-notification
```

The default type must match the actual `EnrollmentNotification` class in
NotificationService.

The consumer group is configured in the listener:

``` java
@KafkaListener(
    topics = "${app.kafka.topic}",
    groupId = "notificationservice"
)
public void consume(EnrollmentNotification notification) {
    emailService.sendEnrollmentEmail(notification);
}
```

### Step 5 --- Configure Gmail SMTP

Add the Spring Boot mail dependency:

``` xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-mail</artifactId>
</dependency>
```

Configure NotificationService:

``` properties
spring.mail.host=smtp.gmail.com
spring.mail.port=587
spring.mail.username=${MAIL_USERNAME}
spring.mail.password=${MAIL_PASSWORD}
spring.mail.properties.mail.smtp.auth=true
spring.mail.properties.mail.smtp.starttls.enable=true

app.mail.enabled=true
app.mail.from=${spring.mail.username}
```

Set environment variables in the environment used to launch
NotificationService:

``` text
MAIL_USERNAME=your-gmail-address
MAIL_PASSWORD=your-google-app-password
```

Use a Google App Password when required by your Google account's
security setup. Never commit the password to Git or paste it into source
code. Do not share it in logs or screenshots.

### Step 6 --- Start the Spring Boot services

Start NotificationService first, then PaymentService.

Check that both applications start without Kafka, deserialization, or
mail configuration errors.

### Step 7 --- Test the complete flow

1.  Open the frontend.
2.  Select a course and enter student details.
3.  Create the Razorpay order.
4.  Complete the test payment.
5.  Let the frontend send the payment details to `/api/payments/verify`.
6.  PaymentService verifies the signature.
7.  PaymentService publishes the enrollment event.
8.  NotificationService consumes the event.
9.  EmailService sends the confirmation email.

Expected event example:

``` json
{
  "studentName": "Ron",
  "email": "student@example.com",
  "courseId": "java",
  "courseTitle": "Java zero to hero",
  "amtInPaise": 100,
  "razorpayOrderId": "order_example",
  "razorpayPaymentId": "pay_example"
}
```

`amtInPaise` is in paise. For example, `100` paise is ₹1. The value sent
to Razorpay should remain in paise.

### Step 8 --- Verify Kafka independently (optional)

Watch the topic using a console consumer:

``` bash
docker exec -it kafka1 kafka-console-consumer \
  --bootstrap-server kafka1:19092 \
  --topic course-enrollment-notification \
  --from-beginning
```

This is useful for inspecting the event payload. Do not use a plain
console producer to send arbitrary values to this topic while
NotificationService is running: the application expects an
`EnrollmentNotification` JSON object.

### Step 9 --- Stop everything safely

Stop the Spring Boot applications using `Ctrl + C` in their terminals.

Then, from the Compose directory:

``` bash
docker-compose down
```

This stops and removes the Compose containers and network. It does not
normally remove the downloaded Docker images.

Avoid:

``` bash
docker-compose down -v
```

The `-v` option removes associated Compose volumes and may delete
persisted Kafka/ZooKeeper data.

Next time, start the infrastructure again with:

``` bash
docker-compose up -d
```

Then start NotificationService and PaymentService.

### What this project demonstrates

-   Kafka topic creation and inspection.
-   Spring Kafka producer using `KafkaTemplate`.
-   JSON serialization and deserialization.
-   Consumer listener using `@KafkaListener`.
-   Consumer groups.
-   Asynchronous communication between Spring Boot services.
-   Integration of a payment workflow with a downstream notification
    service.
-   SMTP email sending from a Kafka consumer.

## 13. Production considerations

The local learning project is a useful end-to-end demonstration, but
production systems need additional safeguards.

### Reliable payment event publishing

A payment can be saved successfully while publishing the Kafka event
fails. The reverse can also happen if the application publishes before
the database transaction is safely committed.

A common solution is the **Transactional Outbox Pattern**: 1. Save the
payment and an outbox event in the same database transaction. 2. A
separate publisher reads pending outbox records. 3. Publish them to
Kafka. 4. Mark them as published after acknowledgement. 5. Retry
failures safely.

### Idempotent consumers

Kafka delivery and application retries can cause the same event to be
processed more than once. The consumer should use a stable event ID or
payment ID to prevent sending duplicate confirmation emails.

### Error handling and retries

Production consumers should define: - Retry policy for temporary
failures. - Backoff between retries. - Dead-letter topic for messages
that repeatedly fail. - Logging and monitoring for failed records.

### Security and operations

Production deployments should also consider: - TLS and authentication
for Kafka connections. - Appropriate topic ACLs. - Multiple brokers and
suitable replication. - Monitoring consumer lag and broker health. -
Schema compatibility and event versioning. - Secret management for SMTP
and payment credentials.

A single local broker with replication factor `1` is appropriate for
this learning setup, not for production high availability.

## 14. Practice checklist

Use this checklist to confirm your understanding:

-   [ ] Explain producer, consumer, broker, topic, partition, and
    offset.
-   [ ] Create and describe a topic using Kafka CLI.
-   [ ] Send messages using the console producer.
-   [ ] Read messages using the console consumer.
-   [ ] Explain why ordering is guaranteed within a partition.
-   [ ] Explain consumer groups and partition assignment.
-   [ ] Configure a Spring Kafka producer.
-   [ ] Publish a Java object as JSON.
-   [ ] Configure a Spring Kafka consumer.
-   [ ] Explain JSON deserialization and type mapping.
-   [ ] Explain `earliest` versus `latest`.
-   [ ] Trace the Razorpay-to-Kafka-to-email project end to end.
-   [ ] Explain why idempotency, retries, and the outbox pattern matter.

## 15. Quick revision

``` text
Producer  = publishes records
Consumer  = reads records
Broker    = Kafka server
Cluster   = group of brokers
Topic     = named stream of records
Partition = ordered log within a topic
Offset    = record position in a partition
Key       = helps determine partition placement
Group     = consumers cooperating to read a topic
```

**Remember:** Kafka transports events between services. The producer
owns the decision to publish an event, and the consumer owns what it
does after receiving that event.
