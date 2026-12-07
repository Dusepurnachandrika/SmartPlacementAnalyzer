package com.smartplacement.job;

import com.smartplacement.security.JwtPrincipal;
import com.smartplacement.student.Skill;
import com.smartplacement.student.SkillNameNormalizer;
import com.smartplacement.student.Student;
import com.smartplacement.student.StudentNotFoundException;
import com.smartplacement.student.StudentRepository;
import com.smartplacement.user.UserRole;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class JobSkillMatchService {

    private final JobRepository jobRepository;
    private final StudentRepository studentRepository;

    public JobSkillMatchService(JobRepository jobRepository, StudentRepository studentRepository) {
        this.jobRepository = jobRepository;
        this.studentRepository = studentRepository;
    }

    @Transactional(readOnly = true)
    public JobSkillMatchResponse analyze(Long jobId, JwtPrincipal principal) {
        Student student = requireStudent(principal);
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new JobNotFoundException(jobId));

        return calculate(job, student.getSkills());
    }

    public JobSkillMatchResponse calculate(Job job, Collection<Skill> savedSkills) {
        LinkedHashMap<String, String> requiredSkills = parseRequiredSkills(job.getRequiredSkills());
        Set<String> studentSkills = savedSkills.stream()
                .map(Skill::getName)
                .map(SkillNameNormalizer::normalize)
                .collect(Collectors.toSet());

        List<String> matchedSkills = new ArrayList<>();
        List<String> missingSkills = new ArrayList<>();
        requiredSkills.forEach((normalized, displayName) -> {
            if (studentSkills.contains(normalized)) {
                matchedSkills.add(displayName);
            } else {
                missingSkills.add(displayName);
            }
        });

        int totalRequiredSkills = requiredSkills.size();
        int matchedCount = matchedSkills.size();
        BigDecimal matchPercentage = totalRequiredSkills == 0
                ? BigDecimal.ZERO.setScale(2)
                : BigDecimal.valueOf(matchedCount)
                        .multiply(BigDecimal.valueOf(100))
                        .divide(BigDecimal.valueOf(totalRequiredSkills), 2, RoundingMode.HALF_UP);

        return new JobSkillMatchResponse(
                job.getId(),
                job.getTitle(),
                totalRequiredSkills,
                List.copyOf(matchedSkills),
                List.copyOf(missingSkills),
                matchedCount,
                missingSkills.size(),
                matchPercentage
        );
    }

    public List<String> requiredSkillNames(String requiredSkills) {
        return List.copyOf(parseRequiredSkills(requiredSkills).values());
    }

    private Student requireStudent(JwtPrincipal principal) {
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

    private LinkedHashMap<String, String> parseRequiredSkills(String requiredSkills) {
        LinkedHashMap<String, String> skills = new LinkedHashMap<>();
        if (requiredSkills == null || requiredSkills.isBlank()) {
            return skills;
        }
        for (String value : requiredSkills.split(",", -1)) {
            String name = value.trim();
            if (!name.isEmpty()) {
                skills.putIfAbsent(SkillNameNormalizer.normalize(name), name);
            }
        }
        return skills;
    }
}
