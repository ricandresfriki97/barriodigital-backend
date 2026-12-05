package cl.duoc.barriodigital.kafkaadmin.web;

import cl.duoc.barriodigital.kafkaadmin.service.KafkaAdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/kafka/consumer-groups")
@RequiredArgsConstructor
public class ConsumerGroupController {

    private final KafkaAdminService service;

    @GetMapping
    public List<Map<String, Object>> listar() {
        return service.listGroups();
    }

    @GetMapping("/{groupId}")
    public Map<String, Object> consultar(@PathVariable String groupId) {
        return service.describeGroup(groupId);
    }

    @GetMapping("/{groupId}/lag")
    public Map<String, Object> lag(@PathVariable String groupId) {
        return service.groupLag(groupId);
    }

    @DeleteMapping("/{groupId}")
    public ResponseEntity<Void> eliminar(@PathVariable String groupId) {
        service.deleteGroup(groupId);
        return ResponseEntity.noContent().build();
    }
}
