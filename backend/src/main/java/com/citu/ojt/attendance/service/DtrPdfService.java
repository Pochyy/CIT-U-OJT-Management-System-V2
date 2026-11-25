package com.citu.ojt.attendance.service;

import com.citu.ojt.application.domain.Application;
import com.citu.ojt.attendance.domain.AttendanceSession;
import com.citu.ojt.attendance.repository.AttendanceRepository;
import com.citu.ojt.common.error.ApiException;
import com.citu.ojt.leave.domain.LeaveRequest;
import com.citu.ojt.leave.domain.LeaveStatus;
import com.citu.ojt.leave.repository.LeaveRequestRepository;
import com.citu.ojt.placement.domain.Placement;
import com.citu.ojt.placement.repository.PlacementRepository;
import com.citu.ojt.term.domain.TermHoliday;
import com.citu.ojt.term.repository.TermHolidayRepository;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class DtrPdfService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("MMM d, yyyy");
    private static final DateTimeFormatter DAY_FMT = DateTimeFormatter.ofPattern("EEE");
    private static final Color MAROON = new Color(123, 17, 19);
    private static final Color INK = new Color(30, 30, 35);

    private final AttendanceRepository attendanceRepository;
    private final PlacementRepository placementRepository;
    private final TermHolidayRepository holidayRepository;
    private final LeaveRequestRepository leaveRepository;

    public DtrPdfService(
            AttendanceRepository attendanceRepository,
            PlacementRepository placementRepository,
            TermHolidayRepository holidayRepository,
            LeaveRequestRepository leaveRepository
    ) {
        this.attendanceRepository = attendanceRepository;
        this.placementRepository = placementRepository;
        this.holidayRepository = holidayRepository;
        this.leaveRepository = leaveRepository;
    }

    @Transactional(readOnly = true)
    public byte[] generate(Application application, LocalDate from, LocalDate to) {
        LocalDate start = from == null ? application.getInternship().getStartDate() : from;
        LocalDate end = to == null ? LocalDate.now() : to;
        if (end.isBefore(start)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_DATE_RANGE",
                    "The end date must be on or after the start date.");
        }
        if (start.plusDays(370).isBefore(end)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "DATE_RANGE_TOO_LARGE",
                    "DTR ranges are limited to 370 days.");
        }

        Placement placement = placementRepository.findByApplication_Id(application.getId()).orElse(null);
        Long termId = placement != null && placement.getEnrollment() != null
                ? placement.getEnrollment().getTerm().getId()
                : null;
        Map<LocalDate, String> holidays = new HashMap<>();
        if (termId != null) {
            for (TermHoliday holiday : holidayRepository
                    .findByTerm_IdAndHolidayDateBetween(termId, start, end)) {
                holidays.put(holiday.getHolidayDate(), holiday.getName());
            }
        }

        Map<LocalDate, String> leaves = new HashMap<>();
        for (LeaveRequest leave : leaveRepository
                .findByApplication_IdAndStatus(application.getId(), LeaveStatus.APPROVED)) {
            LocalDate cursor = leave.getStartDate().isBefore(start) ? start : leave.getStartDate();
            LocalDate last = leave.getEndDate().isAfter(end) ? end : leave.getEndDate();
            while (!cursor.isAfter(last)) {
                leaves.put(cursor, leave.getLeaveType().name());
                cursor = cursor.plusDays(1);
            }
        }

        Map<LocalDate, AttendanceSession> sessions = new HashMap<>();
        for (AttendanceSession session : attendanceRepository
                .findByApplication_IdAndWorkDateBetweenOrderByWorkDateAsc(
                        application.getId(), start, end)) {
            sessions.put(session.getWorkDate(), session);
        }

        return render(application, placement, start, end, sessions, holidays, leaves);
    }

    private byte[] render(
            Application application,
            Placement placement,
            LocalDate start,
            LocalDate end,
            Map<LocalDate, AttendanceSession> sessions,
            Map<LocalDate, String> holidays,
            Map<LocalDate, String> leaves
    ) {
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(document, output);
            document.open();

            Paragraph brand = new Paragraph("CIT-U OJT MANAGEMENT SYSTEM",
                    new Font(Font.HELVETICA, 10, Font.BOLD, MAROON));
            brand.setAlignment(Element.ALIGN_CENTER);
            document.add(brand);

            Paragraph title = new Paragraph("Daily Time Record",
                    new Font(Font.HELVETICA, 20, Font.BOLD, INK));
            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingBefore(8);
            document.add(title);

            String studentName = fullName(application);
            Paragraph student = new Paragraph(
                    studentName + "  ·  " + application.getStudent().getStudentNumber()
                            + "\n" + application.getInternship().getPositionTitle()
                            + "  ·  " + application.getInternship().getCompany().getCompanyName()
                            + "\n" + DATE_FMT.format(start) + " – " + DATE_FMT.format(end),
                    new Font(Font.HELVETICA, 10, Font.NORMAL, INK));
            student.setAlignment(Element.ALIGN_CENTER);
            student.setLeading(16);
            student.setSpacingBefore(8);
            document.add(student);

            PdfPTable table = new PdfPTable(new float[]{1.1f, 0.7f, 0.9f, 0.9f, 0.7f, 0.9f, 2.2f});
            table.setWidthPercentage(100);
            table.setSpacingBefore(18);
            addHeader(table, "Date");
            addHeader(table, "Day");
            addHeader(table, "Time In");
            addHeader(table, "Time Out");
            addHeader(table, "Hours");
            addHeader(table, "Status");
            addHeader(table, "Remarks");

            int totalMinutes = 0;
            LocalDate cursor = start;
            while (!cursor.isAfter(end)) {
                if (!isWeekend(cursor)) {
                    AttendanceSession session = sessions.get(cursor);
                    String status;
                    String remarks = "";
                    String timeIn = "—";
                    String timeOut = "—";
                    String hours = "—";

                    if (holidays.containsKey(cursor)) {
                        status = "HOLIDAY";
                        remarks = holidays.get(cursor);
                    } else if (leaves.containsKey(cursor)) {
                        status = "LEAVE";
                        remarks = leaves.get(cursor);
                    } else if (session != null) {
                        status = session.getStatus().name();
                        timeIn = session.getTimeIn() == null ? "—" : session.getTimeIn().toString();
                        timeOut = session.getTimeOut() == null ? "—" : session.getTimeOut().toString();
                        if (session.getMinutesWorked() != null) {
                            totalMinutes += session.getMinutesWorked();
                            hours = String.format(java.util.Locale.ENGLISH, "%.1f",
                                    session.getMinutesWorked() / 60.0);
                        }
                        remarks = session.getRemarks() == null ? "" : session.getRemarks();
                    } else if (cursor.isBefore(LocalDate.now())) {
                        status = "ABSENT";
                    } else {
                        status = "—";
                    }

                    addCell(table, DATE_FMT.format(cursor));
                    addCell(table, DAY_FMT.format(cursor));
                    addCell(table, timeIn);
                    addCell(table, timeOut);
                    addCell(table, hours);
                    addCell(table, status);
                    addCell(table, remarks);
                }
                cursor = cursor.plusDays(1);
            }

            document.add(table);

            Paragraph total = new Paragraph(
                    "Total for period: " + String.format(java.util.Locale.ENGLISH, "%.1f",
                            totalMinutes / 60.0) + " hours",
                    new Font(Font.HELVETICA, 11, Font.BOLD, INK));
            total.setSpacingBefore(12);
            document.add(total);

            Paragraph supervisor = new Paragraph(
                    "Supervisor: " + (placement != null && placement.getSupervisor() != null
                            ? (placement.getSupervisor().getFirstName() + " "
                                    + placement.getSupervisor().getLastName()).trim()
                            : "____________________________"),
                    new Font(Font.HELVETICA, 10, Font.NORMAL, INK));
            supervisor.setSpacingBefore(28);
            document.add(supervisor);

            Paragraph signatures = new Paragraph(
                    "\n\n____________________________          ____________________________\n"
                            + "Student signature                                      Company supervisor signature",
                    new Font(Font.HELVETICA, 9, Font.NORMAL, new Color(90, 90, 96)));
            signatures.setSpacingBefore(18);
            document.add(signatures);

            document.close();
            return output.toByteArray();
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to generate DTR PDF", ex);
        }
    }

    private void addHeader(PdfPTable table, String text) {
        PdfPCell cell = new PdfPCell(new Phrase(text,
                new Font(Font.HELVETICA, 8, Font.BOLD, Color.WHITE)));
        cell.setBackgroundColor(MAROON);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setPadding(5);
        table.addCell(cell);
    }

    private void addCell(PdfPTable table, String text) {
        PdfPCell cell = new PdfPCell(new Phrase(text == null ? "" : text,
                new Font(Font.HELVETICA, 8, Font.NORMAL, INK)));
        cell.setPadding(4);
        table.addCell(cell);
    }

    private boolean isWeekend(LocalDate date) {
        return date.getDayOfWeek() == DayOfWeek.SATURDAY || date.getDayOfWeek() == DayOfWeek.SUNDAY;
    }

    private String fullName(Application application) {
        String name = ((application.getStudent().getUser().getFirstName() == null
                ? "" : application.getStudent().getUser().getFirstName()) + " "
                + (application.getStudent().getUser().getLastName() == null
                ? "" : application.getStudent().getUser().getLastName())).trim();
        return name.isBlank() ? application.getStudent().getStudentNumber() : name;
    }
}
