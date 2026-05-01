package com.example.aicodehubbackend.workbench.model.dto;

import lombok.Data;

@Data
public class WorkBenchTaskQueryRequest {
    private Integer pageNum = 1;
    private Integer pageSize = 10;
    private String status;
    private String taskType;
}
