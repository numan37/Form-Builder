package com.formbuilder.forms;

import jakarta.validation.constraints.NotBlank;

public record CreateFormRequest(@NotBlank String key, @NotBlank String name) {}
