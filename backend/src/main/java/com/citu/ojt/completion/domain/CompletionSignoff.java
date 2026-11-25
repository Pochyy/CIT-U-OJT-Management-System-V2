package com.citu.ojt.completion.domain;

import com.citu.ojt.application.domain.Application;
import com.citu.ojt.user.domain.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "completion_signoffs")
public class CompletionSignoff {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id", nullable = false, unique = true)
    private Application application;

    @Column(name = "exit_interview_complete", nullable = false)
    private boolean exitInterviewComplete;

    @Column(name = "clearance_complete", nullable = false)
    private boolean clearanceComplete;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "signed_off_by")
    private User signedOffBy;

    @Column(name = "signed_off_at")
    private LocalDateTime signedOffAt;

    @Column(length = 1000)
    private String notes;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public Long getId() {
        return id;
    }

    public Application getApplication() {
        return application;
    }

    public void setApplication(Application application) {
        this.application = application;
    }

    public boolean isExitInterviewComplete() {
        return exitInterviewComplete;
    }

    public void setExitInterviewComplete(boolean exitInterviewComplete) {
        this.exitInterviewComplete = exitInterviewComplete;
    }

    public boolean isClearanceComplete() {
        return clearanceComplete;
    }

    public void setClearanceComplete(boolean clearanceComplete) {
        this.clearanceComplete = clearanceComplete;
    }

    public User getSignedOffBy() {
        return signedOffBy;
    }

    public void setSignedOffBy(User signedOffBy) {
        this.signedOffBy = signedOffBy;
    }

    public LocalDateTime getSignedOffAt() {
        return signedOffAt;
    }

    public void setSignedOffAt(LocalDateTime signedOffAt) {
        this.signedOffAt = signedOffAt;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
