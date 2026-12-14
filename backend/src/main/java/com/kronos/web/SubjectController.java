package com.kronos.web;

import com.kronos.service.SubjectService;
import com.kronos.web.dto.SubjectDto;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/subjects")
@RequiredArgsConstructor
public class SubjectController {
    private final SubjectService subjectService;

    @GetMapping
    @PreAuthorize("hasAuthority('SUBJECT_READ')")
    public List<SubjectDto> getAll() {
        return subjectService.getAllSubjects();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('SUBJECT_READ')")
    public SubjectDto getById(@PathVariable Long id) {
        return subjectService.getSubjectById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('SUBJECT_WRITE')")
    public SubjectDto create(@Valid @RequestBody SubjectDto dto) {
        return subjectService.createSubject(dto);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('SUBJECT_WRITE')")
    public SubjectDto update(@PathVariable Long id, @Valid @RequestBody SubjectDto dto) {
        return subjectService.updateSubject(id, dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('SUBJECT_WRITE')")
    public void delete(@PathVariable Long id) {
        subjectService.deleteSubject(id);
    }
}