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
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;

@Entity
@Table(name = "applications", uniqueConstraints = {
    @UniqueConstraint(name = "uk_application_recruitment_applicant", columnNames = {"recruitment_id", "applicant_id"})
})
public class RecruitApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recruitment_id", nullable = false)
    private Recruitment recruitment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "applicant_id", nullable = false)
    private User applicant;

    @Column(nullable = false, length = 20)
    private String phone;

    @Column(nullable = false, length = 600)
    private String motivation;

    @Column(nullable = false, length = 400)
    private String experience;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ApplicationStatus status;

    @Column(name = "review_note", length = 400)
    private String reviewNote;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected RecruitApplication() {
    }

    public RecruitApplication(Recruitment recruitment, User applicant, String phone, String motivation, String experience,
                              ApplicationStatus status, String reviewNote, Instant createdAt) {
        this.recruitment = recruitment;
        this.applicant = applicant;
        this.phone = phone;
        this.motivation = motivation;
        this.experience = experience;
        this.status = status;
        this.reviewNote = reviewNote;
        this.createdAt = createdAt;
        this.updatedAt = createdAt;
    }

    public void withdraw(Instant now) {
        this.status = ApplicationStatus.WITHDRAWN;
        this.updatedAt = now;
    }

    public void resubmit(String phone, String motivation, String experience, Instant now) {
        this.phone = phone;
        this.motivation = motivation;
        this.experience = experience;
        this.status = ApplicationStatus.PENDING;
        this.reviewNote = null;
        this.updatedAt = now;
    }

    public void review(ApplicationStatus target, String note, Instant now) {
        this.status = target;
        this.reviewNote = note;
        this.updatedAt = now;
    }

    public Long getId() {
        return id;
    }

    public Recruitment getRecruitment() {
        return recruitment;
    }

    public User getApplicant() {
        return applicant;
    }

    public String getPhone() {
        return phone;
    }

    public String getMotivation() {
        return motivation;
    }

    public String getExperience() {
        return experience;
    }

    public ApplicationStatus getStatus() {
        return status;
    }

    public String getReviewNote() {
        return reviewNote;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
