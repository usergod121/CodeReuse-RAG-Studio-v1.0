package com.example.aicodehubbackend.asset.model.support;

import java.util.ArrayList;
import java.util.List;

public class AssetSummaryResult {

    private String summary;
    private List<String> tags = new ArrayList<>();
    private List<String> cautions = new ArrayList<>();

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public List<String> getTags() {
        return tags;
    }

    public void setTags(List<String> tags) {
        this.tags = tags;
    }

    public List<String> getCautions() {
        return cautions;
    }

    public void setCautions(List<String> cautions) {
        this.cautions = cautions;
    }
}
