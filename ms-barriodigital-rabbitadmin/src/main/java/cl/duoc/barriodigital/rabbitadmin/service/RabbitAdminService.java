package cl.duoc.barriodigital.rabbitadmin.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Administración del clúster RabbitMQ.
 *  - Crear / eliminar: RabbitAdmin (protocolo AMQP).
 *  - Listar / consultar estado: API HTTP de RabbitMQ Management.
 * La topología funcional (colas, DLQ y exchanges del sistema) está protegida contra eliminación.
 */
@Slf4j
@Service
public class RabbitAdminService {

    private static final String VHOST = "%2F";   // vhost por defecto "/"
    private static final String DLX = "dlx.direct";

    private final RabbitAdmin rabbitAdmin;
    private final RestClient management;
    private final String managementUrl;
    private final Set<String> colasProtegidas;
    private final Set<String> exchangesProtegidos;

    public RabbitAdminService(RabbitAdmin rabbitAdmin,
                              @Value("${app.rabbit.management-url}") String managementUrl,
                              @Value("${spring.rabbitmq.username}") String user,
                              @Value("${spring.rabbitmq.password}") String password,
                              @Value("${app.rabbit.protected-queues}") String colas,
                              @Value("${app.rabbit.protected-exchanges}") String exchanges) {
        this.rabbitAdmin = rabbitAdmin;
        this.managementUrl = managementUrl.replaceAll("/+$", "");
        this.management = RestClient.builder()
                .defaultHeaders(h -> h.setBasicAuth(user, password))
                .build();
        this.colasProtegidas = Set.of(colas.split(","));
        this.exchangesProtegidos = Set.of(exchanges.split(","));
    }

    // ---------------- Clúster ----------------

    public Map<String, Object> cluster() {
        Map<?, ?> overview = get("/api/overview", Map.class);
        List<?> nodos = get("/api/nodes", List.class);
        List<Map<String, Object>> resumen = new ArrayList<>();
        for (Object o : nodos) {
            Map<?, ?> n = (Map<?, ?>) o;
            resumen.add(Map.of("name", String.valueOf(n.get("name")), "running", Boolean.TRUE.equals(n.get("running"))));
        }
        return Map.of("clusterName", String.valueOf(overview.get("cluster_name")),
                "rabbitmqVersion", String.valueOf(overview.get("rabbitmq_version")),
                "nodes", resumen);
    }

    // ---------------- Colas ----------------

    public List<Map<String, Object>> listarColas() {
        List<Map<String, Object>> salida = new ArrayList<>();
        for (Object o : get("/api/queues/" + VHOST, List.class)) {
            Map<?, ?> q = (Map<?, ?>) o;
            Map<String, Object> fila = new LinkedHashMap<>();
            fila.put("name", q.get("name"));
            fila.put("type", q.get("type"));
            fila.put("messages", q.get("messages"));
            fila.put("consumers", q.get("consumers"));
            Map<?, ?> args = (Map<?, ?>) q.get("arguments");
            fila.put("deadLetterExchange", args == null ? null : args.get("x-dead-letter-exchange"));
            fila.put("deadLetterRoutingKey", args == null ? null : args.get("x-dead-letter-routing-key"));
            salida.add(fila);
        }
        return salida;
    }

    public Map<String, Object> crearCola(String nombre, String tipo, boolean conDlq) {
        if (nombre.startsWith("amq.")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El prefijo amq. está reservado por RabbitMQ");
        }
        if (rabbitAdmin.getQueueProperties(nombre) != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La cola ya existe: " + nombre);
        }
        boolean quorum = !"classic".equals(tipo);
        QueueBuilder builder = QueueBuilder.durable(nombre);
        if (quorum) {
            builder.quorum();
        }
        if (conDlq) {
            // Cola principal -> (rechazada) -> dlx.direct -> <nombre>.dlq
            rabbitAdmin.declareExchange(new DirectExchange(DLX, true, false));
            Queue dlq = quorum ? QueueBuilder.durable(nombre + ".dlq").quorum().build()
                    : QueueBuilder.durable(nombre + ".dlq").build();
            rabbitAdmin.declareQueue(dlq);
            rabbitAdmin.declareBinding(BindingBuilder.bind(dlq).to(new DirectExchange(DLX)).with(nombre + ".dlq"));
            builder.deadLetterExchange(DLX).deadLetterRoutingKey(nombre + ".dlq");
        }
        rabbitAdmin.declareQueue(builder.build());
        log.info("RabbitAdmin: cola '{}' creada (tipo={}, DLQ={})", nombre, quorum ? "quorum" : "classic", conDlq);
        return Map.of("name", nombre, "type", quorum ? "quorum" : "classic", "durable", true,
                "deadLetterQueue", conDlq ? nombre + ".dlq" : "ninguna");
    }

