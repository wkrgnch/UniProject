package ru.uniproject.result.controller;

import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.time.LocalDateTime;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.uniproject.project.service.AcademicCalendar;
import ru.uniproject.result.entity.ResultFile;
import ru.uniproject.result.service.AssessmentService;
import ru.uniproject.result.service.Material;
import ru.uniproject.result.service.MaterialValidator;
import ru.uniproject.result.service.SubmissionService;

@Controller
public class SubmissionController {

    private final SubmissionService submissions;
    private final AssessmentService schedule;
    private final AcademicCalendar calendar;
    private final MaterialValidator validator;

    public SubmissionController(SubmissionService submissions, AssessmentService schedule,
                                AcademicCalendar calendar, MaterialValidator validator) {
        this.submissions = submissions;
        this.schedule = schedule;
        this.calendar = calendar;
        this.validator = validator;
    }

    @GetMapping("/coordinator/assessments")
    public String deadlines(Model model) {
        model.addAttribute("year", calendar.year(calendar.today()));
        model.addAttribute("periods", schedule.all());
        model.addAttribute("now", calendar.now());
        model.addAttribute("zone", AssessmentService.MOSCOW);
        return "assessments";
    }

    @PostMapping("/coordinator/assessments")
    public String schedule(Principal principal, @RequestParam String semester,
                           @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
                           LocalDateTime deadline, RedirectAttributes redirect) {
        try {
            schedule.schedule(principal.getName(), semester, deadline);
            redirect.addFlashAttribute("message", "Срок сдачи сохранён для всех проектов семестра.");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("problem", ex.getMessage());
        } catch (DataIntegrityViolationException ex) {
            redirect.addFlashAttribute("problem", "Обновите страницу и проверьте сохранённый срок.");
        }
        return "redirect:/coordinator/assessments";
    }

    @GetMapping("/student/results")
    public String student(Principal principal, Model model) {
        model.addAttribute("cards", submissions.studentCards(principal.getName()));
        model.addAttribute("limit", validator.limitMb());
        return results(model);
    }

    @GetMapping("/{role:supervisor|customer|coordinator}/projects/{id}/results")
    public String project(Principal principal, @PathVariable String role, @PathVariable Long id,
                          Model model, RedirectAttributes redirect) {
        try {
            model.addAttribute("cards", submissions.projectCards(role, principal.getName(), id));
            return results(model);
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("problem", ex.getMessage());
            return "redirect:/" + role + "/projects";
        }
    }

    private String results(Model model) {
        model.addAttribute("materials", Material.values());
        model.addAttribute("zone", AssessmentService.MOSCOW);
        model.addAttribute("now", calendar.now());
        return "results";
    }

    @PostMapping("/student/results/{projectId}/{periodId}")
    public String upload(Principal principal, @PathVariable Long projectId, @PathVariable Long periodId,
                         @RequestParam String kind, @RequestParam MultipartFile file,
                         RedirectAttributes redirect) {
        try {
            Material material = Material.from(kind);
            byte[] data = validator.read(file, material);
            submissions.upload(principal.getName(), projectId, periodId, material,
                    file.getOriginalFilename(), data);
            redirect.addFlashAttribute("message", "Файл сохранён для всей команды.");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("problem", ex.getMessage());
        }
        return "redirect:/student/results";
    }

    @GetMapping("/{role:student|supervisor|customer|coordinator}/files/{id}")
    public ResponseEntity<byte[]> download(@PathVariable String role, @PathVariable Long id,
                                           Principal principal) {
        ResultFile file = submissions.download(role, principal.getName(), id);
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(file.getFileName(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(MediaType.parseMediaType(file.getFileType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(file.getFileData());
    }
}
