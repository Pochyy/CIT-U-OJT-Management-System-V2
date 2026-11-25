package com.citu.ojt.term.api;

import com.citu.ojt.security.AuthPrincipal;
import com.citu.ojt.security.CurrentUser;
import com.citu.ojt.term.service.TermHolidayService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/coordinator/terms/{termId}/holidays")
@PreAuthorize("hasRole('COORDINATOR')")
public class TermHolidayController {

    private final TermHolidayService holidayService;

    public TermHolidayController(TermHolidayService holidayService) {
        this.holidayService = holidayService;
    }

    @GetMapping
    public ResponseEntity<List<HolidayResponse>> list(@PathVariable Long termId) {
        return ResponseEntity.ok(holidayService.list(termId));
    }

    @PostMapping
    public ResponseEntity<HolidayResponse> create(
            @PathVariable Long termId,
            @Valid @RequestBody HolidayRequest request,
            @CurrentUser AuthPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(holidayService.create(termId, request, principal.userId()));
    }

    @DeleteMapping("/{holidayId}")
    public ResponseEntity<Void> delete(
            @PathVariable Long termId,
            @PathVariable Long holidayId,
            @CurrentUser AuthPrincipal principal
    ) {
        holidayService.delete(termId, holidayId, principal.userId());
        return ResponseEntity.noContent().build();
    }
}
