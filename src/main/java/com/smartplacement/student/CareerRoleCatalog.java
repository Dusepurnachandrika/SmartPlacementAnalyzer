package com.smartplacement.student;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;

@Component
public class CareerRoleCatalog {

    private final List<CareerRole> roles = List.of(
            role("Java Backend Developer",
                    requirement("Java", SkillRecommendationPriority.HIGH, "Core Java"),
                    requirement("OOP", SkillRecommendationPriority.HIGH, "Object-Oriented Programming"),
                    requirement("Collections", SkillRecommendationPriority.HIGH, "Java Collections"),
                    requirement("SQL", SkillRecommendationPriority.HIGH),
                    requirement("Git", SkillRecommendationPriority.MEDIUM),
                    requirement("Maven", SkillRecommendationPriority.MEDIUM),
                    requirement("Data Structures and Algorithms", SkillRecommendationPriority.HIGH, "DSA"),
                    requirement("Spring Boot", SkillRecommendationPriority.HIGH),
                    requirement("REST APIs", SkillRecommendationPriority.MEDIUM, "REST API"),
                    requirement("Hibernate/JPA", SkillRecommendationPriority.MEDIUM, "Hibernate", "JPA"),
                    requirement("JUnit", SkillRecommendationPriority.MEDIUM, "JUnit 5")),
            role("Python Developer",
                    requirement("Python", SkillRecommendationPriority.HIGH),
                    requirement("OOP in Python", SkillRecommendationPriority.HIGH, "Python OOP", "OOP"),
                    requirement("SQL", SkillRecommendationPriority.HIGH),
                    requirement("Git", SkillRecommendationPriority.MEDIUM),
                    requirement("Data Structures and Algorithms", SkillRecommendationPriority.MEDIUM, "DSA"),
                    requirement("Django or Flask", SkillRecommendationPriority.HIGH, "Django", "Flask"),
                    requirement("REST APIs", SkillRecommendationPriority.MEDIUM, "REST API"),
                    requirement("Testing with pytest", SkillRecommendationPriority.MEDIUM, "pytest")),
            role("Full Stack Developer",
                    requirement("HTML", SkillRecommendationPriority.HIGH),
                    requirement("CSS", SkillRecommendationPriority.HIGH),
                    requirement("SQL", SkillRecommendationPriority.HIGH),
                    requirement("Git", SkillRecommendationPriority.MEDIUM),
                    requirement("Testing", SkillRecommendationPriority.LOW, "Software Testing"),
                    requirement("JavaScript", SkillRecommendationPriority.HIGH, "JS"),
                    requirement("TypeScript", SkillRecommendationPriority.MEDIUM, "TS"),
                    requirement("React", SkillRecommendationPriority.HIGH),
                    requirement("Node.js", SkillRecommendationPriority.MEDIUM, "Node"),
                    requirement("Express.js", SkillRecommendationPriority.MEDIUM, "Express"),
                    requirement("REST API Integration", SkillRecommendationPriority.MEDIUM, "API Integration")),
            role("Frontend Developer",
                    requirement("HTML", SkillRecommendationPriority.HIGH),
                    requirement("CSS", SkillRecommendationPriority.HIGH),
                    requirement("Responsive Design", SkillRecommendationPriority.HIGH, "Responsive Web Design"),
                    requirement("Accessibility", SkillRecommendationPriority.MEDIUM, "Web Accessibility"),
                    requirement("Git", SkillRecommendationPriority.MEDIUM),
                    requirement("JavaScript", SkillRecommendationPriority.HIGH, "JS"),
                    requirement("TypeScript", SkillRecommendationPriority.MEDIUM, "TS"),
                    requirement("React", SkillRecommendationPriority.HIGH),
                    requirement("REST API Integration", SkillRecommendationPriority.MEDIUM, "API Integration")),
            role("Backend Developer",
                    requirement("HTTP Fundamentals", SkillRecommendationPriority.HIGH, "HTTP"),
                    requirement("Backend Fundamentals", SkillRecommendationPriority.HIGH),
                    requirement("SQL", SkillRecommendationPriority.HIGH),
                    requirement("Git", SkillRecommendationPriority.MEDIUM),
                    requirement("Testing", SkillRecommendationPriority.MEDIUM, "Software Testing"),
                    requirement("Data Modeling", SkillRecommendationPriority.MEDIUM),
                    requirement("REST APIs", SkillRecommendationPriority.HIGH, "REST API"),
                    requirement("Authentication", SkillRecommendationPriority.MEDIUM),
                    requirement("Basic System Design", SkillRecommendationPriority.LOW, "System Design")),
            role("React Developer",
                    requirement("HTML", SkillRecommendationPriority.HIGH),
                    requirement("CSS", SkillRecommendationPriority.HIGH),
                    requirement("Git", SkillRecommendationPriority.MEDIUM),
                    requirement("JavaScript", SkillRecommendationPriority.HIGH, "JS"),
                    requirement("TypeScript", SkillRecommendationPriority.MEDIUM, "TS"),
                    requirement("React", SkillRecommendationPriority.HIGH),
                    requirement("JSX", SkillRecommendationPriority.MEDIUM),
                    requirement("State Management", SkillRecommendationPriority.MEDIUM),
                    requirement("REST API Integration", SkillRecommendationPriority.MEDIUM, "API Integration"),
                    requirement("Component Testing", SkillRecommendationPriority.LOW)),
            role("Android Developer",
                    requirement("Kotlin", SkillRecommendationPriority.HIGH),
                    requirement("Git", SkillRecommendationPriority.MEDIUM),
                    requirement("Android SDK", SkillRecommendationPriority.HIGH),
                    requirement("Jetpack Compose", SkillRecommendationPriority.HIGH),
                    requirement("Android Architecture", SkillRecommendationPriority.MEDIUM),
                    requirement("REST APIs", SkillRecommendationPriority.MEDIUM, "REST API"),
                    requirement("Local Data Persistence", SkillRecommendationPriority.MEDIUM),
                    requirement("Android Testing", SkillRecommendationPriority.LOW)),
            role("iOS Developer",
                    requirement("Swift", SkillRecommendationPriority.HIGH),
                    requirement("Git", SkillRecommendationPriority.MEDIUM),
                    requirement("iOS SDK", SkillRecommendationPriority.HIGH),
                    requirement("SwiftUI", SkillRecommendationPriority.HIGH),
                    requirement("iOS Architecture", SkillRecommendationPriority.MEDIUM),
                    requirement("REST API Integration", SkillRecommendationPriority.MEDIUM, "API Integration"),
                    requirement("Local Data Persistence", SkillRecommendationPriority.MEDIUM),
                    requirement("XCTest", SkillRecommendationPriority.LOW)),
            role("Data Analyst",
                    requirement("SQL", SkillRecommendationPriority.HIGH),
                    requirement("Excel", SkillRecommendationPriority.MEDIUM, "Microsoft Excel"),
                    requirement("Statistics", SkillRecommendationPriority.HIGH),
                    requirement("Data Visualization", SkillRecommendationPriority.MEDIUM),
                    requirement("Python for Data Analysis", SkillRecommendationPriority.HIGH, "Python"),
                    requirement("Pandas", SkillRecommendationPriority.MEDIUM),
                    requirement("Power BI or Tableau", SkillRecommendationPriority.MEDIUM, "Power BI", "Tableau")),
            role("Data Scientist",
                    requirement("Python", SkillRecommendationPriority.HIGH),
                    requirement("SQL", SkillRecommendationPriority.HIGH),
                    requirement("Statistics", SkillRecommendationPriority.HIGH),
                    requirement("Jupyter Notebooks", SkillRecommendationPriority.MEDIUM, "Jupyter"),
                    requirement("Data Visualization", SkillRecommendationPriority.MEDIUM),
                    requirement("Pandas", SkillRecommendationPriority.HIGH),
                    requirement("Probability", SkillRecommendationPriority.MEDIUM),
                    requirement("Machine Learning", SkillRecommendationPriority.HIGH, "ML"),
                    requirement("Feature Engineering", SkillRecommendationPriority.MEDIUM)),
            role("Machine Learning Engineer",
                    requirement("Python", SkillRecommendationPriority.HIGH),
                    requirement("Statistics", SkillRecommendationPriority.HIGH),
                    requirement("Probability", SkillRecommendationPriority.MEDIUM),
                    requirement("Feature Engineering", SkillRecommendationPriority.HIGH),
                    requirement("Machine Learning", SkillRecommendationPriority.HIGH, "ML"),
                    requirement("PyTorch", SkillRecommendationPriority.MEDIUM),
                    requirement("Docker", SkillRecommendationPriority.MEDIUM),
                    requirement("CI/CD", SkillRecommendationPriority.MEDIUM),
                    requirement("Model Serving", SkillRecommendationPriority.MEDIUM),
                    requirement("MLOps", SkillRecommendationPriority.LOW)),
            role("AI Engineer",
                    requirement("Python", SkillRecommendationPriority.HIGH),
                    requirement("LLM Fundamentals", SkillRecommendationPriority.HIGH),
                    requirement("Prompt Engineering", SkillRecommendationPriority.MEDIUM),
                    requirement("AI Safety", SkillRecommendationPriority.HIGH),
                    requirement("LLM API Integration", SkillRecommendationPriority.MEDIUM,
                            "REST API Integration", "API Integration"),
                    requirement("Retrieval-Augmented Generation", SkillRecommendationPriority.MEDIUM, "RAG"),
                    requirement("Vector Databases", SkillRecommendationPriority.MEDIUM, "Vector DB"),
                    requirement("LLM Evaluation", SkillRecommendationPriority.LOW, "Model Evaluation")),
            role("DevOps Engineer",
                    requirement("Linux", SkillRecommendationPriority.HIGH),
                    requirement("Shell Scripting", SkillRecommendationPriority.HIGH, "Bash"),
                    requirement("Git", SkillRecommendationPriority.HIGH),
                    requirement("Cloud Fundamentals", SkillRecommendationPriority.MEDIUM),
                    requirement("Networking", SkillRecommendationPriority.MEDIUM),
                    requirement("Docker", SkillRecommendationPriority.HIGH),
                    requirement("CI/CD", SkillRecommendationPriority.HIGH),
                    requirement("Terraform", SkillRecommendationPriority.MEDIUM),
                    requirement("Monitoring and Observability", SkillRecommendationPriority.LOW),
                    requirement("Kubernetes", SkillRecommendationPriority.MEDIUM)),
            role("Cloud Engineer",
                    requirement("Cloud Fundamentals", SkillRecommendationPriority.HIGH),
                    requirement("Linux", SkillRecommendationPriority.HIGH),
                    requirement("Networking", SkillRecommendationPriority.HIGH),
                    requirement("AWS", SkillRecommendationPriority.HIGH),
                    requirement("IAM", SkillRecommendationPriority.MEDIUM),
                    requirement("Cloud Networking", SkillRecommendationPriority.MEDIUM),
                    requirement("Terraform", SkillRecommendationPriority.MEDIUM),
                    requirement("Docker", SkillRecommendationPriority.MEDIUM),
                    requirement("Monitoring and Observability", SkillRecommendationPriority.LOW),
                    requirement("Kubernetes", SkillRecommendationPriority.LOW)),
            role("Cybersecurity Analyst",
                    requirement("Security Fundamentals", SkillRecommendationPriority.HIGH),
                    requirement("Linux", SkillRecommendationPriority.HIGH),
                    requirement("Python Scripting", SkillRecommendationPriority.MEDIUM, "Python"),
                    requirement("Networking", SkillRecommendationPriority.HIGH),
                    requirement("IAM", SkillRecommendationPriority.MEDIUM),
                    requirement("Vulnerability Management", SkillRecommendationPriority.MEDIUM),
                    requirement("SIEM", SkillRecommendationPriority.MEDIUM),
                    requirement("Incident Response", SkillRecommendationPriority.LOW)),
            role("Software Engineer",
                    requirement("Programming Fundamentals", SkillRecommendationPriority.HIGH),
                    requirement("OOP", SkillRecommendationPriority.HIGH, "Object-Oriented Programming"),
                    requirement("SQL", SkillRecommendationPriority.MEDIUM),
                    requirement("Git", SkillRecommendationPriority.HIGH),
                    requirement("Testing", SkillRecommendationPriority.MEDIUM, "Software Testing"),
                    requirement("Data Structures and Algorithms", SkillRecommendationPriority.HIGH, "DSA"),
                    requirement("Operating Systems", SkillRecommendationPriority.MEDIUM),
                    requirement("Computer Networks", SkillRecommendationPriority.MEDIUM),
                    requirement("Basic System Design", SkillRecommendationPriority.LOW, "System Design")),
            role("QA Automation Engineer",
                    requirement("Testing", SkillRecommendationPriority.HIGH, "Software Testing"),
                    requirement("Test Design", SkillRecommendationPriority.HIGH),
                    requirement("Python", SkillRecommendationPriority.HIGH),
                    requirement("Git", SkillRecommendationPriority.MEDIUM),
                    requirement("SQL", SkillRecommendationPriority.MEDIUM),
                    requirement("Testing with pytest", SkillRecommendationPriority.MEDIUM, "pytest"),
                    requirement("Playwright", SkillRecommendationPriority.HIGH),
                    requirement("API Testing", SkillRecommendationPriority.MEDIUM),
                    requirement("CI/CD", SkillRecommendationPriority.LOW)),
            role("Database Administrator",
                    requirement("SQL", SkillRecommendationPriority.HIGH),
                    requirement("DBMS", SkillRecommendationPriority.HIGH, "Database Management Systems"),
                    requirement("Linux", SkillRecommendationPriority.MEDIUM),
                    requirement("PostgreSQL", SkillRecommendationPriority.HIGH),
                    requirement("Backup and Recovery", SkillRecommendationPriority.MEDIUM),
                    requirement("Database Security", SkillRecommendationPriority.MEDIUM),
                    requirement("Monitoring and Observability", SkillRecommendationPriority.MEDIUM),
                    requirement("Performance Tuning", SkillRecommendationPriority.LOW)),
            role("Data Engineer",
                    requirement("Python", SkillRecommendationPriority.HIGH),
                    requirement("SQL", SkillRecommendationPriority.HIGH),
                    requirement("Git", SkillRecommendationPriority.MEDIUM),
                    requirement("Data Modeling", SkillRecommendationPriority.HIGH),
                    requirement("ETL", SkillRecommendationPriority.MEDIUM),
                    requirement("Data Warehousing", SkillRecommendationPriority.MEDIUM),
                    requirement("Apache Airflow", SkillRecommendationPriority.MEDIUM, "Airflow"),
                    requirement("AWS", SkillRecommendationPriority.MEDIUM),
                    requirement("Docker", SkillRecommendationPriority.MEDIUM),
                    requirement("Apache Spark", SkillRecommendationPriority.LOW, "Spark")),
            role(".NET Developer",
                    requirement("C#", SkillRecommendationPriority.HIGH, "C Sharp"),
                    requirement("OOP in C#", SkillRecommendationPriority.HIGH, "OOP", "Object-Oriented Programming"),
                    requirement("SQL Server", SkillRecommendationPriority.MEDIUM),
                    requirement("Git", SkillRecommendationPriority.MEDIUM),
                    requirement(".NET", SkillRecommendationPriority.HIGH, "Dotnet"),
                    requirement("ASP.NET Core", SkillRecommendationPriority.HIGH, "ASP.NET"),
                    requirement("REST APIs", SkillRecommendationPriority.MEDIUM, "REST API"),
                    requirement("Entity Framework Core", SkillRecommendationPriority.MEDIUM, "EF Core"),
                    requirement("xUnit", SkillRecommendationPriority.LOW))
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
