package com.sparklink.recruit.domain;

public enum RecruitmentStatus {
    OPEN("开放中"),
    CLOSED("已关闭");

    private final String label;

    RecruitmentStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