    public void eliminarCola(String nombre) {
        if (colasProtegidas.contains(nombre)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cola funcional protegida: " + nombre);
        }
        if (rabbitAdmin.getQueueProperties(nombre) == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "La cola no existe: " + nombre);
        }
        rabbitAdmin.deleteQueue(nombre);
        log.info("RabbitAdmin: cola '{}' eliminada", nombre);
    }

    // ---------------- Exchanges ----------------

    public List<Map<String, Object>> listarExchanges() {
        List<Map<String, Object>> salida = new ArrayList<>();
        for (Object o : get("/api/exchanges/" + VHOST, List.class)) {
            Map<?, ?> e = (Map<?, ?>) o;
            String nombre = String.valueOf(e.get("name"));
            if (nombre.isEmpty() || nombre.startsWith("amq.")) {
                continue;   // se omiten los exchanges internos de RabbitMQ
            }
            salida.add(Map.of("name", nombre, "type", String.valueOf(e.get("type")),
                    "durable", Boolean.TRUE.equals(e.get("durable"))));
        }
        return salida;
    }

    public Map<String, Object> crearExchange(String nombre, String tipo) {
        if (nombre.startsWith("amq.")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El prefijo amq. está reservado por RabbitMQ");
        }
        if (existeExchange(nombre)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El exchange ya existe: " + nombre);
        }
        Exchange exchange = new ExchangeBuilder(nombre, tipo).durable(true).build();
        rabbitAdmin.declareExchange(exchange);
        log.info("RabbitAdmin: exchange '{}' creado (tipo={})", nombre, tipo);
        return Map.of("name", nombre, "type", tipo, "durable", true);
    }

    public void eliminarExchange(String nombre) {
        if (exchangesProtegidos.contains(nombre)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Exchange funcional protegido: " + nombre);
        }
        if (!existeExchange(nombre)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "El exchange no existe: " + nombre);
        }
        rabbitAdmin.deleteExchange(nombre);
        log.info("RabbitAdmin: exchange '{}' eliminado", nombre);
    }

    // ---------------- Bindings ----------------

    public List<Map<String, Object>> listarBindings() {
        List<Map<String, Object>> salida = new ArrayList<>();
        for (Object o : get("/api/bindings/" + VHOST, List.class)) {
            Map<?, ?> b = (Map<?, ?>) o;
            String origen = String.valueOf(b.get("source"));
            if (origen.isEmpty()) {
                continue;   // binding implícito al exchange por defecto
            }
            salida.add(Map.of("exchange", origen, "destination", String.valueOf(b.get("destination")),
                    "destinationType", String.valueOf(b.get("destination_type")),
                    "routingKey", String.valueOf(b.get("routing_key"))));
        }
        return salida;
    }

    public Map<String, Object> crearBinding(String exchange, String cola, String routingKey) {
        if (!existeExchange(exchange)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "El exchange no existe: " + exchange);
        }
        if (rabbitAdmin.getQueueProperties(cola) == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "La cola no existe: " + cola);
        }
        rabbitAdmin.declareBinding(new Binding(cola, Binding.DestinationType.QUEUE, exchange, routingKey, null));
        log.info("RabbitAdmin: binding creado {} --[{}]--> {}", exchange, routingKey, cola);
        return Map.of("exchange", exchange, "queue", cola, "routingKey", routingKey);
    }

    public void eliminarBinding(String exchange, String cola, String routingKey) {
        if (exchangesProtegidos.contains(exchange) && colasProtegidas.contains(cola)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Binding funcional protegido");
        }
        rabbitAdmin.removeBinding(new Binding(cola, Binding.DestinationType.QUEUE, exchange, routingKey, null));
        log.info("RabbitAdmin: binding eliminado {} --[{}]--> {}", exchange, routingKey, cola);
    }

    // ---------------- Apoyo ----------------

    private boolean existeExchange(String nombre) {
        try {
            management.get().uri(url("/api/exchanges/" + VHOST + "/" + nombre)).retrieve().toBodilessEntity();
            return true;
        } catch (HttpClientErrorException.NotFound e) {
            return false;
        }
    }

    /** URI ya armada: así "%2F" (el vhost "/") no se vuelve a codificar. Los nombres vienen validados (sin caracteres raros). */
    private URI url(String path) {
        return URI.create(managementUrl + path);
    }

    private <T> T get(String path, Class<T> tipo) {
        try {
            return management.get().uri(url(path)).retrieve().body(tipo);
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "No se pudo consultar RabbitMQ Management: " + e.getMessage());
        }
    }
}
