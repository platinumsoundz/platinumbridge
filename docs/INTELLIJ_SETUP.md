# IntelliJ IDEA and GitHub Setup

This project is a standard Git repository and can be cloned directly into IntelliJ IDEA. You do not need to remember how the repository was originally connected to GitHub.

## 1. Clone the repository in IntelliJ

1. Open IntelliJ IDEA.
2. On the welcome screen choose **Get from VCS**. If a project is already open, use **File → New → Project from Version Control**.
3. Select **Git** and enter the repository URL:
   `https://github.com/platinumsoundz/platinumbridge.git`
4. Choose a folder with enough disk space, then select **Clone**.
5. Sign in to GitHub if IntelliJ asks for access to this private repository.
6. Once cloned, open the project and let IntelliJ import/sync the Gradle project.

You can also clone from the GitHub website using **Code → HTTPS → Copy URL**, then paste that URL into IntelliJ's Get from VCS screen.

## 2. Open and build with Gradle

Gradle is the project's intended primary build system.

- Open the repository root — the folder containing `settings.gradle`, `build.gradle` and `gradlew`.
- IntelliJ should detect the Gradle project automatically.
- Set the Gradle JVM to an installed **JDK 25**. The feature branch now targets MineKeep's Paper 26.1.2 environment and uses Java 25 bytecode.
- Use the Gradle tool window or the built-in terminal to run:

```bash
./gradlew clean test build
```

On Windows:

```powershell
.\gradlew.bat clean test build
```

The plugin JAR is produced under `build/libs/` if the build succeeds.

## 3. Maven and Gradle together

IntelliJ IDEA can work with both Gradle and Maven projects. A repository may contain both `build.gradle` and `pom.xml`, but the two build descriptions must be kept consistent if both are expected to build the same artifact.

Current repository findings:
- Gradle has a wrapper and now declares Java 25 and Paper API 26.1.2.
- The current `pom.xml` is only a dependency/repository fragment: it is missing the outer Maven `project` element and project/build metadata, so it is not currently a complete standalone Maven project descriptor.
- The Maven dependency list differs from Gradle's broad local `libs/*.jar` compile classpath.

Therefore, do not rely on Maven to build PlatinumBridge yet. Gradle is the reliable project-import route to establish first. We can later make Maven a supported secondary build if it has a real use and can be made to resolve the same source and dependency set. Otherwise, IntelliJ can use Gradle perfectly well without Maven.

## 4. Git branches and safe working

The repository's default branch is `master`. The project blueprint is on its own planning branch, and development work is kept on separate branches until reviewed.

Before editing:
- Check the current branch in IntelliJ's Git widget.
- Do not commit directly to `master`.
- Fetch/pull before starting work if other contributors may have pushed changes.
- Commit your work on the agreed feature branch and open a pull request for review.

## 5. What should be in Git

The source code, Gradle wrapper, build files, documentation, resources and tests belong in Git. Machine-specific IDE caches, build output, local credentials, live server data and generated runtime files generally do not. A root `.gitignore` now excludes new Gradle output, local runtime logs and environment secrets; it does not automatically untrack files already committed.

Do not manually delete existing tracked `.idea/`, `server/` or `libs/` content as part of setting up IntelliJ. Those existing repository contents are under audit and need a separate reviewed decision.
