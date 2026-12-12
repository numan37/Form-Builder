package com.formbuilder.records;

import com.fasterxml.jackson.databind.JsonNode;
import com.formbuilder.records.FilterDsl;
import com.formbuilder.query.QueryService;
import com.formbuilder.records.RecordRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/v1")
public class RecordController {
    private final RecordIngestService ingestService;
    private final RecordRepository repository;
    private final QueryService queryService;

    public RecordController(RecordIngestService ingestService, RecordRepository repository, QueryService queryService) {
        this.ingestService = ingestService;
        this.repository = repository;
        this.queryService = queryService;
    }

    @PostMapping("/forms/{id}/records")
    public ResponseEntity<IngestResult> accept(@PathVariable String id,
                                               @RequestHeader("Idempotency-Key") String idemKey,
                                               @RequestBody JsonNode payload) {
        try {
            return ResponseEntity.status(HttpStatus.ACCEPTED).body(ingestService.accept(id, payload, idemKey));
        } catch (IngestQueueService.QueueBackpressureException exception) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).build();
        } catch (IllegalArgumentException exception) {
            return ResponseEntity.badRequest().build();
        }
    }

    @GetMapping("/records")
    public java.util.List<RecordSummary> list(@RequestParam(defaultValue = "50") int limit,
                                               @RequestParam(required = false) String cursor) {
        return repository.listSummaries(cursor, Math.max(1, Math.min(limit, 200)));
    }

    @GetMapping("/records/{id}")
    public RecordSummary get(@PathVariable UUID id) {
        RecordSummary record = repository.findById(id);
        if (record == null) throw new org.springframework.web.server.ResponseStatusException(HttpStatus.NOT_FOUND);
        return record;
    }

    @PostMapping("/records/query")
    public QueryService.Page<RecordSummary> query(@RequestBody FilterDsl filter) {
        return queryService.run(filter);
    }
}
