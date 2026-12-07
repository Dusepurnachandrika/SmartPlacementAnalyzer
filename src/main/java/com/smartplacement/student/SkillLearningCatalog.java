package com.smartplacement.student;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class SkillLearningCatalog {

    private static final Map<String, Plan> PLANS = buildPlans();

    public Optional<Plan> find(String skillName) {
        if (skillName == null || skillName.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(PLANS.get(SkillNameNormalizer.normalize(skillName)));
    }

    private static Map<String, Plan> buildPlans() {
        Map<String, Plan> plans = new HashMap<>();
        add(plans, "Java", LearningLevel.INTERMEDIATE, 14,
                "Build a foundation in modern Java syntax, object-oriented design, and core APIs.",
                List.of("Use classes, interfaces, collections, and exceptions.",
                        "Write and run a small Java application."),
                resource("Java Learning", "https://dev.java/learn/"),
                resource("Java SE 21 Documentation", "https://docs.oracle.com/en/java/javase/21/"));
        add(plans, "Spring Boot", LearningLevel.INTERMEDIATE, 14,
                "Create Java applications with Spring Boot configuration and application conventions.",
                List.of("Create and configure a Spring Boot application.",
                        "Build a REST endpoint and understand dependency injection."),
                resource("Spring Guides", "https://spring.io/guides"),
                resource("Spring Boot Reference Documentation", "https://docs.spring.io/spring-boot/reference/"));
        add(plans, "SQL", LearningLevel.BEGINNER, 10,
                "Learn relational querying fundamentals, including filtering, joins, and aggregation.",
                List.of("Write SELECT queries with filters and sorting.",
                        "Join tables and aggregate query results."),
                resource("PostgreSQL Tutorial", "https://www.postgresql.org/docs/current/tutorial.html"));
        add(plans, "MySQL", LearningLevel.BEGINNER, 8,
                "Learn to create, query, and manage relational data using MySQL.",
                List.of("Create tables and query data with SQL.",
                        "Use joins, indexes, and basic transaction operations."),
                resource("MySQL 8.4 Reference Manual", "https://dev.mysql.com/doc/refman/8.4/en/"));
        add(plans, "PostgreSQL", LearningLevel.INTERMEDIATE, 8,
                "Use PostgreSQL to define relational data and query it with PostgreSQL SQL features.",
                List.of("Create tables and use common PostgreSQL data types.",
                        "Query related data and understand transactions."),
                resource("PostgreSQL Tutorial", "https://www.postgresql.org/docs/current/tutorial.html"));
        add(plans, "REST API", LearningLevel.INTERMEDIATE, 7,
                "Understand resource-oriented API design and HTTP interactions.",
                List.of("Design resource URLs and HTTP methods for an API.",
                        "Choose appropriate status codes and request or response formats."),
                resource("Web API Design Best Practices", "https://learn.microsoft.com/en-us/azure/architecture/best-practices/api-design"),
                resource("Overview of HTTP", "https://developer.mozilla.org/en-US/docs/Web/HTTP/Guides/Overview"));
        add(plans, "Git", LearningLevel.BEGINNER, 5,
                "Track source changes and collaborate with a distributed version control workflow.",
                List.of("Create commits and inspect project history.",
                        "Use branches and merge changes safely."),
                resource("Git Documentation", "https://git-scm.com/docs"));
        add(plans, "GitHub", LearningLevel.BEGINNER, 4,
                "Collaborate on repositories using GitHub's review and contribution workflows.",
                List.of("Work with repositories, branches, and pull requests.",
                        "Review changes and resolve collaboration feedback."),
                resource("GitHub Skills", "https://learn.github.com/skills"));
        add(plans, "Docker", LearningLevel.INTERMEDIATE, 7,
                "Package applications and their dependencies into portable containers.",
                List.of("Build and run a container image.",
                        "Use a Dockerfile and manage container configuration."),
                resource("Docker Learn", "https://docs.docker.com/learn/"));
        add(plans, "Kubernetes", LearningLevel.ADVANCED, 14,
                "Understand container orchestration and deploy workloads to a Kubernetes cluster.",
                List.of("Deploy and inspect an application using Kubernetes resources.",
                        "Understand services, scaling, and basic configuration."),
                resource("Kubernetes Tutorials", "https://kubernetes.io/docs/tutorials/"));
        add(plans, "AWS", LearningLevel.INTERMEDIATE, 14,
                "Build foundational cloud knowledge using AWS services and learning paths.",
                List.of("Identify core cloud concepts and common AWS services.",
                        "Practice navigating AWS learning paths for a selected use case."),
                resource("AWS Skill Builder", "https://skillbuilder.aws/"));
        add(plans, "Azure", LearningLevel.INTERMEDIATE, 14,
                "Build foundational cloud knowledge and explore Azure services and learning paths.",
                List.of("Identify core cloud concepts and common Azure services.",
                        "Navigate Microsoft Learn training for a selected Azure use case."),
                resource("Training for Azure", "https://learn.microsoft.com/en-us/training/azure/"));
        add(plans, "HTML", LearningLevel.BEGINNER, 5,
                "Structure accessible web content using semantic HTML elements.",
                List.of("Create a document with headings, links, lists, and forms.",
                        "Choose semantic elements to describe page content."),
                resource("Structuring Content with HTML", "https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Structuring_content"));
        add(plans, "CSS", LearningLevel.BEGINNER, 7,
                "Style web pages with CSS selectors, the box model, and basic layout techniques.",
                List.of("Apply selectors, colors, spacing, and typography.",
                        "Use the box model and basic layout properties."),
                resource("CSS Styling Basics", "https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Styling_basics"));
        add(plans, "JavaScript", LearningLevel.INTERMEDIATE, 14,
                "Write browser-side programs using JavaScript language fundamentals.",
                List.of("Use values, control flow, functions, and objects.",
                        "Work with arrays and asynchronous operations."),
                resource("JavaScript Guide", "https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide"));
        add(plans, "React", LearningLevel.INTERMEDIATE, 14,
                "Build interactive user interfaces from reusable React components.",
                List.of("Create components and pass data with props.",
                        "Manage component state and render lists and events."),
                resource("React Learn", "https://react.dev/learn"));
        add(plans, "Python", LearningLevel.BEGINNER, 14,
                "Learn Python syntax and use its built-in collections and modules.",
                List.of("Write functions and use core data structures.",
                        "Organize code into modules and handle exceptions."),
                resource("The Python Tutorial", "https://docs.python.org/3/tutorial/"));
        add(plans, "Data Structures and Algorithms", LearningLevel.INTERMEDIATE, 30,
                "Study core data structures and algorithmic techniques for solving computational problems.",
                List.of("Compare common data structures and their trade-offs.",
                        "Analyze algorithm correctness and asymptotic complexity."),
                resource("MIT OpenCourseWare: Introduction to Algorithms",
                        "https://ocw.mit.edu/courses/6-006-introduction-to-algorithms-fall-2011/"));
        add(plans, "Operating Systems", LearningLevel.INTERMEDIATE, 14,
                "Explore operating system mechanisms for processes, memory, and persistent storage.",
                List.of("Explain processes, scheduling, and concurrency basics.",
                        "Describe virtual memory and file-system concepts."),
                resource("Operating Systems: Three Easy Pieces", "https://pages.cs.wisc.edu/~remzi/OSTEP/"));
        add(plans, "Computer Networks", LearningLevel.INTERMEDIATE, 14,
                "Understand how networked devices exchange data and how common network layers fit together.",
                List.of("Describe network devices, protocols, and communication paths.",
                        "Explain common network types and basic connectivity concepts."),
                resource("What Is Computer Networking?", "https://www.cisco.com/site/us/en/learn/topics/networking/what-is-computer-networking.html"));
        return Map.copyOf(plans);
    }

    private static void add(
            Map<String, Plan> plans,
            String skillName,
            LearningLevel learningLevel,
            int estimatedDurationDays,
            String description,
            List<String> learningObjectives,
            LearningResource... learningResources) {
        plans.put(
                SkillNameNormalizer.normalize(skillName),
                new Plan(
                        learningLevel,
                        estimatedDurationDays,
                        description,
                        learningObjectives,
                        List.of(learningResources)
                )
        );
    }

    private static LearningResource resource(String title, String url) {
        return new LearningResource(title, url);
    }

    public record Plan(
            LearningLevel learningLevel,
            int estimatedDurationDays,
            String description,
            List<String> learningObjectives,
            List<LearningResource> learningResources
    ) {
        public Plan {
            learningObjectives = List.copyOf(learningObjectives);
            learningResources = List.copyOf(learningResources);
        }
    }
}
