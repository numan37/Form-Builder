package com.formbuilder.forms;

import com.fasterxml.jackson.databind.JsonNode;
import com.formbuilder.tenant.TenantContext;
import org.springframework.stereotype.Component;

@Component
public class SchemaValidator {
    private final com.networknt.schema.JsonSchemaFactory factory =
            com.networknt.schema.JsonSchemaFactory.getInstance(com.networknt.schema.SpecVersion.VersionFlag.V7);

    public ValidationResult validate(JsonNode schema, JsonNode data) {
        var jsonSchema = factory.getSchema(schema);
        var errors = jsonSchema.validate(data);
        return new ValidationResult(errors.isEmpty(), errors.stream()
                .map(com.networknt.schema.ValidationMessage::getMessage).toList());
    }

    public record ValidationResult(boolean valid, java.util.List<String> errors) {}
}
