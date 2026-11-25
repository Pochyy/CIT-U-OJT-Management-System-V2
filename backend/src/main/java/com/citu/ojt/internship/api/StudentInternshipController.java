package com.citu.ojt.internship.api;

import com.citu.ojt.common.api.PageResponse;
import com.citu.ojt.internship.service.InternshipService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/student/internships")
@PreAuthorize("hasRole('STUDENT')")
public class StudentInternshipController {

    private final InternshipService internshipService;

    public StudentInternshipController(InternshipService internshipService) {
        this.internshipService = internshipService;
    }

    @GetMapping
    public ResponseEntity<PageResponse<InternshipResponse>> search(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(internshipService.searchOpen(q, page, size));
    }

    @GetMapping("/{id}")
    public ResponseEntity<InternshipResponse> getOne(@PathVariable Long id) {
        return ResponseEntity.ok(internshipService.getOpen(id));
    }
}
