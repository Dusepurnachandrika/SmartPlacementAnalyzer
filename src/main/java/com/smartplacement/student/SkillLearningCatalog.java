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
        add(plans, "Core Java", LearningLevel.BEGINNER, 14,
                "Build a practical Java foundation with language syntax, collections, exceptions, and core APIs.",
                List.of("Write small programs using classes, collections, and exception handling.",
                        "Use the Java documentation to understand standard library APIs."),
                resource("Dev.java: Learn Java", "https://dev.java/learn/"),
                resource("Java SE 21 Documentation", "https://docs.oracle.com/en/java/javase/21/"));
        add(plans, "OOP", LearningLevel.BEGINNER, 7,
                "Apply object-oriented design concepts to organize maintainable programs.",
                List.of("Model a small problem with classes and interfaces.",
                        "Explain encapsulation, inheritance, abstraction, and polymorphism."),
                resource("Object-Oriented Programming Concepts", "https://docs.oracle.com/javase/tutorial/java/concepts/"));
        add(plans, "DBMS", LearningLevel.BEGINNER, 7,
                "Learn how relational database systems organize, query, and protect data.",
                List.of("Explain tables, keys, relationships, and normalization basics.",
                        "Describe transactions and common consistency guarantees."),
                resource("PostgreSQL: What Is a Relational Database?", "https://www.postgresql.org/docs/current/tutorial-concepts.html"));
        add(plans, "REST APIs", LearningLevel.INTERMEDIATE, 7,
                "Design and consume resource-oriented APIs using HTTP conventions.",
                List.of("Design resource URLs and choose HTTP methods and status codes.",
                        "Build or document a small JSON API contract."),
                resource("Web API Design Best Practices", "https://learn.microsoft.com/en-us/azure/architecture/best-practices/api-design"),
                resource("MDN: HTTP Overview", "https://developer.mozilla.org/en-US/docs/Web/HTTP/Guides/Overview"));
        add(plans, "Hibernate/JPA", LearningLevel.INTERMEDIATE, 10,
                "Map Java domain models to relational data and manage persistence with JPA.",
                List.of("Map entities and relationships with JPA annotations.",
                        "Use repositories and transactions for a small persistence workflow."),
                resource("Spring Data JPA Reference", "https://docs.spring.io/spring-data/jpa/reference/"));
        add(plans, "Testing", LearningLevel.BEGINNER, 7,
                "Use automated tests to validate behavior and prevent regressions.",
                List.of("Write focused unit tests for normal and edge cases.",
                        "Use assertions and test doubles without hiding failures."),
                resource("JUnit 5 User Guide", "https://junit.org/junit5/docs/current/user-guide/"));
        add(plans, "Basic System Design", LearningLevel.INTERMEDIATE, 10,
                "Develop a foundation in designing reliable systems from requirements and trade-offs.",
                List.of("Break a small application into components and data flows.",
                        "Discuss scaling, availability, and storage trade-offs at a basic level."),
                resource("AWS Well-Architected Framework", "https://docs.aws.amazon.com/wellarchitected/latest/framework/welcome.html"));
        add(plans, "Accessibility", LearningLevel.BEGINNER, 5,
                "Build web interfaces that are usable with assistive technologies and varied input methods.",
                List.of("Use semantic HTML and accessible names for controls.",
                        "Check keyboard navigation, focus visibility, and color contrast."),
                resource("MDN: Accessibility", "https://developer.mozilla.org/en-US/docs/Web/Accessibility"));
        add(plans, "Statistics", LearningLevel.BEGINNER, 10,
                "Use descriptive statistics and basic inference to interpret datasets.",
                List.of("Summarize data with distributions and measures of center and spread.",
                        "Explain sampling, correlation, and uncertainty in plain language."),
                resource("Khan Academy: Statistics and Probability", "https://www.khanacademy.org/math/statistics-probability"));
        add(plans, "Excel", LearningLevel.BEGINNER, 7,
                "Use spreadsheets to clean, summarize, and communicate tabular data.",
                List.of("Clean a small dataset and use formulas, sorting, and filters.",
                        "Create a pivot table or chart that answers a specific question."),
                resource("Microsoft Excel Help and Learning", "https://support.microsoft.com/excel"));
        add(plans, "Data Visualization", LearningLevel.BEGINNER, 7,
                "Select clear charts and communicate data findings without misleading presentation.",
                List.of("Choose chart types that fit common comparison and trend questions.",
                        "Create a chart with readable labels, units, and a concise takeaway."),
                resource("Data Visualization: A Practical Introduction", "https://socviz.co/"));
        add(plans, "Pandas", LearningLevel.INTERMEDIATE, 10,
                "Analyze structured datasets with pandas DataFrames and common transformations.",
                List.of("Load tabular data and inspect its shape, types, and missing values.",
                        "Filter, group, join, and summarize data with DataFrames."),
                resource("pandas Getting Started", "https://pandas.pydata.org/docs/getting_started/index.html"));
        add(plans, "Data Cleaning", LearningLevel.BEGINNER, 7,
                "Prepare data for analysis by handling missing, inconsistent, and duplicate values.",
                List.of("Identify and document data quality issues in a sample dataset.",
                        "Apply a repeatable cleaning workflow and verify its results."),
                resource("OpenRefine: Learning", "https://openrefine.org/docs"));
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
