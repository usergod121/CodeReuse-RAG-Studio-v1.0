package com.example.aicodehubbackend.asset.model.vo;

public class AssetFeedbackSummaryVO {

    private Long assetId;
    private Long likeCount;
    private Long reportCount;
    private Long reuseCount;
    private Boolean liked;
    private Boolean reported;
    private Boolean reused;

    public Long getAssetId() {
        return assetId;
    }

    public void setAssetId(Long assetId) {
        this.assetId = assetId;
    }

    public Long getLikeCount() {
        return likeCount;
    }

    public void setLikeCount(Long likeCount) {
        this.likeCount = likeCount;
    }

    public Long getReportCount() {
        return reportCount;
    }

    public void setReportCount(Long reportCount) {
        this.reportCount = reportCount;
    }

    public Long getReuseCount() {
        return reuseCount;
    }

    public void setReuseCount(Long reuseCount) {
        this.reuseCount = reuseCount;
    }

    public Boolean getLiked() {
        return liked;
    }

    public void setLiked(Boolean liked) {
        this.liked = liked;
    }

    public Boolean getReported() {
        return reported;
    }

    public void setReported(Boolean reported) {
        this.reported = reported;
    }

    public Boolean getReused() {
        return reused;
    }

    public void setReused(Boolean reused) {
        this.reused = reused;
    }
}
