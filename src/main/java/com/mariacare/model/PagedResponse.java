package com.mariacare.model;

import java.util.List;

public record PagedResponse<T>(int page, int limit, long total, List<T> items) {}
