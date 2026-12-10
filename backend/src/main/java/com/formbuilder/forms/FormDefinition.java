package com.formbuilder.forms;

import java.util.UUID;

public record FormDefinition(UUID id, String key, String name, int currentVersion, String status) {}
