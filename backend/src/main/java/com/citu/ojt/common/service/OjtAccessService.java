package com.citu.ojt.common.service;

import com.citu.ojt.application.domain.Application;
import com.citu.ojt.application.domain.ApplicationStatus;
import com.citu.ojt.application.repository.ApplicationRepository;
import com.citu.ojt.common.error.ApiException;
import com.citu.ojt.company.domain.CompanyProfile;
import com.citu.ojt.company.repository.CompanyProfileRepository;
import com.citu.ojt.student.domain.StudentProfile;
import com.citu.ojt.student.repository.StudentProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OjtAccessService {

    private final ApplicationRepository applicationRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final CompanyProfileRepository companyProfileRepository;

    public OjtAccessService(
            ApplicationRepository applicationRepository,
            StudentProfileRepository studentProfileRepository,
            CompanyProfileRepository companyProfileRepository
    ) {
        this.applicationRepository = applicationRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.companyProfileRepository = companyProfileRepository;
    }

    @Transactional(readOnly = true)
    public Application requireAcceptedForStudent(Long userId) {
        StudentProfile student = studentProfileRepository.findByUser_Id(userId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "STUDENT_NOT_FOUND", "Student profile was not found."));
        return applicationRepository
                .findFirstByStudent_IdAndStatusOrderByDecidedAtDesc(
                        student.getId(), ApplicationStatus.ACCEPTED)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "NO_ACTIVE_INTERNSHIP",
                        "You do not have an accepted internship placement yet."));
    }

    @Transactional(readOnly = true)
    public Application requireAcceptedForStudentProfile(Long studentProfileId) {
        return applicationRepository
                .findFirstByStudent_IdAndStatusOrderByDecidedAtDesc(
                        studentProfileId, ApplicationStatus.ACCEPTED)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "NO_ACTIVE_INTERNSHIP",
                        "This student does not have an accepted internship placement."));
    }

    @Transactional(readOnly = true)
    public CompanyProfile requireCompany(Long userId) {
        return companyProfileRepository.findByUser_Id(userId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "COMPANY_NOT_FOUND", "Company profile was not found."));
    }

    public void assertCompanyOwns(Application application, CompanyProfile company) {
        if (!application.getInternship().getCompany().getId().equals(company.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "PLACEMENT_FORBIDDEN",
                    "This placement does not belong to your company.");
        }
    }
}
