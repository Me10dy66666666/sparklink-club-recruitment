package com.sparklink.recruit.domain;

public enum ClubCategory {
    TECH("科技创新"),
    ART("艺术文化"),
    SPORTS("体育运动"),
    PUBLIC_WELFARE("公益实践"),
    ACADEMIC("学术思辨"),
    LIFESTYLE("兴趣交流");

    private final String label;

    ClubCategory(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
