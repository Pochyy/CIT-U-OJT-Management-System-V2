package com.citu.ojt.messaging.service;

import com.citu.ojt.application.domain.Application;
import com.citu.ojt.application.repository.ApplicationRepository;
import com.citu.ojt.common.api.PageResponse;
import com.citu.ojt.common.error.ApiException;
import com.citu.ojt.company.domain.CompanyProfile;
import com.citu.ojt.company.repository.CompanyProfileRepository;
import com.citu.ojt.messaging.api.ContactResponse;
import com.citu.ojt.messaging.api.ConversationSummaryResponse;
import com.citu.ojt.messaging.api.MessageResponse;
import com.citu.ojt.messaging.domain.Conversation;
import com.citu.ojt.messaging.domain.ConversationParticipant;
import com.citu.ojt.messaging.domain.Message;
import com.citu.ojt.messaging.repository.ConversationParticipantRepository;
import com.citu.ojt.messaging.repository.ConversationRepository;
import com.citu.ojt.messaging.repository.MessageRepository;
import com.citu.ojt.notification.service.NotificationService;
import com.citu.ojt.student.domain.StudentProfile;
import com.citu.ojt.student.repository.StudentProfileRepository;
import com.citu.ojt.user.domain.Role;
import com.citu.ojt.user.domain.User;
import com.citu.ojt.user.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class MessagingService {

    private final UserRepository userRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final CompanyProfileRepository companyProfileRepository;
    private final ApplicationRepository applicationRepository;
    private final ConversationRepository conversationRepository;
    private final ConversationParticipantRepository participantRepository;
    private final MessageRepository messageRepository;
    private final NotificationService notificationService;
    private final Clock clock;

    public MessagingService(
            UserRepository userRepository,
            StudentProfileRepository studentProfileRepository,
            CompanyProfileRepository companyProfileRepository,
            ApplicationRepository applicationRepository,
            ConversationRepository conversationRepository,
            ConversationParticipantRepository participantRepository,
            MessageRepository messageRepository,
            NotificationService notificationService,
            Clock clock
    ) {
        this.userRepository = userRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.companyProfileRepository = companyProfileRepository;
        this.applicationRepository = applicationRepository;
        this.conversationRepository = conversationRepository;
        this.participantRepository = participantRepository;
        this.messageRepository = messageRepository;
        this.notificationService = notificationService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<ContactResponse> contacts(Long currentUserId) {
        User current = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "USER_NOT_FOUND",
                        "Your account was not found."));

        Map<Long, ContactResponse> contacts = new LinkedHashMap<>();

        switch (current.getRole()) {
            case STUDENT -> {
                StudentProfile student = studentProfileRepository.findByUser_Id(currentUserId).orElse(null);
                if (student != null) {
                    applicationRepository.findByStudent_IdOrderByAppliedAtDesc(student.getId())
                            .forEach(application -> addContact(contacts,
                                    application.getInternship().getCompany().getUser()));
                }
                userRepository.findByRole(Role.COORDINATOR).forEach(user -> addContact(contacts, user));
            }
            case COMPANY -> {
                CompanyProfile company = companyProfileRepository.findByUser_Id(currentUserId).orElse(null);
                if (company != null) {
                    applicationRepository.findByInternship_Company_IdOrderByAppliedAtDesc(company.getId())
                            .forEach(application -> addContact(contacts, application.getStudent().getUser()));
                }
                userRepository.findByRole(Role.COORDINATOR).forEach(user -> addContact(contacts, user));
            }
            case COORDINATOR, ADMIN -> userRepository.findByRoleIn(List.of(Role.STUDENT, Role.COMPANY))
                    .forEach(user -> addContact(contacts, user));
        }

        contacts.remove(currentUserId);
        return contacts.values().stream()
                .sorted(Comparator.comparing(ContactResponse::name, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ConversationSummaryResponse> conversations(Long currentUserId) {
        return conversationRepository.findForUser(currentUserId).stream()
                .map(conversation -> summary(conversation, currentUserId))
                .toList();
    }

    @Transactional
    public ConversationSummaryResponse startConversation(Long currentUserId, Long recipientUserId, String messageBody) {
        if (currentUserId.equals(recipientUserId)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_RECIPIENT",
                    "You cannot start a conversation with yourself.");
        }

        boolean allowed = contacts(currentUserId).stream()
                .anyMatch(contact -> contact.id().equals(recipientUserId));
        if (!allowed) {
            throw new ApiException(HttpStatus.FORBIDDEN, "CONTACT_NOT_ALLOWED",
                    "You cannot start a conversation with this user.");
        }

        User recipient = userRepository.findById(recipientUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND",
                        "Recipient was not found."));

        Conversation conversation = conversationRepository.findForUser(currentUserId).stream()
                .filter(candidate -> participantIds(candidate).size() == 2
                        && participantIds(candidate).contains(recipientUserId))
                .findFirst()
                .orElseGet(() -> createConversation(currentUserId, recipient));

        if (messageBody != null && !messageBody.isBlank()) {
            sendMessage(currentUserId, conversation.getId(), messageBody.trim());
        }

        return summary(conversation, currentUserId);
    }

    @Transactional
    public MessageResponse sendMessage(Long currentUserId, Long conversationId, String body) {
        requireParticipant(conversationId, currentUserId);
        User sender = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "USER_NOT_FOUND",
                        "Your account was not found."));
        Conversation conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "CONVERSATION_NOT_FOUND",
                        "Conversation was not found."));

        Message message = new Message();
        message.setConversation(conversation);
        message.setSender(sender);
        message.setBody(body.trim());
        message = messageRepository.save(message);

        participantRepository.findByConversation_IdAndUser_Id(conversationId, currentUserId)
                .ifPresent(participant -> {
                    participant.setLastReadAt(LocalDateTime.now(clock));
                    participantRepository.save(participant);
                });

        for (ConversationParticipant participant : participantRepository.findByConversation_Id(conversationId)) {
            if (!participant.getUser().getId().equals(currentUserId)) {
                notificationService.create(
                        participant.getUser().getId(),
                        "MESSAGE",
                        "New message from " + displayName(sender),
                        truncate(body.trim(), 200),
                        "CONVERSATION",
                        conversationId
                );
            }
        }

        return toMessage(message);
    }

    @Transactional
    public PageResponse<MessageResponse> messages(
            Long currentUserId,
            Long conversationId,
            int page,
            int size
    ) {
        requireParticipant(conversationId, currentUserId);
        int safeSize = Math.min(Math.max(1, size), 100);
        Pageable pageable = PageRequest.of(
                Math.max(0, page),
                safeSize,
                Sort.by(Sort.Direction.ASC, "sentAt")
        );
        Page<Message> messages = messageRepository.findByConversation_Id(conversationId, pageable);
        return PageResponse.from(messages.map(this::toMessage));
    }

    @Transactional
    public void markRead(Long currentUserId, Long conversationId) {
        requireParticipant(conversationId, currentUserId);
        LocalDateTime now = LocalDateTime.now(clock);
        messageRepository.markRead(conversationId, currentUserId, now);
        participantRepository.findByConversation_IdAndUser_Id(conversationId, currentUserId)
                .ifPresent(participant -> {
                    participant.setLastReadAt(now);
                    participantRepository.save(participant);
                });
    }

    private Conversation createConversation(Long currentUserId, User recipient) {
        User current = userRepository.findById(currentUserId).orElseThrow();
        Conversation conversation = conversationRepository.save(new Conversation());

        ConversationParticipant first = new ConversationParticipant(conversation, current);
        ConversationParticipant second = new ConversationParticipant(conversation, recipient);
        participantRepository.save(first);
        participantRepository.save(second);
        return conversation;
    }

    private void addContact(Map<Long, ContactResponse> contacts, User user) {
        if (user == null || contacts.containsKey(user.getId())) {
            return;
        }
        contacts.put(user.getId(), contact(user));
    }

    private ContactResponse contact(User user) {
        return switch (user.getRole()) {
            case STUDENT -> {
                StudentProfile profile = studentProfileRepository.findByUser_Id(user.getId()).orElse(null);
                String subtitle = profile == null ? "Student" :
                        profile.getStudentNumber()
                                + (profile.getProgram() == null ? "" : " · " + profile.getProgram());
                yield new ContactResponse(user.getId(), displayName(user), user.getEmail(), "STUDENT", subtitle);
            }
            case COMPANY -> {
                CompanyProfile profile = companyProfileRepository.findByUser_Id(user.getId()).orElse(null);
                String name = profile == null ? displayName(user) : profile.getCompanyName();
                String subtitle = profile == null ? "Company" :
                        (profile.getIndustry() == null ? "Company" : profile.getIndustry());
                yield new ContactResponse(user.getId(), name, user.getEmail(), "COMPANY", subtitle);
            }
            case COORDINATOR -> new ContactResponse(
                    user.getId(), displayName(user), user.getEmail(), "COORDINATOR", "OJT Coordinator");
            case ADMIN -> new ContactResponse(
                    user.getId(), displayName(user), user.getEmail(), "ADMIN", "Administrator");
        };
    }

    private ConversationSummaryResponse summary(Conversation conversation, Long currentUserId) {
        ConversationParticipant other = participantRepository.findByConversation_Id(conversation.getId()).stream()
                .filter(participant -> !participant.getUser().getId().equals(currentUserId))
                .findFirst()
                .orElse(null);

        if (other == null) {
            return new ConversationSummaryResponse(
                    conversation.getId(), null, "Conversation", "", null, null, 0);
        }

        ContactResponse contact = contact(other.getUser());
        Message last = messageRepository.findFirstByConversation_IdOrderBySentAtDesc(conversation.getId())
                .orElse(null);
        long unread = messageRepository.countByConversation_IdAndSender_IdNotAndReadAtIsNull(
                conversation.getId(), currentUserId);

        return new ConversationSummaryResponse(
                conversation.getId(),
                contact.id(),
                contact.name(),
                contact.role(),
                last == null ? null : truncate(last.getBody(), 100),
                last == null ? null : last.getSentAt(),
                unread
        );
    }

    private List<Long> participantIds(Conversation conversation) {
        return participantRepository.findByConversation_Id(conversation.getId()).stream()
                .map(participant -> participant.getUser().getId())
                .toList();
    }

    private void requireParticipant(Long conversationId, Long userId) {
        participantRepository.findByConversation_IdAndUser_Id(conversationId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "NOT_A_PARTICIPANT",
                        "You are not a participant in this conversation."));
    }

    private MessageResponse toMessage(Message message) {
        return new MessageResponse(
                message.getId(),
                message.getSender().getId(),
                displayName(message.getSender()),
                message.getBody(),
                message.getSentAt(),
                message.getReadAt() != null
        );
    }

    private String displayName(User user) {
        String name = ((user.getFirstName() == null ? "" : user.getFirstName()) + " "
                + (user.getLastName() == null ? "" : user.getLastName())).trim();
        return name.isBlank() ? (user.getEmail() == null ? "User #" + user.getId() : user.getEmail()) : name;
    }

    private String truncate(String value, int max) {
        if (value == null) return null;
        return value.length() <= max ? value : value.substring(0, max);
    }
}
