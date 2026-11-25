package com.citu.ojt.auth.api;

import com.citu.ojt.auth.service.RegistrationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class RegistrationController {

    private final RegistrationService registrationService;

    public RegistrationController(RegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    @PostMapping("/register/student")
    public ResponseEntity<UserSummary> registerStudent(@Valid @RequestBody RegisterStudentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(registrationService.registerStudent(request));
    }

    @PostMapping("/register/company")
    public ResponseEntity<UserSummary> registerCompany(@Valid @RequestBody RegisterCompanyRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(registrationService.registerCompany(request));
    }

    @PostMapping("/register/coordinator")
    public ResponseEntity<UserSummary> registerCoordinator(@Valid @RequestBody RegisterCoordinatorRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(registrationService.registerCoordinator(request));
    }

    @GetMapping("/invites/{token}")
    public ResponseEntity<InviteDetails> validateInvite(@PathVariable String token) {
        return ResponseEntity.ok(registrationService.validateInvite(token));
    }
}
