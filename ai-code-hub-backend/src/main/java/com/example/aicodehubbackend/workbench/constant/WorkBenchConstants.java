package com.example.aicodehubbackend.workbench.constant;

public final class WorkBenchConstants {

    private WorkBenchConstants() {
    }

    public static final String DEFAULT_DEPARTMENT = "AI Code Hub";
    public static final String ASSET_TYPE_ALL = "ALL";
    public static final String ASSET_TYPE_UPLOADED = "UPLOADED";

    public static final int DEFAULT_PAGE_NUM = 1;
    public static final int DEFAULT_PAGE_SIZE = 10;
    public static final int MAX_PAGE_SIZE = 50;
    public static final int MAX_RECENT_ASSET_LIMIT = 20;
    public static final int RECENT_TASK_LIMIT = 5;
    public static final int RECENT_ASSET_LIMIT = 6;
    public static final int HOT_ASSET_LIMIT = 5;
    public static final int HOT_QUERY_LIMIT = 8;

    public static final String ACTION_UPLOAD = "upload";
    public static final String ACTION_SEARCH = "search";
    public static final String ACTION_ADAPT = "adapt";
    public static final String ACTION_DASHBOARD = "dashboard";

    public static final String PATH_UPLOAD = "/assets/upload";
    public static final String PATH_SEARCH = "/search";
    public static final String PATH_ADAPT = "/adapt";
    public static final String PATH_DASHBOARD = "/dashboard";

    public static final String TITLE_UPLOAD = "上传代码资产";
    public static final String TITLE_SEARCH = "混合检索";
    public static final String TITLE_ADAPT = "智能适配";
    public static final String TITLE_DASHBOARD = "数据看板";
    public static final String TITLE_SUGGEST_UPLOAD = "沉淀一个代码资产";
}
