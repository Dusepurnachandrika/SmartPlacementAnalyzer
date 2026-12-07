package com.smartplacement.student;

import com.smartplacement.security.JwtPrincipal;
import com.smartplacement.user.UserRole;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StudentSkillsService {

    private static final int MAX_SKILLS = 50;
    private static final int MAX_SKILL_NAME_LENGTH = 80;

    private final StudentRepository studentRepository;
    private final SkillRepository skillRepository;
    private final SkillCatalogService skillCatalogService;

    public StudentSkillsService(
            StudentRepository studentRepository,
            SkillRepository skillRepository,
            SkillCatalogService skillCatalogService) {
        this.studentRepository = studentRepository;
        this.skillRepository = skillRepository;
        this.skillCatalogService = skillCatalogService;
    }

    @Transactional(readOnly = true)
    public StudentSkillsResponse getSkills(JwtPrincipal principal) {
        Student student = requireOwnStudent(principal);
        return response(student.getSkills().stream().map(Skill::getName).toList());
    }

    @Transactional
    public StudentSkillsResponse replaceSkills(JwtPrincipal principal, StudentSkillsRequest request) {
        Student student = requireOwnStudent(principal);
        List<String> names = normalize(request);
        List<Skill> skills = names.stream()
                .map(this::getOrCreateManagedSkill)
                .toList();

        student.getSkills().clear();
        student.getSkills().addAll(skills);
        return response(names);
    }

    private Skill getOrCreateManagedSkill(String name) {
        Skill skill;
        try {
            skill = skillCatalogService.getOrCreate(name);
        } catch (DataIntegrityViolationException concurrentCreate) {
            if (!isSkillNameConflict(concurrentCreate)) {
                throw concurrentCreate;
            }
            skill = skillCatalogService.findByName(name)
                    .orElseThrow(() -> new IllegalStateException(
                            "Skill could not be resolved after concurrent creation",
                            concurrentCreate
                    ));
        }
        return skillRepository.getReferenceById(skill.getId());
    }

    private boolean isSkillNameConflict(Throwable exception) {
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            if (cause instanceof ConstraintViolationException violation
                    && "uk_skills_name".equalsIgnoreCase(violation.getConstraintName())) {
                return true;
            }
        }
        return false;
    }

    private Student requireOwnStudent(JwtPrincipal principal) {
        if (principal == null || principal.role() != UserRole.STUDENT) {
            throw new AccessDeniedException("Access denied");
        }
        Long userId = principal.userId();
        if (userId == null || userId <= 0) {
            throw new AccessDeniedException("Access denied");
        }
        return studentRepository.findOneByUser_Id(userId)
                .orElseThrow(StudentNotFoundException::new);
    }

    private List<String> normalize(StudentSkillsRequest request) {
        if (request == null || request.skills() == null) {
            throw new InvalidStudentSkillsException("skills must not be null");
        }
        if (request.skills().size() > MAX_SKILLS) {
            throw new InvalidStudentSkillsException("a student may have at most 50 skills");
        }

        LinkedHashMap<String, String> unique = new LinkedHashMap<>();
        for (String value : request.skills()) {
            if (value == null) {
                throw new InvalidStudentSkillsException("skill names must not be blank");
            }
            String name = value.trim();
            if (name.isEmpty()) {
                throw new InvalidStudentSkillsException("skill names must not be blank");
            }
            if (name.length() > MAX_SKILL_NAME_LENGTH) {
                throw new InvalidStudentSkillsException("skill names must be at most 80 characters");
            }
            unique.putIfAbsent(SkillNameNormalizer.normalize(name), name);
        }
        return new ArrayList<>(unique.values());
    }

    private StudentSkillsResponse response(List<String> names) {
        return new StudentSkillsResponse(names.stream()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList());
    }
}
