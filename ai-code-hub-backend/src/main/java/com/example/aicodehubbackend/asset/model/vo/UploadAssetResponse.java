package com.example.aicodehubbackend.asset.model.vo;

public class UploadAssetResponse {

    private String taskId;

    public UploadAssetResponse() {
    }

    public UploadAssetResponse(String taskId) {
        this.taskId = taskId;
    }

    public String getTaskId() {
        return taskId;
    }

    public void setTaskId(String taskId) {
        this.taskId = taskId;
    }
}
