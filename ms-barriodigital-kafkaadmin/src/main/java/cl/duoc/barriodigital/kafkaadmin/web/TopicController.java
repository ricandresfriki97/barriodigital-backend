package cl.duoc.barriodigital.kafkaadmin.web;

import cl.duoc.barriodigital.kafkaadmin.dto.AddPartitionsRequest;
import cl.duoc.barriodigital.kafkaadmin.dto.CreateTopicRequest;
import cl.duoc.barriodigital.kafkaadmin.dto.UpdateTopicConfigRequest;
import cl.duoc.barriodigital.kafkaadmin.service.KafkaAdminService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/kafka")
@RequiredArgsConstructor
public class TopicController {

    private final KafkaAdminService service;

    @GetMapping("/cluster")
    public Map<String, Object> cluster() {
        return service.cluster();
    }

    @GetMapping("/topics")
    public List<Map<String, Object>> listar() {
        return service.listTopics();
    }

    @GetMapping("/topics/{name}")
    public Map<String, Object> consultar(@PathVariable String name) {
        return service.describeTopic(name);
    }

    @PostMapping("/topics")
    public ResponseEntity<Map<String, Object>> crear(@Valid @RequestBody CreateTopicRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createTopic(request));
    }

    @GetMapping("/topics/{name}/configs")
    public Map<String, Object> configuraciones(@PathVariable String name) {
        return service.getConfigs(name);
    }

    @PutMapping("/topics/{name}/configs")
    public Map<String, Object> modificarConfiguraciones(@PathVariable String name,
                                                        @Valid @RequestBody UpdateTopicConfigRequest request) {
        return service.updateConfigs(name, request);
    }

    @PutMapping("/topics/{name}/partitions")
    public Map<String, Object> aumentarParticiones(@PathVariable String name,
                                                   @Valid @RequestBody AddPartitionsRequest request) {
        return service.addPartitions(name, request.totalPartitions());
    }

    @GetMapping("/topics/{name}/offsets")
    public Map<String, Object> offsets(@PathVariable String name) {
        return service.topicOffsets(name);
    }

    @DeleteMapping("/topics/{name}")
    public ResponseEntity<Void> eliminar(@PathVariable String name) {
        service.deleteTopic(name);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/topics/functional/ensure")
    public List<Map<String, Object>> asegurarFuncionales() {
        return service.ensureFunctionalTopics();
    }
}
