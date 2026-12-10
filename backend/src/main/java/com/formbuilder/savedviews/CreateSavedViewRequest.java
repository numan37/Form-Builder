package com.formbuilder.savedviews;

import com.formbuilder.records.FilterDsl;

public record CreateSavedViewRequest(String name, FilterDsl filterDsl) {}
