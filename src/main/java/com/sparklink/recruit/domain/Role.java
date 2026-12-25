package com.sparklink.recruit.domain;

public enum Role {
    STUDENT("学生"),
    CLUB_ADMIN("社团管理员");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
