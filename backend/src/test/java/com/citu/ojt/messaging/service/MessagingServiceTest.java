package com.citu.ojt.messaging.service;

import com.citu.ojt.application.domain.Application;
import com.citu.ojt.application.repository.ApplicationRepository;
import com.citu.ojt.common.error.ApiException;
import com.citu.ojt.company.domain.CompanyProfile;
import com.citu.ojt.company.repository.CompanyProfileRepository;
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
import com.citu.ojt.user.domain.UserStatus;
import com.citu.ojt.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class MessagingServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private StudentProfileRepository studentProfileRepository;
    @Mock
    private CompanyProfileRepository companyProfileRepository;
    @Mock
    private ApplicationRepository applicationRepository;
    @Mock
    private ConversationRepository conversationRepository;
    @Mock
    private ConversationParticipantRepository participantRepository;
    @Mock
    private MessageRepository messageRepository;
    @Mock
    private NotificationService notificationService;

    private MessagingService messagingService;
    private User studentUser;
    private User companyUser;
    private User coordinatorUser;
    private Conversation conversation;

    @BeforeEach
    void setUp() {
        messagingService = new MessagingService(
                userRepository,
                studentProfileRepository,
                companyProfileRepository,
                applicationRepository,
                conversationRepository,
                participantRepository,
                messageRepository,
                notificationService,
                Clock.fixed(Instant.parse("2026-04-01T00:00:00Z"), ZoneOffset.UTC)
        );

        studentUser = user(2L, "student@example.com", "Demo", "Student", Role.STUDENT);
        companyUser = user(3L, "company@example.com", "Demo", "Company", Role.COMPANY);
        coordinatorUser = user(1L, "coordinator@citu.edu", "OJT", "Coordinator", Role.COORDINATOR);

        StudentProfile student = new StudentProfile();
        student.setId(10L);
        student.setUser(studentUser);
        student.setStudentNumber("2026-0001");
        student.setProgram("BSIT");
        student.setVerificationStatus("VERIFIED");

        CompanyProfile company = new CompanyProfile();
        company.setId(1L);
        company.setUser(companyUser);
        company.setCompanyName("Demo Partner Company");

        Application application = new Application();
        application.setStudent(student);
        application.setInternship(internship(company));
        application.setStatus(com.citu.ojt.application.domain.ApplicationStatus.ACCEPTED);

        when(userRepository.findById(2L)).thenReturn(Optional.of(studentUser));
        when(userRepository.findById(3L)).thenReturn(Optional.of(companyUser));
        when(userRepository.findByRole(Role.COORDINATOR)).thenReturn(List.of(coordinatorUser));
        when(userRepository.findByRoleIn(any())).thenReturn(List.of(studentUser, companyUser));
        when(studentProfileRepository.findByUser_Id(2L)).thenReturn(Optional.of(student));
        when(companyProfileRepository.findByUser_Id(3L)).thenReturn(Optional.of(company));
        when(applicationRepository.findByStudent_IdOrderByAppliedAtDesc(10L)).thenReturn(List.of(application));
        when(applicationRepository.findByInternship_Company_IdOrderByAppliedAtDesc(1L))
                .thenReturn(List.of(application));

        conversation = new Conversation();
        ReflectionTestUtils.setField(conversation, "id", 100L);
        when(conversationRepository.findById(100L)).thenReturn(Optional.of(conversation));
        when(conversationRepository.save(any(Conversation.class))).thenAnswer(invocation -> {
            Conversation saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 100L);
            return saved;
        });
        when(conversationRepository.findForUser(2L)).thenReturn(List.of());

        ConversationParticipant first = new ConversationParticipant(conversation, studentUser);
        ConversationParticipant second = new ConversationParticipant(conversation, companyUser);
        when(participantRepository.findByConversation_IdAndUser_Id(100L, 2L))
                .thenReturn(Optional.of(first));
        when(participantRepository.findByConversation_IdAndUser_Id(100L, 3L))
                .thenReturn(Optional.of(second));
        when(participantRepository.findByConversation_Id(100L)).thenReturn(List.of(first, second));
        when(participantRepository.save(any(ConversationParticipant.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(messageRepository.save(any(Message.class))).thenAnswer(invocation -> {
            Message message = invocation.getArgument(0);
            ReflectionTestUtils.setField(message, "id", 200L);
            ReflectionTestUtils.setField(message, "sentAt", LocalDateTime.now());
            return message;
        });
        when(messageRepository.findFirstByConversation_IdOrderBySentAtDesc(100L))
                .thenReturn(Optional.empty());
        when(messageRepository.countByConversation_IdAndSender_IdNotAndReadAtIsNull(100L, 2L))
                .thenReturn(0L);
    }

    @Test
    void studentContactsIncludeCompanyAndCoordinator() {
        var contacts = messagingService.contacts(2L);

        assertThat(contacts).extracting("id").containsExactlyInAnyOrder(3L, 1L);
        assertThat(contacts).extracting("name").contains("Demo Partner Company", "OJT Coordinator");
    }

    @Test
    void coordinatorContactsIncludeStudentsAndCompanies() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(coordinatorUser));

        var contacts = messagingService.contacts(1L);

        assertThat(contacts).extracting("id").containsExactlyInAnyOrder(2L, 3L);
    }

    @Test
    void startsConversationAndSendsFirstMessage() {
        var summary = messagingService.startConversation(2L, 3L, "Hello team");

        assertThat(summary.id()).isEqualTo(100L);
        assertThat(summary.otherUserId()).isEqualTo(3L);
        verify(participantRepository, org.mockito.Mockito.times(3))
                .save(any(ConversationParticipant.class));
        verify(messageRepository).save(any(Message.class));
        verify(notificationService).create(
                eq(3L), eq("MESSAGE"), any(), any(), eq("CONVERSATION"), eq(100L));
    }

    @Test
    void blocksMessageToConversationWhereUserIsNotParticipant() {
        when(participantRepository.findByConversation_IdAndUser_Id(100L, 4L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> messagingService.sendMessage(4L, 100L, "Hello"))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void marksConversationReadAndUpdatesParticipant() {
        messagingService.markRead(2L, 100L);

        verify(messageRepository).markRead(eq(100L), eq(2L), any(LocalDateTime.class));
        verify(participantRepository).save(any(ConversationParticipant.class));
    }

    private User user(Long id, String email, String first, String last, Role role) {
        User user = new User();
        user.setId(id);
        user.setEmail(email);
        user.setFirstName(first);
        user.setLastName(last);
        user.setRole(role);
        user.setStatus(UserStatus.ACTIVE);
        return user;
    }

    private com.citu.ojt.internship.domain.Internship internship(CompanyProfile company) {
        var internship = new com.citu.ojt.internship.domain.Internship();
        ReflectionTestUtils.setField(internship, "id", 20L);
        internship.setCompany(company);
        internship.setPositionTitle("Software Engineering Intern");
        internship.setDepartment("IT");
        internship.setDescription("Description");
        internship.setRequiredSkills(List.of("Java"));
        internship.setTotalSlots(1);
        internship.setAcceptedCount(1);
        internship.setRequiredHours(java.math.BigDecimal.valueOf(486));
        internship.setWorkSetup("Hybrid");
        internship.setStartDate(java.time.LocalDate.of(2026, 3, 2));
        internship.setDeadline(java.time.LocalDate.of(2026, 2, 20));
        internship.setStatus(com.citu.ojt.internship.domain.InternshipStatus.CLOSED);
        return internship;
    }
}
