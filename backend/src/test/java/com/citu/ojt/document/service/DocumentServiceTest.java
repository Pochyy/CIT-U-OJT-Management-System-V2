package com.citu.ojt.document.service;

import com.citu.ojt.audit.AuditService;
import com.citu.ojt.common.error.ApiException;
import com.citu.ojt.company.repository.CompanyProfileRepository;
import com.citu.ojt.document.api.DocumentView;
import com.citu.ojt.document.domain.Document;
import com.citu.ojt.document.domain.DocumentOwnerType;
import com.citu.ojt.document.domain.DocumentStatus;
import com.citu.ojt.document.domain.DocumentType;
import com.citu.ojt.document.repository.DocumentRepository;
import com.citu.ojt.document.repository.DocumentTypeRepository;
import com.citu.ojt.security.AuthPrincipal;
import com.citu.ojt.storage.StorageService;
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
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DocumentServiceTest {

    @Mock
    private DocumentTypeRepository documentTypeRepository;
    @Mock
    private DocumentRepository documentRepository;
    @Mock
    private StudentProfileRepository studentProfileRepository;
    @Mock
    private CompanyProfileRepository companyProfileRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private StorageService storageService;
    @Mock
    private AuditService auditService;

    private DocumentService documentService;
    private DocumentType resumeType;
    private StudentProfile student;
    private User studentUser;

    @BeforeEach
    void setUp() {
        documentService = new DocumentService(
                documentTypeRepository,
                documentRepository,
                studentProfileRepository,
                companyProfileRepository,
                userRepository,
                storageService,
                auditService,
                Clock.fixed(Instant.parse("2026-02-01T00:00:00Z"), ZoneOffset.UTC)
        );

        resumeType = new DocumentType(
                "STUDENT_RESUME", DocumentOwnerType.STUDENT, "Resume / CV", "Updated resume", true, true);

        studentUser = new User();
        studentUser.setId(1L);
        studentUser.setEmail("student@example.com");
        studentUser.setFirstName("Demo");
        studentUser.setLastName("Student");
        studentUser.setRole(Role.STUDENT);
        studentUser.setStatus(UserStatus.PENDING_VERIFICATION);

        student = new StudentProfile();
        student.setId(10L);
        student.setUser(studentUser);
        student.setStudentNumber("2026-0001");
        student.setVerificationStatus("PENDING");

        when(studentProfileRepository.existsById(10L)).thenReturn(true);
        when(studentProfileRepository.findById(10L)).thenReturn(Optional.of(student));
        when(studentProfileRepository.save(any(StudentProfile.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        when(documentTypeRepository.findByCodeAndOwnerType("STUDENT_RESUME", DocumentOwnerType.STUDENT))
                .thenReturn(Optional.of(resumeType));
        when(documentTypeRepository.findByOwnerTypeAndRequiredTrueAndActiveTrue(DocumentOwnerType.STUDENT))
                .thenReturn(List.of(resumeType));
        when(documentTypeRepository.findByOwnerTypeAndActiveTrueOrderByIdAsc(DocumentOwnerType.STUDENT))
                .thenReturn(List.of(resumeType));

        when(storageService.store(any(), any(), any()))
                .thenReturn(new StorageService.StoredObject("stored-key.pdf", "checksum", 42));
        when(documentRepository.save(any(Document.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void listsRequiredTypesWithMissingDocuments() {
        when(documentRepository.findByOwnerTypeAndOwnerIdOrderByDocumentType_IdAsc(
                DocumentOwnerType.STUDENT, 10L)).thenReturn(List.of());

        List<DocumentView> views = documentService.listForOwner(DocumentOwnerType.STUDENT, 10L);

        assertThat(views).hasSize(1);
        assertThat(views.get(0).uploaded()).isFalse();
        assertThat(views.get(0).status()).isEqualTo("PENDING");
        assertThat(views.get(0).typeCode()).isEqualTo("STUDENT_RESUME");
    }

    @Test
    void uploadsDocumentAndResetsStatusToPending() throws Exception {
        MultipartFile file = pdfFile("%PDF-1.4\nresume\n");
        when(documentRepository.findByOwnerTypeAndOwnerIdAndDocumentType_Id(
                DocumentOwnerType.STUDENT, 10L, null)).thenReturn(Optional.empty());
        when(documentRepository.findByOwnerTypeAndOwnerIdOrderByDocumentType_IdAsc(
                DocumentOwnerType.STUDENT, 10L)).thenReturn(List.of());

        DocumentView view = documentService.upload(
                DocumentOwnerType.STUDENT, 10L, "student_resume", file, 1L);

        assertThat(view.uploaded()).isTrue();
        assertThat(view.status()).isEqualTo("PENDING");
        assertThat(view.downloadUrl()).contains("/api/v1/documents/");
        verify(storageService).store(any(), eq("resume.pdf"), eq("application/pdf"));
        verify(auditService).record(eq(1L), eq("DOCUMENT_UPLOAD"), eq("DOCUMENT"), any(), any(), anyMap());
    }

    @Test
    void rejectsUnsupportedFileType() throws Exception {
        MultipartFile file = mock(MultipartFile.class);
        when(file.isEmpty()).thenReturn(false);
        when(file.getSize()).thenReturn(11L);
        when(file.getBytes()).thenReturn("not a pdf".getBytes(StandardCharsets.UTF_8));
        when(file.getOriginalFilename()).thenReturn("notes.txt");

        assertThatThrownBy(() -> documentService.upload(
                DocumentOwnerType.STUDENT, 10L, "STUDENT_RESUME", file, 1L))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getCode()).isEqualTo("UNSUPPORTED_FILE_TYPE"));
    }

    @Test
    void reviewsDocumentAndVerifiesOwnerWhenAllRequiredAreVerified() {
        Document document = new Document();
        document.setOwnerType(DocumentOwnerType.STUDENT);
        document.setOwnerId(10L);
        document.setDocumentType(resumeType);
        document.setStorageKey("stored-key.pdf");
        document.setOriginalName("resume.pdf");
        document.setMimeType("application/pdf");
        document.setSizeBytes(42L);
        document.setStatus(DocumentStatus.PENDING);
        ReflectionTestUtils.setField(document, "id", 5L);

        User reviewer = new User();
        reviewer.setId(99L);
        reviewer.setFirstName("OJT");
        reviewer.setLastName("Coordinator");
        reviewer.setRole(Role.COORDINATOR);
        reviewer.setStatus(UserStatus.ACTIVE);

        when(documentRepository.findById(5L)).thenReturn(Optional.of(document));
        when(documentRepository.findByOwnerTypeAndOwnerIdOrderByDocumentType_IdAsc(
                DocumentOwnerType.STUDENT, 10L)).thenReturn(List.of(document));
        when(userRepository.findById(99L)).thenReturn(Optional.of(reviewer));

        var item = documentService.review(5L, DocumentStatus.VERIFIED, "Looks good", 99L);

        assertThat(item.status()).isEqualTo("VERIFIED");
        assertThat(item.reviewedBy()).isEqualTo("OJT Coordinator");
        assertThat(student.getVerificationStatus()).isEqualTo("VERIFIED");
        assertThat(student.getVerifiedAt()).isNotNull();
        assertThat(studentUser.getStatus()).isEqualTo(UserStatus.ACTIVE);
        verify(auditService).record(eq(99L), eq("DOCUMENT_REVIEW"), eq("DOCUMENT"), eq(5L), anyMap(), anyMap());
    }

    @Test
    void downloadEnforcesStudentOwnership() {
        Document document = new Document();
        document.setOwnerType(DocumentOwnerType.STUDENT);
        document.setOwnerId(10L);
        document.setStorageKey("stored-key.pdf");
        document.setOriginalName("resume.pdf");
        document.setMimeType("application/pdf");
        document.setSizeBytes(4L);

        when(documentRepository.findById(5L)).thenReturn(Optional.of(document));
        when(studentProfileRepository.findByUser_Id(1L)).thenReturn(Optional.of(student));
        when(storageService.open("stored-key.pdf"))
                .thenReturn(new ByteArrayInputStream("data".getBytes(StandardCharsets.UTF_8)));

        var downloaded = documentService.download(
                5L, new AuthPrincipal(1L, "student@example.com", Role.STUDENT));

        assertThat(downloaded.filename()).isEqualTo("resume.pdf");
        assertThat(downloaded.contentType()).isEqualTo("application/pdf");
    }

    @Test
    void blocksAnotherStudentFromDownloading() {
        Document document = new Document();
        document.setOwnerType(DocumentOwnerType.STUDENT);
        document.setOwnerId(10L);
        document.setStorageKey("stored-key.pdf");
        document.setOriginalName("resume.pdf");

        StudentProfile other = new StudentProfile();
        other.setId(11L);
        other.setUser(studentUser);

        when(documentRepository.findById(5L)).thenReturn(Optional.of(document));
        when(studentProfileRepository.findByUser_Id(2L)).thenReturn(Optional.of(other));

        assertThatThrownBy(() -> documentService.download(
                5L, new AuthPrincipal(2L, "other@example.com", Role.STUDENT)))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void allowsCoordinatorToDownloadAnyDocument() {
        Document document = new Document();
        document.setOwnerType(DocumentOwnerType.STUDENT);
        document.setOwnerId(10L);
        document.setStorageKey("stored-key.pdf");
        document.setOriginalName("resume.pdf");
        document.setMimeType("application/pdf");
        document.setSizeBytes(4L);

        when(documentRepository.findById(5L)).thenReturn(Optional.of(document));
        when(storageService.open("stored-key.pdf"))
                .thenReturn(new ByteArrayInputStream("data".getBytes(StandardCharsets.UTF_8)));

        var downloaded = documentService.download(
                5L, new AuthPrincipal(99L, "coordinator@citu.edu", Role.COORDINATOR));

        assertThat(downloaded.filename()).isEqualTo("resume.pdf");
    }

    private MultipartFile pdfFile(String content) throws Exception {
        byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
        MultipartFile file = mock(MultipartFile.class);
        when(file.isEmpty()).thenReturn(false);
        when(file.getSize()).thenReturn((long) bytes.length);
        when(file.getBytes()).thenReturn(bytes);
        when(file.getOriginalFilename()).thenReturn("resume.pdf");
        return file;
    }
}

