package com.example.aicodehubbackend.asset.model.dto;

public class AssetReuseRequest {

    private String reuseSource;
    private String note;

    public String getReuseSource() {
        return reuseSource;
    }

    public void setReuseSource(String reuseSource) {
        this.reuseSource = reuseSource;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }
}
