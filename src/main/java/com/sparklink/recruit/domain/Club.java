package com.sparklink.recruit.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;

@Entity
@Table(name = "clubs")
public class Club {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 80)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ClubCategory category;

    @Column(nullable = false, length = 8)
    private String badge;

    @Column(nullable = false, length = 16)
    private String accent;

    @Column(nullable = false, length = 160)
    private String tagline;

    @Column(nullable = false, length = 2000)
    private String description;

    @Column(name = "meeting_time", nullable = false, length = 120)
    private String meetingTime;

    @Column(nullable = false, length = 120)
    private String location;

    @Column(nullable = false, length = 120)
    private String contact;

    @Column(nullable = false, length = 255)
    private String tags;

    @Column(name = "founded_year", nullable = false)
    private int foundedYear;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Club() {
    }

    public Club(String name, ClubCategory category, String badge, String accent, String tagline, String description,
                String meetingTime, String location, String contact, String tags, int foundedYear, Instant createdAt) {
        this.name = name;
        this.category = category;
        this.badge = badge;
        this.accent = accent;
        this.tagline = tagline;
        this.description = description;
        this.meetingTime = meetingTime;
        this.location = location;
        this.contact = contact;
        this.tags = tags;
        this.foundedYear = foundedYear;
        this.createdAt = createdAt;
    }

    public List<String> tagList() {
        return Arrays.stream(tags.split(","))
                .map(String::trim)
                .filter(tag -> !tag.isEmpty())
                .toList();
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public ClubCategory getCategory() {
        return category;
    }

    public String getBadge() {
        return badge;
    }

    public String getAccent() {
        return accent;
    }

    public String getTagline() {
        return tagline;
    }

    public String getDescription() {
        return description;
    }

    public String getMeetingTime() {
        return meetingTime;
    }

    public String getLocation() {
        return location;
    }

    public String getContact() {
        return contact;
    }

    public String getTags() {
        return tags;
    }

    public int getFoundedYear() {
        return foundedYear;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
