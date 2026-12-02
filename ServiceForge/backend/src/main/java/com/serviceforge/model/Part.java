package com.serviceforge.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "parts")
public class Part {

    @Id
    @Column(length = 100)
    private String id;

    @Column(nullable = false)
    private String name;

    @Column(name = "on_hand_quantity", nullable = false)
    private int onHandQuantity;

    protected Part() {
    }

    public Part(String id, String name, int onHandQuantity) {
        this.id = id;
        this.name = name;
        this.onHandQuantity = onHandQuantity;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public int getOnHandQuantity() {
        return onHandQuantity;
    }
}
