package com.sparklink.recruit.domain;

public enum ApplicationStatus {
    PENDING("待审核"),
    INTERVIEW("面试中"),
    ACCEPTED("已录取"),
    REJECTED("未通过"),
    WITHDRAWN("已撤回");

    private final String label;

    ApplicationStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean isWithdrawable() {
        return this == PENDING || this == INTERVIEW;
    }
}
