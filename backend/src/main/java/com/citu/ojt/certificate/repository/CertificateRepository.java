package com.citu.ojt.certificate.repository;

import com.citu.ojt.certificate.domain.Certificate;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CertificateRepository extends JpaRepository<Certificate, Long> {

    @EntityGraph(attributePaths = {
            "application",
            "application.student",
            "application.student.user",
            "application.internship",
            "application.internship.company",
            "issuedBy"
    })
    Optional<Certificate> findByApplication_Id(Long applicationId);

    @EntityGraph(attributePaths = {
            "application",
            "application.student",
            "application.student.user",
            "application.internship",
            "application.internship.company",
            "issuedBy"
    })
    Optional<Certificate> findByVerificationCodeIgnoreCase(String verificationCode);

    boolean existsBySerial(String serial);

    boolean existsByVerificationCode(String verificationCode);

    @EntityGraph(attributePaths = {
            "application",
            "application.student",
            "application.student.user",
            "application.internship",
            "application.internship.company",
            "issuedBy"
    })
    List<Certificate> findByIssuedBy_IdOrderByIssuedAtDesc(Long userId);

    @EntityGraph(attributePaths = {
            "application",
            "application.student",
            "application.student.user",
            "application.internship",
            "application.internship.company",
            "issuedBy"
    })
    List<Certificate> findByApplication_Student_IdOrderByIssuedAtDesc(Long studentId);
}
