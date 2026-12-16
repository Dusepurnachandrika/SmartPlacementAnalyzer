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
        add(plans, "Java", LearningLevel.BEGINNER, 14,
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
        add(plans, "Python for Data Analysis", LearningLevel.BEGINNER, 10,
                "Use Python to explore, clean, and summarize datasets for analytical questions.",
                List.of("Load tabular data and inspect its structure and quality.",
                        "Produce a small analysis with clear summary statistics and findings."),
                resource("pandas Getting Started", "https://pandas.pydata.org/docs/getting_started/index.html"));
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
        add(plans, "Networking", LearningLevel.INTERMEDIATE, 10,
                "Understand network addressing, routing, and common transport and application protocols.",
                List.of("Explain IP addresses, DNS, ports, and basic routing.",
                        "Trace a client request through the network layers."),
                resource("Cisco: Networking Basics", "https://www.cisco.com/site/us/en/learn/topics/networking/what-is-computer-networking.html"));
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
                resource("ISTQB Foundation Level Overview",
                        "https://www.istqb.org/certifications/certified-tester-foundation-level"));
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
        add(plans, "Collections", LearningLevel.BEGINNER, 5,
                "Choose and use Java collection types to store and process groups of data.",
                List.of("Select lists, sets, and maps for appropriate use cases.",
                        "Iterate and transform collections using Java APIs."),
                resource("The Java Tutorials: Collections", "https://docs.oracle.com/javase/tutorial/collections/"));
        add(plans, "Maven", LearningLevel.BEGINNER, 4,
                "Build Java projects and manage dependencies with Maven.",
                List.of("Read a project pom.xml and declare dependencies.",
                        "Run compile, test, and package lifecycle goals."),
                resource("Maven Getting Started Guide", "https://maven.apache.org/guides/getting-started/"));
        add(plans, "JUnit", LearningLevel.INTERMEDIATE, 5,
                "Write maintainable Java tests with JUnit Jupiter.",
                List.of("Write tests with setup, assertions, and parameterized cases.",
                        "Use test lifecycle hooks and organize tests by behavior."),
                resource("JUnit 5 User Guide", "https://junit.org/junit5/docs/current/user-guide/"));
        add(plans, "OOP in Python", LearningLevel.BEGINNER, 6,
                "Use Python classes and object-oriented techniques to structure programs.",
                List.of("Define classes, instances, methods, and simple inheritance.",
                        "Choose composition or inheritance for a small design task."),
                resource("Python Tutorial: Classes", "https://docs.python.org/3/tutorial/classes.html"));
        add(plans, "OOP in C#", LearningLevel.BEGINNER, 7,
                "Apply object-oriented design using C# classes, interfaces, and encapsulation.",
                List.of("Model a small domain with C# classes and interfaces.",
                        "Choose composition or inheritance and encapsulate mutable state."),
                resource("Microsoft Learn: Object-Oriented Programming in C#",
                        "https://learn.microsoft.com/en-us/dotnet/csharp/fundamentals/tutorials/oop"));
        add(plans, "Django or Flask", LearningLevel.INTERMEDIATE, 10,
                "Build a small Python web application using Django or Flask fundamentals.",
                List.of("Create routes or views that validate and return structured responses.",
                        "Connect a small application to templates or persistence."),
                resource("Django Getting Started", "https://docs.djangoproject.com/en/stable/intro/"),
                resource("Flask Tutorial", "https://flask.palletsprojects.com/en/stable/tutorial/"));
        add(plans, "Testing with pytest", LearningLevel.INTERMEDIATE, 6,
                "Test Python behavior and edge cases using pytest.",
                List.of("Write tests with clear assertions and fixtures.",
                        "Run targeted tests and interpret failure output."),
                resource("pytest Documentation", "https://docs.pytest.org/en/stable/"));
        add(plans, "TypeScript", LearningLevel.INTERMEDIATE, 10,
                "Add static types to JavaScript programs and model common application data safely.",
                List.of("Annotate functions, objects, and collections with useful types.",
                        "Use narrowing and interfaces to handle uncertain input."),
                resource("The TypeScript Handbook", "https://www.typescriptlang.org/docs/handbook/"));
        add(plans, "Responsive Design", LearningLevel.BEGINNER, 5,
                "Create layouts that remain usable across mobile, tablet, and desktop viewports.",
                List.of("Use fluid layouts and responsive breakpoints.",
                        "Verify content and controls at narrow and wide viewport sizes."),
                resource("MDN: Responsive Design", "https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/CSS_layout/Responsive_Design"));
        add(plans, "REST API Integration", LearningLevel.INTERMEDIATE, 5,
                "Connect a client application to a REST API and handle loading and error states.",
                List.of("Send requests and parse JSON responses safely.",
                        "Handle authentication, errors, and empty responses in the interface."),
                resource("MDN: Using the Fetch API", "https://developer.mozilla.org/en-US/docs/Web/API/Fetch_API/Using_Fetch"));
        add(plans, "Node.js", LearningLevel.INTERMEDIATE, 10,
                "Build server-side JavaScript programs using Node.js modules and runtime APIs.",
                List.of("Create a small Node.js command or HTTP application.",
                        "Use package scripts and asynchronous I/O safely."),
                resource("Node.js Learn", "https://nodejs.org/en/learn"));
        add(plans, "Express.js", LearningLevel.INTERMEDIATE, 7,
                "Create a small HTTP service with Express routes and middleware.",
                List.of("Define routes and middleware for a JSON API.",
                        "Validate request input and return suitable HTTP status codes."),
                resource("Express Getting Started", "https://expressjs.com/en/starter/installing.html"));
        add(plans, "HTTP Fundamentals", LearningLevel.BEGINNER, 5,
                "Understand HTTP requests, responses, methods, headers, and status codes.",
                List.of("Read request and response messages and identify their parts.",
                        "Choose methods and status codes for common web operations."),
                resource("MDN: Overview of HTTP", "https://developer.mozilla.org/en-US/docs/Web/HTTP/Guides/Overview"));
        add(plans, "Backend Fundamentals", LearningLevel.BEGINNER, 7,
                "Understand server-side application responsibilities and request processing.",
                List.of("Trace a request through routing, business logic, and persistence.",
                        "Separate transport concerns from domain behavior."),
                resource("MDN: Server-side Website Programming", "https://developer.mozilla.org/en-US/docs/Learn_web_development/Extensions/Server-side"));
        add(plans, "Data Modeling", LearningLevel.INTERMEDIATE, 7,
                "Represent application data and relationships in a maintainable model.",
                List.of("Identify entities, keys, and relationships for a small domain.",
                        "Normalize a relational model and explain its trade-offs."),
                resource("PostgreSQL Tutorial: Concepts", "https://www.postgresql.org/docs/current/tutorial-concepts.html"));
        add(plans, "Authentication", LearningLevel.INTERMEDIATE, 7,
                "Apply established authentication concepts to protect application resources.",
                List.of("Distinguish authentication from authorization.",
                        "Identify secure session, credential, and token-handling practices."),
                resource("OWASP Authentication Cheat Sheet", "https://cheatsheetseries.owasp.org/cheatsheets/Authentication_Cheat_Sheet.html"));
        add(plans, "JSX", LearningLevel.INTERMEDIATE, 4,
                "Use JSX to describe React interfaces and compose components.",
                List.of("Render values and collections safely from JSX.",
                        "Compose elements and components with clear props."),
                resource("React: Writing Markup with JSX", "https://react.dev/learn/writing-markup-with-jsx"));
        add(plans, "State Management", LearningLevel.INTERMEDIATE, 7,
                "Represent and update UI state predictably in component-based applications.",
                List.of("Choose local or shared state based on ownership.",
                        "Update state immutably and handle derived values."),
                resource("React: Managing State", "https://react.dev/learn/managing-state"));
        add(plans, "Component Testing", LearningLevel.INTERMEDIATE, 6,
                "Verify UI components through behavior-focused tests.",
                List.of("Test user-visible behavior rather than implementation details.",
                        "Cover loading, success, and error states with stable assertions."),
                resource("Vitest Guide", "https://vitest.dev/guide/"));
        add(plans, "Kotlin", LearningLevel.BEGINNER, 12,
                "Write Kotlin programs using its type system, functions, and null safety.",
                List.of("Use data classes, collections, and functions in a small program.",
                        "Handle nullable values explicitly and safely."),
                resource("Kotlin Learning Materials", "https://kotlinlang.org/docs/getting-started.html"));
        add(plans, "Android SDK", LearningLevel.INTERMEDIATE, 10,
                "Use Android platform APIs and application lifecycle concepts.",
                List.of("Build and run an Android app with activities and resources.",
                        "Handle lifecycle and configuration changes correctly."),
                resource("Android Developers: Build Your First App", "https://developer.android.com/training/basics/firstapp"));
        add(plans, "Jetpack Compose", LearningLevel.INTERMEDIATE, 10,
                "Build Android interfaces with declarative Compose UI.",
                List.of("Create composable UI elements with state and events.",
                        "Build a screen with lists, navigation, and previews."),
                resource("Android Developers: Jetpack Compose", "https://developer.android.com/develop/ui/compose"));
        add(plans, "Android Architecture", LearningLevel.INTERMEDIATE, 7,
                "Structure Android apps with clear UI, state, and data responsibilities.",
                List.of("Separate UI, domain, and data access concerns.",
                        "Use lifecycle-aware state and repository patterns."),
                resource("Android Developers: App Architecture", "https://developer.android.com/topic/architecture"));
        add(plans, "Local Data Persistence", LearningLevel.INTERMEDIATE, 7,
                "Persist mobile application data locally with appropriate storage choices.",
                List.of("Choose preferences or a local database for a use case.",
                        "Read and write local data without blocking the UI."),
                resource("Android Developers: Room", "https://developer.android.com/training/data-storage/room"));
        add(plans, "Android Testing", LearningLevel.INTERMEDIATE, 6,
                "Test Android application logic and UI behavior with platform test tools.",
                List.of("Write a unit test for app logic and a UI-level test for a flow.",
                        "Keep tests deterministic and isolate external dependencies."),
                resource("Android Developers: Testing", "https://developer.android.com/training/testing"));
        add(plans, "Swift", LearningLevel.BEGINNER, 12,
                "Write Swift programs using value types, functions, and optionals.",
                List.of("Model data with structs and enums.",
                        "Handle optionals and errors safely in a small program."),
                resource("The Swift Programming Language", "https://docs.swift.org/swift-book/documentation/the-swift-programming-language/"));
        add(plans, "iOS SDK", LearningLevel.INTERMEDIATE, 10,
                "Use core iOS SDK features and understand the app lifecycle.",
                List.of("Build and run an iOS application with platform APIs.",
                        "Handle application lifecycle and device configuration."),
                resource("Apple Developer: App Development", "https://developer.apple.com/tutorials/app-dev-training"));
        add(plans, "SwiftUI", LearningLevel.INTERMEDIATE, 10,
                "Build declarative iOS interfaces with SwiftUI.",
                List.of("Compose views and bind them to state.",
                        "Build a screen with navigation and reusable view components."),
                resource("Apple Developer: SwiftUI", "https://developer.apple.com/tutorials/swiftui"));
        add(plans, "iOS Architecture", LearningLevel.INTERMEDIATE, 7,
                "Organize iOS application UI, state, and data responsibilities.",
                List.of("Separate view presentation from business and data logic.",
                        "Choose clear data flow for a small feature."),
                resource("Apple Developer: App Architecture", "https://developer.apple.com/documentation/swiftui/managing-model-data-in-your-app"));
        add(plans, "XCTest", LearningLevel.INTERMEDIATE, 6,
                "Verify Swift and iOS app behavior using XCTest.",
                List.of("Write unit tests for normal and edge cases.",
                        "Use UI tests to verify a key interaction."),
                resource("Apple Developer: XCTest", "https://developer.apple.com/documentation/xctest"));
        add(plans, "Power BI or Tableau", LearningLevel.INTERMEDIATE, 8,
                "Build and communicate an interactive dashboard using Power BI or Tableau.",
                List.of("Prepare a dataset and select suitable visualizations.",
                        "Build a dashboard that answers a defined business question."),
                resource("Microsoft Learn: Power BI", "https://learn.microsoft.com/en-us/training/powerplatform/power-bi/"),
                resource("Tableau Learning", "https://www.tableau.com/learn/training"));
        add(plans, "Probability", LearningLevel.INTERMEDIATE, 8,
                "Use probability concepts to reason about uncertainty in data.",
                List.of("Calculate common conditional and joint probabilities.",
                        "Interpret random variables and common probability distributions."),
                resource("Khan Academy: Probability", "https://www.khanacademy.org/math/statistics-probability/probability-library"));
        add(plans, "Machine Learning", LearningLevel.INTERMEDIATE, 14,
                "Train and evaluate baseline supervised and unsupervised machine-learning models.",
                List.of("Prepare a dataset and establish a simple baseline model.",
                        "Evaluate a model with metrics appropriate to the task."),
                resource("scikit-learn: Getting Started", "https://scikit-learn.org/stable/getting_started.html"));
        add(plans, "Feature Engineering", LearningLevel.INTERMEDIATE, 10,
                "Prepare model inputs with reproducible feature transformations.",
                List.of("Identify leakage and encode or scale features appropriately.",
                        "Build preprocessing steps that can be reused during evaluation and serving."),
                resource("scikit-learn: Preprocessing Data", "https://scikit-learn.org/stable/modules/preprocessing.html"));
        add(plans, "Jupyter Notebooks", LearningLevel.BEGINNER, 4,
                "Use notebooks for exploratory analysis with reproducible code and explanations.",
                List.of("Create a notebook that combines code, outputs, and commentary.",
                        "Restart and run all cells to verify a reproducible result."),
                resource("Project Jupyter Documentation", "https://docs.jupyter.org/en/latest/"));
        add(plans, "PyTorch", LearningLevel.INTERMEDIATE, 14,
                "Build and train a small neural network with PyTorch.",
                List.of("Create tensors and a model with trainable parameters.",
                        "Train and evaluate a simple model with a repeatable loop."),
                resource("PyTorch Tutorials", "https://pytorch.org/tutorials/"));
        add(plans, "Model Serving", LearningLevel.ADVANCED, 10,
                "Expose a trained model through a versioned and observable inference interface.",
                List.of("Serve a model behind a validated API contract.",
                        "Measure latency and define safe model and input versioning."),
                resource("FastAPI Tutorial", "https://fastapi.tiangolo.com/tutorial/"));
        add(plans, "MLOps", LearningLevel.ADVANCED, 12,
                "Manage repeatable model training, deployment, and monitoring workflows.",
                List.of("Track data, code, and model versions for a training run.",
                        "Define a repeatable deployment and model-monitoring workflow."),
                resource("MLflow Documentation", "https://mlflow.org/docs/latest/"));
        add(plans, "LLM Fundamentals", LearningLevel.INTERMEDIATE, 8,
                "Understand the capabilities, limitations, and evaluation needs of large language models.",
                List.of("Explain tokens, context windows, and generation at a high level.",
                        "Identify common failure modes and suitable evaluation questions."),
                resource("Hugging Face NLP Course", "https://huggingface.co/learn/nlp-course/"));
        add(plans, "Prompt Engineering", LearningLevel.INTERMEDIATE, 5,
                "Write and evaluate prompts with clear instructions and bounded output expectations.",
                List.of("Specify task context, constraints, and output format.",
                        "Compare prompt variants against a small representative evaluation set."),
                resource("Google Cloud: Prompt Design Strategies", "https://cloud.google.com/vertex-ai/generative-ai/docs/learn/prompts/prompt-design-strategies"));
        add(plans, "Retrieval-Augmented Generation", LearningLevel.ADVANCED, 10,
                "Ground generated responses in retrieved source material and evaluate retrieval quality.",
                List.of("Create a small retrieval pipeline over a documented dataset.",
                        "Measure whether retrieved sources support generated answers."),
                resource("Microsoft Learn: Retrieval-Augmented Generation", "https://learn.microsoft.com/en-us/azure/search/retrieval-augmented-generation-overview"));
        add(plans, "Vector Databases", LearningLevel.ADVANCED, 8,
                "Store and retrieve vector embeddings while understanding indexing and relevance trade-offs.",
                List.of("Create and query a small vector collection.",
                        "Compare retrieval results and document relevance limitations."),
                resource("Weaviate Academy", "https://weaviate.io/developers/academy"));
        add(plans, "Model Evaluation", LearningLevel.ADVANCED, 8,
                "Evaluate model quality, failure cases, and task-specific performance.",
                List.of("Select metrics aligned with a model's intended task.",
                        "Review representative failures and record known limitations."),
                resource("Hugging Face Evaluate", "https://huggingface.co/docs/evaluate/index"));
        add(plans, "AI Safety", LearningLevel.INTERMEDIATE, 7,
                "Identify and mitigate risks in AI systems through evaluation and governance.",
                List.of("Document intended use, limitations, and foreseeable failure modes.",
                        "Apply a risk assessment and human review plan to a sample system."),
                resource("NIST AI Risk Management Framework", "https://www.nist.gov/itl/ai-risk-management-framework"));
        add(plans, "LLM API Integration", LearningLevel.INTERMEDIATE, 7,
                "Integrate a large language model API with validated inputs and reliable response handling.",
                List.of("Send a structured request and safely handle model responses and errors.",
                        "Account for latency, usage limits, and sensitive data in an integration."),
                resource("OpenAI API Documentation", "https://platform.openai.com/docs/overview"),
                resource("Gemini API Documentation", "https://ai.google.dev/gemini-api/docs"));
        add(plans, "LLM Evaluation", LearningLevel.ADVANCED, 8,
                "Evaluate language-model outputs for task quality, factual grounding, and safety.",
                List.of("Build a representative evaluation set and define task-specific criteria.",
                        "Review failures for unsupported claims, unsafe responses, and regressions."),
                resource("Hugging Face Evaluate", "https://huggingface.co/docs/evaluate/index"),
                resource("NIST AI Risk Management Framework", "https://www.nist.gov/itl/ai-risk-management-framework"));
        add(plans, "Linux", LearningLevel.BEGINNER, 8,
                "Use Linux command-line tools, files, users, and processes for routine administration.",
                List.of("Navigate files and inspect processes and logs.",
                        "Manage permissions and basic service operations."),
                resource("Linux Foundation: Introduction to Linux", "https://training.linuxfoundation.org/training/introduction-to-linux/"));
        add(plans, "Shell Scripting", LearningLevel.BEGINNER, 6,
                "Automate repeatable administrative tasks with shell scripts.",
                List.of("Write a script with arguments, variables, and exit codes.",
                        "Handle errors and quote input safely."),
                resource("GNU Bash Reference Manual", "https://www.gnu.org/software/bash/manual/"));
        add(plans, "CI/CD", LearningLevel.INTERMEDIATE, 7,
                "Automate build, test, and delivery checks in a continuous integration workflow.",
                List.of("Create a pipeline that runs tests on each change.",
                        "Publish build artifacts only after required checks pass."),
                resource("GitHub Actions Documentation", "https://docs.github.com/en/actions"));
        add(plans, "Terraform", LearningLevel.INTERMEDIATE, 10,
                "Describe infrastructure declaratively and manage changes through reviewable plans.",
                List.of("Define a small reusable infrastructure configuration.",
                        "Review planned changes and keep state and secrets protected."),
                resource("Terraform Tutorials", "https://developer.hashicorp.com/terraform/tutorials"));
        add(plans, "Cloud Fundamentals", LearningLevel.BEGINNER, 7,
                "Understand shared cloud concepts such as regions, identity, networking, and managed services.",
                List.of("Explain regions, availability, shared responsibility, and cost basics.",
                        "Map a small application to compute, storage, and network services."),
                resource("AWS Cloud Practitioner Essentials", "https://skillbuilder.aws/learn"));
        add(plans, "Monitoring and Observability", LearningLevel.INTERMEDIATE, 7,
                "Use logs, metrics, and traces to understand service health and diagnose issues.",
                List.of("Choose useful service-level metrics and structured log fields.",
                        "Trace a request across components and identify an alert threshold."),
                resource("OpenTelemetry Documentation", "https://opentelemetry.io/docs/"));
        add(plans, "Cloud Networking", LearningLevel.INTERMEDIATE, 8,
                "Design basic cloud network boundaries, routes, and private service connectivity.",
                List.of("Explain subnets, route tables, and security boundaries.",
                        "Sketch a private application network with controlled ingress and egress."),
                resource("AWS VPC Documentation", "https://docs.aws.amazon.com/vpc/latest/userguide/what-is-amazon-vpc.html"));
        add(plans, "IAM", LearningLevel.INTERMEDIATE, 7,
                "Apply identity and least-privilege access controls to cloud resources.",
                List.of("Define identities, roles, and scoped permissions.",
                        "Review a policy for excessive access and reduce its scope."),
                resource("AWS IAM User Guide", "https://docs.aws.amazon.com/IAM/latest/UserGuide/introduction.html"));
        add(plans, "Security Fundamentals", LearningLevel.BEGINNER, 7,
                "Understand core defensive security concepts, risk, and basic control selection.",
                List.of("Identify assets, threats, and protective controls for a small system.",
                        "Apply a security framework to prioritize defensive improvements."),
                resource("NIST Cybersecurity Framework", "https://www.nist.gov/cyberframework"));
        add(plans, "SIEM", LearningLevel.INTERMEDIATE, 7,
                "Use security event management concepts to investigate and triage alerts defensively.",
                List.of("Describe event ingestion, correlation, and alert triage.",
                        "Build a basic detection query over sample defensive telemetry."),
                resource("Microsoft Learn: Microsoft Sentinel", "https://learn.microsoft.com/en-us/training/paths/sc-200-utilize-siem-solution/"));
        add(plans, "Incident Response", LearningLevel.INTERMEDIATE, 7,
                "Prepare for and coordinate a defensive response to security incidents.",
                List.of("Document triage, escalation, containment, and recovery roles.",
                        "Walk through a tabletop incident scenario and record lessons learned."),
                resource("CISA Incident Response Resources", "https://www.cisa.gov/topics/cyber-threats-and-advisories/incident-detection-response-and-prevention"));
        add(plans, "Vulnerability Management", LearningLevel.INTERMEDIATE, 7,
                "Prioritize, remediate, and track vulnerabilities in owned systems.",
                List.of("Rank findings using exposure, impact, and available remediation.",
                        "Track remediation and verify fixes through approved processes."),
                resource("NIST Guide to Enterprise Patch Management", "https://csrc.nist.gov/pubs/sp/800/40/r4/final"));
        add(plans, "Python Scripting", LearningLevel.BEGINNER, 5,
                "Automate defensive analysis and routine data handling with Python scripts.",
                List.of("Read structured input and produce a repeatable report.",
                        "Validate inputs and handle errors without exposing sensitive data."),
                resource("The Python Tutorial", "https://docs.python.org/3/tutorial/"));
        add(plans, "Programming Fundamentals", LearningLevel.BEGINNER, 10,
                "Develop core programming skills using one chosen general-purpose language.",
                List.of("Use variables, control flow, functions, and data structures.",
                        "Build a small program and test normal and boundary cases."),
                resource("Harvard CS50: Introduction to Computer Science", "https://cs50.harvard.edu/x/"));
        add(plans, "Test Design", LearningLevel.BEGINNER, 6,
                "Design test cases that cover expected behavior, boundaries, and failure conditions.",
                List.of("Derive test cases from requirements and equivalence classes.",
                        "Prioritize high-risk paths and make expected outcomes explicit."),
                resource("ISTQB Foundation Level Overview", "https://www.istqb.org/certifications/certified-tester-foundation-level"));
        add(plans, "Playwright", LearningLevel.INTERMEDIATE, 8,
                "Automate browser workflows with reliable Playwright tests.",
                List.of("Write a browser test using role-based locators and assertions.",
                        "Isolate tests and verify user-visible outcomes."),
                resource("Playwright Documentation", "https://playwright.dev/docs/intro"));
        add(plans, "API Testing", LearningLevel.INTERMEDIATE, 6,
                "Validate API contracts, status codes, and error behavior.",
                List.of("Test successful, invalid, and unauthorized API requests.",
                        "Assert response fields and persistence effects where applicable."),
                resource("Postman Learning Center", "https://learning.postman.com/docs/getting-started/introduction/"));
        add(plans, "Backup and Recovery", LearningLevel.INTERMEDIATE, 7,
                "Plan database backups and verify recovery procedures.",
                List.of("Choose a backup approach for a database workload.",
                        "Perform a restore exercise and verify recovered data."),
                resource("PostgreSQL: Backup and Restore", "https://www.postgresql.org/docs/current/backup.html"));
        add(plans, "Database Security", LearningLevel.INTERMEDIATE, 7,
                "Protect database access and data with appropriate controls.",
                List.of("Apply least privilege to database accounts.",
                        "Review encryption, audit, and patching responsibilities."),
                resource("PostgreSQL: Database Roles", "https://www.postgresql.org/docs/current/user-manag.html"));
        add(plans, "Performance Tuning", LearningLevel.ADVANCED, 10,
                "Diagnose database bottlenecks using query plans and workload evidence.",
                List.of("Inspect a query plan and identify a likely bottleneck.",
                        "Measure a change and verify it improves the intended workload."),
                resource("PostgreSQL: Using EXPLAIN", "https://www.postgresql.org/docs/current/using-explain.html"));
        add(plans, "ETL", LearningLevel.INTERMEDIATE, 8,
                "Build repeatable extract, transform, and load workflows with data-quality checks.",
                List.of("Transform a source dataset into a validated target schema.",
                        "Make a pipeline repeatable and report rejected records."),
                resource("Microsoft Learn: Data Integration", "https://learn.microsoft.com/en-us/training/paths/get-started-data-engineering/"));
        add(plans, "Data Warehousing", LearningLevel.INTERMEDIATE, 8,
                "Organize analytical data for reliable reporting and queries.",
                List.of("Model facts and dimensions for a reporting use case.",
                        "Explain batch ingestion and analytical storage trade-offs."),
                resource("Google Cloud: BigQuery Introduction", "https://cloud.google.com/bigquery/docs/introduction"));
        add(plans, "Apache Spark", LearningLevel.ADVANCED, 10,
                "Process larger datasets with distributed Spark transformations.",
                List.of("Transform and aggregate a dataset with Spark DataFrames.",
                        "Understand partitioning and avoid unnecessary data shuffles."),
                resource("Apache Spark Quick Start", "https://spark.apache.org/docs/latest/quick-start.html"));
        add(plans, "Apache Airflow", LearningLevel.INTERMEDIATE, 8,
                "Orchestrate data workflows with scheduled, observable task graphs.",
                List.of("Define a small DAG with dependencies and retries.",
                        "Monitor task runs and make tasks safe to rerun."),
                resource("Apache Airflow Tutorial", "https://airflow.apache.org/docs/apache-airflow/stable/tutorial/"));
        add(plans, "C#", LearningLevel.BEGINNER, 12,
                "Write C# programs using types, collections, and modern language features.",
                List.of("Build a small console application with classes and collections.",
                        "Use nullable reference checks and asynchronous methods appropriately."),
                resource("Microsoft Learn: C#", "https://learn.microsoft.com/en-us/dotnet/csharp/"));
        add(plans, ".NET", LearningLevel.INTERMEDIATE, 8,
                "Build and run applications with the .NET SDK and runtime.",
                List.of("Create, build, and test a .NET project from the CLI.",
                        "Use dependency injection and configuration in a small application."),
                resource(".NET Documentation", "https://learn.microsoft.com/en-us/dotnet/"));
        add(plans, "ASP.NET Core", LearningLevel.INTERMEDIATE, 10,
                "Build web APIs with ASP.NET Core routing, middleware, and dependency injection.",
                List.of("Implement validated endpoints with suitable HTTP responses.",
                        "Separate API, application, and persistence concerns."),
                resource("ASP.NET Core Documentation", "https://learn.microsoft.com/en-us/aspnet/core/"));
        add(plans, "Entity Framework Core", LearningLevel.INTERMEDIATE, 8,
                "Persist .NET domain data with Entity Framework Core.",
                List.of("Map entities and query data through a DbContext.",
                        "Use migrations and transactions for a small persistence change."),
                resource("Entity Framework Core Documentation", "https://learn.microsoft.com/en-us/ef/core/"));
        add(plans, "SQL Server", LearningLevel.BEGINNER, 8,
                "Query and manage relational data with SQL Server.",
                List.of("Write queries using joins and aggregation.",
                        "Understand indexes, transactions, and basic database access."),
                resource("SQL Server Documentation", "https://learn.microsoft.com/en-us/sql/sql-server/"));
        add(plans, "xUnit", LearningLevel.INTERMEDIATE, 5,
                "Write focused automated tests for .NET application behavior.",
                List.of("Write tests with clear arrange, act, and assert phases.",
                        "Use fixtures and data-driven tests for meaningful cases."),
                resource("xUnit Documentation", "https://xunit.net/docs/getting-started/v3/getting-started"));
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
