package com.example.aicodehubbackend.workbench.model.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class WorkBenchActionVO {
    private String key;
    private String title;
    private String path;
}
