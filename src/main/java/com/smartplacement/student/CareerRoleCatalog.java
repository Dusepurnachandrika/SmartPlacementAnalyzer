package com.smartplacement.student;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;

@Component
public class CareerRoleCatalog {

    private final List<CareerRole> roles = List.of(
            role("Java Backend Developer",
                    requirement("Core Java", SkillRecommendationPriority.HIGH, "Java"),
                    requirement("OOP", SkillRecommendationPriority.HIGH, "Object-Oriented Programming"),
                    requirement("Data Structures and Algorithms", SkillRecommendationPriority.HIGH, "DSA"),
                    requirement("SQL", SkillRecommendationPriority.HIGH),
                    requirement("DBMS", SkillRecommendationPriority.MEDIUM, "Database Management Systems"),
                    requirement("Spring Boot", SkillRecommendationPriority.HIGH),
                    requirement("REST APIs", SkillRecommendationPriority.MEDIUM, "REST API"),
                    requirement("Hibernate/JPA", SkillRecommendationPriority.MEDIUM, "Hibernate", "JPA"),
                    requirement("Git", SkillRecommendationPriority.MEDIUM),
                    requirement("Testing", SkillRecommendationPriority.MEDIUM, "Software Testing"),
                    requirement("Basic System Design", SkillRecommendationPriority.LOW, "System Design")),
            role("Full Stack Developer",
                    requirement("HTML", SkillRecommendationPriority.HIGH),
                    requirement("CSS", SkillRecommendationPriority.HIGH),
                    requirement("JavaScript", SkillRecommendationPriority.HIGH, "JS"),
                    requirement("React", SkillRecommendationPriority.HIGH),
                    requirement("Java", SkillRecommendationPriority.MEDIUM, "Core Java"),
                    requirement("Spring Boot", SkillRecommendationPriority.MEDIUM),
                    requirement("SQL", SkillRecommendationPriority.MEDIUM),
                    requirement("REST APIs", SkillRecommendationPriority.MEDIUM, "REST API"),
                    requirement("Git", SkillRecommendationPriority.LOW)),
            role("Python Developer",
                    requirement("Python", SkillRecommendationPriority.HIGH),
                    requirement("OOP", SkillRecommendationPriority.HIGH, "Object-Oriented Programming"),
                    requirement("Data Structures and Algorithms", SkillRecommendationPriority.HIGH, "DSA"),
                    requirement("SQL", SkillRecommendationPriority.MEDIUM),
                    requirement("REST APIs", SkillRecommendationPriority.MEDIUM, "REST API"),
                    requirement("Git", SkillRecommendationPriority.MEDIUM),
                    requirement("Testing", SkillRecommendationPriority.MEDIUM, "Software Testing"),
                    requirement("Basic System Design", SkillRecommendationPriority.LOW, "System Design")),
            role("Frontend Developer",
                    requirement("HTML", SkillRecommendationPriority.HIGH),
                    requirement("CSS", SkillRecommendationPriority.HIGH),
                    requirement("JavaScript", SkillRecommendationPriority.HIGH, "JS"),
                    requirement("React", SkillRecommendationPriority.HIGH),
                    requirement("Accessibility", SkillRecommendationPriority.MEDIUM, "Web Accessibility"),
                    requirement("Git", SkillRecommendationPriority.MEDIUM),
                    requirement("Testing", SkillRecommendationPriority.LOW, "Software Testing")),
            role("Data Analyst",
                    requirement("SQL", SkillRecommendationPriority.HIGH),
                    requirement("Statistics", SkillRecommendationPriority.HIGH),
                    requirement("Python", SkillRecommendationPriority.HIGH),
                    requirement("Excel", SkillRecommendationPriority.MEDIUM, "Microsoft Excel"),
                    requirement("Data Visualization", SkillRecommendationPriority.MEDIUM),
                    requirement("Pandas", SkillRecommendationPriority.MEDIUM),
                    requirement("Data Cleaning", SkillRecommendationPriority.MEDIUM),
                    requirement("Git", SkillRecommendationPriority.LOW)),
            role("Software Engineer",
                    requirement("OOP", SkillRecommendationPriority.HIGH, "Object-Oriented Programming"),
                    requirement("Data Structures and Algorithms", SkillRecommendationPriority.HIGH, "DSA"),
                    requirement("Java", SkillRecommendationPriority.HIGH, "Core Java"),
                    requirement("Python", SkillRecommendationPriority.MEDIUM),
                    requirement("SQL", SkillRecommendationPriority.MEDIUM),
                    requirement("Operating Systems", SkillRecommendationPriority.MEDIUM),
                    requirement("Computer Networks", SkillRecommendationPriority.LOW),
                    requirement("Git", SkillRecommendationPriority.MEDIUM),
                    requirement("Testing", SkillRecommendationPriority.MEDIUM, "Software Testing"))
    );

    public List<String> roleNames() {
        return roles.stream().map(CareerRole::name).toList();
    }

    public Optional<CareerRole> findRole(String roleName) {
        if (roleName == null || roleName.isBlank()) {
            return Optional.empty();
        }
        return roles.stream()
                .filter(role -> role.name().equalsIgnoreCase(roleName.trim()))
                .findFirst();
    }

    public Optional<Requirement> findRequirement(String roleName, String skillName) {
        if (skillName == null || skillName.isBlank()) {
            return Optional.empty();
        }
        String normalized = SkillNameNormalizer.normalize(skillName);
        return findRole(roleName)
                .flatMap(role -> role.requirements().stream()
                        .filter(requirement -> requirement.names().stream()
                                .anyMatch(name -> SkillNameNormalizer.normalize(name).equals(normalized)))
                        .findFirst());
    }

    public String canonicalSkillName(String roleName, String skillName) {
        return findRequirement(roleName, skillName)
                .map(Requirement::skillName)
                .orElse(skillName == null ? "" : skillName.trim());
    }

    private static CareerRole role(String name, Requirement... requirements) {
        return new CareerRole(name, List.of(requirements));
    }

    private static Requirement requirement(
            String skillName,
            SkillRecommendationPriority priority,
            String... aliases) {
        return new Requirement(skillName, priority, List.of(aliases));
    }

    public record CareerRole(String name, List<Requirement> requirements) {
        public CareerRole {
            requirements = List.copyOf(requirements);
        }
    }

    public record Requirement(
            String skillName,
            SkillRecommendationPriority priority,
            List<String> aliases
    ) {
        public Requirement {
            aliases = List.copyOf(aliases);
        }

        public List<String> names() {
            return Stream.concat(Stream.of(skillName), aliases.stream())
                    .toList();
        }
    }
}
