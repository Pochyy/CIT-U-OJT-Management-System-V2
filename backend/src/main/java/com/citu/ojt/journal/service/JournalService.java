package com.citu.ojt.journal.service;

import com.citu.ojt.application.domain.Application;
import com.citu.ojt.audit.AuditService;
import com.citu.ojt.common.error.ApiException;
import com.citu.ojt.common.service.OjtAccessService;
import com.citu.ojt.company.domain.CompanyProfile;
import com.citu.ojt.journal.api.JournalRequest;
import com.citu.ojt.journal.api.JournalResponse;
import com.citu.ojt.journal.api.JournalReviewRequest;
import com.citu.ojt.journal.domain.JournalStatus;
import com.citu.ojt.journal.domain.WeeklyJournal;
import com.citu.ojt.journal.repository.WeeklyJournalRepository;
import com.citu.ojt.notification.service.NotificationService;
import com.citu.ojt.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Map;

@Service
public class JournalService {

    private final WeeklyJournalRepository journalRepository;
    private final OjtAccessService accessService;
    private final NotificationService notificationService;
    private final UserRepository userRepository;
    private final AuditService auditService;
    private final Clock clock;

    public JournalService(
            WeeklyJournalRepository journalRepository,
            OjtAccessService accessService,
            NotificationService notificationService,
            UserRepository userRepository,
            AuditService auditService,
            Clock clock
    ) {
        this.journalRepository = journalRepository;
        this.accessService = accessService;
        this.notificationService = notificationService;
        this.userRepository = userRepository;
        this.auditService = auditService;
        this.clock = clock;
    }

    @Transactional
    public JournalResponse submit(Long studentUserId, JournalRequest request) {
        Application application = accessService.requireAcceptedForStudent(studentUserId);
        LocalDate weekStart = request.weekStart()
                .with(TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY));
        LocalDate weekEnd = weekStart.plusDays(6);
        if (weekEnd.isAfter(LocalDate.now(clock.withZone(ZoneId.of("Asia/Manila"))))) {
            throw new ApiException(HttpStatus.CONFLICT, "WEEK_NOT_FINISHED",
                    "You can submit a journal after the week has ended.");
        }

        WeeklyJournal journal = journalRepository
                .findByApplication_IdAndWeekStart(application.getId(), weekStart)
                .orElseGet(WeeklyJournal::new);
        if (journal.getId() != null && journal.getStatus() == JournalStatus.REVIEWED) {
            throw new ApiException(HttpStatus.CONFLICT, "JOURNAL_REVIEWED",
                    "This journal has already been reviewed and cannot be changed.");
        }

        journal.setApplication(application);
        journal.setWeekStart(weekStart);
        journal.setWeekEnd(weekEnd);
        journal.setSummary(request.summary().trim());
        journal.setStatus(JournalStatus.SUBMITTED);
        journal.setSubmittedAt(LocalDateTime.now(clock));
        journal = journalRepository.save(journal);

        notificationService.create(
                application.getInternship().getCompany().getUser().getId(),
                "JOURNAL_SUBMITTED",
                "Weekly journal submitted",
                fullName(application) + " submitted a journal for " + weekStart + " to " + weekEnd + ".",
                "WEEKLY_JOURNAL",
                journal.getId()
        );
        auditService.record(studentUserId, "JOURNAL_SUBMIT", "WEEKLY_JOURNAL", journal.getId(), null,
                Map.of("weekStart", weekStart.toString()));
        return JournalResponse.from(journal);
    }

    @Transactional(readOnly = true)
    public List<JournalResponse> listForStudent(Long studentUserId) {
        Application application = accessService.requireAcceptedForStudent(studentUserId);
        return journalRepository.findByApplication_IdOrderByWeekStartDesc(application.getId())
                .stream()
                .map(JournalResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<JournalResponse> listForCompany(Long companyUserId) {
        CompanyProfile company = accessService.requireCompany(companyUserId);
        return journalRepository.findByApplication_Internship_Company_IdOrderByWeekStartDesc(company.getId())
                .stream()
                .map(JournalResponse::from)
                .toList();
    }

    @Transactional
    public JournalResponse review(Long companyUserId, Long journalId, JournalReviewRequest request) {
        CompanyProfile company = accessService.requireCompany(companyUserId);
        WeeklyJournal journal = journalRepository.findWithDetailsById(journalId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "JOURNAL_NOT_FOUND", "Weekly journal was not found."));
        accessService.assertCompanyOwns(journal.getApplication(), company);

        journal.setStatus(JournalStatus.REVIEWED);
        journal.setReviewNotes(request.notes() == null || request.notes().isBlank()
                ? null
                : request.notes().trim());
        journal.setReviewedAt(LocalDateTime.now(clock));
        journal.setReviewedBy(userRepository.getReferenceById(companyUserId));
        journal = journalRepository.save(journal);

        notificationService.create(
                journal.getApplication().getStudent().getUser().getId(),
                "JOURNAL_REVIEWED",
                "Weekly journal reviewed",
                "Your journal for " + journal.getWeekStart() + " to " + journal.getWeekEnd()
                        + " has been reviewed.",
                "WEEKLY_JOURNAL",
                journal.getId()
        );
        auditService.record(companyUserId, "JOURNAL_REVIEW", "WEEKLY_JOURNAL", journal.getId(),
                Map.of("status", "SUBMITTED"), Map.of("status", "REVIEWED"));
        return JournalResponse.from(journal);
    }

    private String fullName(Application application) {
        String name = ((application.getStudent().getUser().getFirstName() == null
                ? "" : application.getStudent().getUser().getFirstName()) + " "
                + (application.getStudent().getUser().getLastName() == null
                ? "" : application.getStudent().getUser().getLastName())).trim();
        return name.isBlank() ? application.getStudent().getStudentNumber() : name;
    }
}
