package com.serviceforge.dto;

public class PartAvailability {

    private final String partId;
    private final String name;
    private final int onHandQuantity;
    private final int availableQuantity;

    public PartAvailability(String partId, String name, int onHandQuantity, int availableQuantity) {
        this.partId = partId;
        this.name = name;
        this.onHandQuantity = onHandQuantity;
        this.availableQuantity = availableQuantity;
    }

    public String getPartId() {
        return partId;
    }

    public String getName() {
        return name;
    }

    public int getOnHandQuantity() {
        return onHandQuantity;
    }

    public int getAvailableQuantity() {
        return availableQuantity;
    }
}
