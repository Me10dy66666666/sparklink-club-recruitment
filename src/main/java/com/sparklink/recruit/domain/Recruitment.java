package com.sparklink.recruit.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "recruitments")
public class Recruitment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "club_id", nullable = false)
    private Club club;

    @Column(nullable = false, length = 80)
    private String title;

    @Column(nullable = false, length = 1500)
    private String description;

    @Column(nullable = false, length = 1500)
    private String requirements;

    @Column(nullable = false)
    private int quota;

    @Column(nullable = false)
    private LocalDate deadline;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RecruitmentStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Recruitment() {
    }

    public Recruitment(Club club, String title, String description, String requirements, int quota,
                       LocalDate deadline, RecruitmentStatus status, Instant createdAt) {
        this.club = club;
        this.title = title;
        this.description = description;
        this.requirements = requirements;
        this.quota = quota;
        this.deadline = deadline;
        this.status = status;
        this.createdAt = createdAt;
        this.updatedAt = createdAt;
    }

    /**
     * 岗位仅在状态为 OPEN 且未超过截止日（含当日）时接受报名。
     */
    public boolean isAccepting(LocalDate today) {
        return status == RecruitmentStatus.OPEN && !deadline.isBefore(today);
    }

    public void updateDetails(String title, String description, String requirements, int quota, LocalDate deadline, Instant now) {
        this.title = title;
        this.description = description;
        this.requirements = requirements;
        this.quota = quota;
        this.deadline = deadline;
        this.updatedAt = now;
    }

    public void changeStatus(RecruitmentStatus status, Instant now) {
        this.status = status;
        this.updatedAt = now;
    }

    public Long getId() {
        return id;
    }

    public Club getClub() {
        return club;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getRequirements() {
        return requirements;
    }

    public int getQuota() {
        return quota;
    }

    public LocalDate getDeadline() {
        return deadline;
    }

    public RecruitmentStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
