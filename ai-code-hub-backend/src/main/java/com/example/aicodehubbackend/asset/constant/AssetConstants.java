package com.example.aicodehubbackend.asset.constant;

public final class AssetConstants {

    private AssetConstants() {
    }

    public static final String DEFAULT_DEPARTMENT = "AI Code Hub";
    public static final String SOURCE_TYPE_MANUAL_UPLOAD = "MANUAL_UPLOAD";
    public static final String TASK_TYPE_ASSET_INGEST = "ASSET_INGEST";

    public static final String TASK_STATUS_PENDING = "PENDING";
    public static final String TASK_STATUS_PROCESSING = "PROCESSING";
    public static final String TASK_STATUS_SUCCESS = "SUCCESS";
    public static final String TASK_STATUS_FAILED = "FAILED";

    public static final String ASSET_STATUS_PROCESSING = "PROCESSING";
    public static final String ASSET_STATUS_ONLINE = "ONLINE";
    public static final String ASSET_STATUS_FAILED = "FAILED";

    public static final String STAGE_SUBMITTED = "SUBMITTED";
    public static final String STAGE_AST_PARSING = "AST_PARSING";
    public static final String STAGE_LLM_SUMMARIZING = "LLM_SUMMARIZING";
    public static final String STAGE_VECTORIZING = "VECTORIZING";
    public static final String STAGE_PERSISTING = "PERSISTING";
    public static final String STAGE_COMPLETED = "COMPLETED";
    public static final String STAGE_FAILED = "FAILED";

    public static final int PROGRESS_SUBMITTED = 5;
    public static final int PROGRESS_AST_PARSING = 25;
    public static final int PROGRESS_LLM_SUMMARIZING = 55;
    public static final int PROGRESS_VECTORIZING = 80;
    public static final int PROGRESS_PERSISTING = 95;
    public static final int PROGRESS_COMPLETED = 100;

    public static final int DEFAULT_PAGE_NUM = 1;
    public static final int DEFAULT_PAGE_SIZE = 10;
    public static final int MAX_PAGE_SIZE = 50;
}
