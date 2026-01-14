package com.reactivo.bootcamp.domain.model;

import java.util.List;

public class PagedBootcampResponse {
    private List<BootcampWithCapacities> items;
    private int page;
    private int size;
    private long totalItems;

    public PagedBootcampResponse(List<BootcampWithCapacities> items, int page, int size, long totalItems) {
        this.items = items;
        this.page = page;
        this.size = size;
        this.totalItems = totalItems;
    }

    public List<BootcampWithCapacities> getItems() {
        return items;
    }

    public int getPage() {
        return page;
    }

    public int getSize() {
        return size;
    }

    public long getTotalItems() {
        return totalItems;
    }
}
