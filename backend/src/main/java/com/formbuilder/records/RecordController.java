package com.formbuilder.records;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/v1")
public class RecordController {
    private final RecordIngestService ingestService;

    public RecordController(RecordIngestService ingestService) {
        this.ingestService = ingestService;
    }

    @PostMapping("/forms/{id}/records")
    public ResponseEntity<IngestResult> accept(@PathVariable String id,
                                               @RequestHeader("Idempotency-Key") String idemKey,
                                               @RequestBody JsonNode payload) {
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(ingestService.accept(id, payload, idemKey));
    }

    @GetMapping("/records")
    public List<RecordSummary> list() {
        return List.of();
    }

    @GetMapping("/records/{id}")
    public RecordSummary get(@PathVariable UUID id) {
        throw new org.springframework.web.server.ResponseStatusException(
                org.springframework.http.HttpStatus.NOT_IMPLEMENTED, "Record detail is not implemented");
    }

    @PostMapping("/records/query")
    public Object query(@RequestBody Object filter) {
        throw new org.springframework.web.server.ResponseStatusException(
                org.springframework.http.HttpStatus.NOT_IMPLEMENTED, "Record query is not implemented");
    }
}
