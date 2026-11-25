package com.citu.ojt.completion.repository;

import com.citu.ojt.completion.domain.CompletionSignoff;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CompletionSignoffRepository extends JpaRepository<CompletionSignoff, Long> {

    @EntityGraph(attributePaths = {
            "application",
            "application.student",
            "application.student.user",
            "application.internship",
            "application.internship.company",
            "signedOffBy"
    })
    Optional<CompletionSignoff> findByApplication_Id(Long applicationId);
}
