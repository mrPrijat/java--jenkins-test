# JavaHelloWorld

A small Java 21 + Maven project for learning GitHub and Jenkins CI.

## Requirements
- JDK 21
- Apache Maven 3.8+
- Git

## Build locally

```bash
mvn clean package
```

## Run the application

```bash
java -jar target/java-hello-world-1.0.0.jar
```

Expected output:

```text
Hello from Java and Jenkins!
```

## Run tests

```bash
mvn test
```

## Jenkins

The root-level `Jenkinsfile` defines a Declarative Pipeline. In Jenkins, create a
Pipeline job and select **Pipeline script from SCM** → **Git**, enter your
GitHub repository URL, select branch `*/main`, and set Script Path to `Jenkinsfile`.

The Jenkins agent needs JDK 21, Maven, Git, and network access to Maven Central.
