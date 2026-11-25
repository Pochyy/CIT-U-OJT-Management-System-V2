package com.citu.ojt.messaging.api;

import com.citu.ojt.common.api.PageResponse;
import com.citu.ojt.messaging.service.MessagingService;
import com.citu.ojt.security.AuthPrincipal;
import com.citu.ojt.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/messages")
@PreAuthorize("isAuthenticated()")
public class MessageController {

    private final MessagingService messagingService;

    public MessageController(MessagingService messagingService) {
        this.messagingService = messagingService;
    }

    @GetMapping("/contacts")
    public ResponseEntity<List<ContactResponse>> contacts(@CurrentUser AuthPrincipal principal) {
        return ResponseEntity.ok(messagingService.contacts(principal.userId()));
    }

    @GetMapping("/conversations")
    public ResponseEntity<List<ConversationSummaryResponse>> conversations(
            @CurrentUser AuthPrincipal principal
    ) {
        return ResponseEntity.ok(messagingService.conversations(principal.userId()));
    }

    @PostMapping("/conversations")
    public ResponseEntity<ConversationSummaryResponse> start(
            @Valid @RequestBody StartConversationRequest request,
            @CurrentUser AuthPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(messagingService.startConversation(
                principal.userId(), request.recipientUserId(), request.message()));
    }

    @GetMapping("/conversations/{id}/messages")
    public ResponseEntity<PageResponse<MessageResponse>> messages(
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size,
            @CurrentUser AuthPrincipal principal
    ) {
        return ResponseEntity.ok(messagingService.messages(principal.userId(), id, page, size));
    }

    @PostMapping("/conversations/{id}/messages")
    public ResponseEntity<MessageResponse> send(
            @PathVariable Long id,
            @Valid @RequestBody SendMessageRequest request,
            @CurrentUser AuthPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(messagingService.sendMessage(
                principal.userId(), id, request.body()));
    }

    @PostMapping("/conversations/{id}/read")
    public ResponseEntity<Void> markRead(
            @PathVariable Long id,
            @CurrentUser AuthPrincipal principal
    ) {
        messagingService.markRead(principal.userId(), id);
        return ResponseEntity.noContent().build();
    }
}
