package com.example.aicodehubbackend.workbench.model.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class WorkBenchUserVO {
    private Long userId;
    private String name;
    private String department;
}
