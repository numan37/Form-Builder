package com.formbuilder.records;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class RecordBatchWriter {
    public void onMessages(List<IngestMessage> messages) {
        throw new UnsupportedOperationException("Queue listener will be implemented with the writer profile");
    }
}
