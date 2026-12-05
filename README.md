# FolioLens | AI-Powered Resume Analyzer

FolioLens helps a job seeker compare a resume with a technical job description. Select a matched skill to inspect the resume excerpt behind it, review missing terms and download a plain-text report. The sample compares two Java portfolio projects with a junior backend role.

![FolioLens workspace with the paired resume and job description editors](docs/workspace.png)

## Run on Windows in VS Code

1. Install JDK 21 and extract the entire project ZIP.
2. In VS Code, choose **File → Open Folder** and select **FolioLens**, the folder containing `pom.xml`.
3. Open **Terminal → New Terminal**. Run the following command for the prebuilt app included in the ZIP.

   ```powershell
   java -jar dist/foliolens.jar
   ```

4. Open [http://localhost:8080](http://localhost:8080) after the terminal prints **Started ResumeAnalyzerApplication**. Keep the terminal running.
5. Click **Load sample → Analyze match**. The sample finds five of seven recognized job skills (71%). Select **REST APIs** to see its resume excerpt. **JUnit** and **Docker** appear under skills to review.
6. Stop the server with **Ctrl+C**.

The packaged JAR runs offline with Java 21. It includes the frontend, backend, model data and PDF parser. No API key, npm installation, MySQL setup or account is required.

### Run or modify the source

Use **JDK 21** and **Maven 3.9+**. Check the active tools with `java -version` and `mvn -version`. Maven needs internet access for the initial dependency download. Stop any previous server and run these commands from the folder containing `pom.xml`.

```shell
mvn test
mvn spring-boot:run
```

Use the Maven command while editing. Restart it to load your changes. To build an updated standalone JAR, stop the server and run:

```shell
mvn clean package
java -jar target/foliolens-1.0.0.jar
```

If CareerTrack or StockWise is using port 8080, start the packaged app on a different port with `java -jar dist/foliolens.jar --server.port=8081` and open [http://localhost:8081](http://localhost:8081). For a source run, use `mvn spring-boot:run "-Dspring-boot.run.arguments=--server.port=8081"`. The server binds to the loopback address by default.

## Features

- Paste both documents, import a UTF-8 TXT resume, or extract text from a PDF with Apache PDFBox. Read and edit the extracted text before analysis.
- Compare unique skills using 78 catalog entries with aliases such as PostgreSQL/postgres, REST APIs/RESTful APIs and Kubernetes/k8s.
- Inspect the first resume excerpt for each matching skill and see other skills mentioned only in the resume.
- Estimate the job's role family with a small local machine-learning classifier.
- Download the current analysis as a plain-text file. Editing either document invalidates the previous analysis.
- Use the workspace on desktop or mobile. Labels, keyboard controls and live status messages support keyboard and screen-reader users.
- Document text is processed per request. The app has no accounts, database, analysis history, third-party model calls or analytics. Refreshing clears the workspace.

![Sample report with skill coverage, role prediction and selectable evidence](docs/report.png)

## How the analysis works

**Skill coverage** is a deterministic calculation. Case-insensitive aliases use token boundaries to distinguish terms such as Java and JavaScript. Each recognized skill in the job description contributes one item to the denominator. For five matched skills out of seven, FolioLens rounds 100 × 5 ÷ 7 to **71%**. If the description contains no catalog skills, the report shows **N/A**. The first excerpt provides context even when the only mention is in a skills list.

**Role prediction** is the machine-learning feature. At startup a multinomial Naive Bayes classifier learns term counts from 40 hand-authored example descriptions, eight for each role family. It uses add-one smoothing and log probabilities. Families include backend engineering, frontend engineering, data analytics, cloud & DevOps and quality engineering. Predictions with fewer than three distinct known tokens or less than a 2:1 likelihood advantage over the runner-up return **Unclassified**. Editing the labeled TSV and restarting retrains the model. The classifier is independent of coverage.

**Limits** include an English technical-skills vocabulary and a small illustrative training set. The classifier has no measured real-world accuracy. A job listing can mix required, optional and negated skills, and the matcher counts all recognized mentions alike. A mention alone cannot establish proficiency. Use the report as a checklist for honest edits. Coverage does not estimate hiring chances or an employer's ATS score.

## Architecture and specifications

The browser uses HTML, CSS and vanilla JavaScript served by Spring Boot 4.0.9. An HTTP request goes from the browser to `ResumeController`, which validates it and calls `AnalysisService`. The service reads the skill catalog and calls `RoleClassifier`, then the controller returns the report as JSON. PDF import has a separate endpoint so the user can inspect the extracted text.

| Component | Location |
| --- | --- |
| Spring Boot entry point and Java classes | `src/main/java/com/sagar/resumeanalyzer/` |
| Frontend layout, styles and interaction | `src/main/resources/static/` |
| Skill dictionary and labeled training examples | `src/main/resources/model/` |
| Unit and HTTP integration tests | `src/test/java/com/sagar/resumeanalyzer/` |
| Sample screenshots used in this README | `docs/` |

### HTTP API

| Method and route | Input | Response |
| --- | --- | --- |
| `POST /api/resume/analyze` | JSON with nonblank strings `resumeText` and `jobDescription`. Maximum 40,000 UTF-16 code units each. | `coverage` (integer or null), `requiredCount`, `roleFamily`, `matchingSkills`, `missingSkills`, `additionalSkills`, `evidence` |
| `POST /api/resume/extract` | Multipart form field `file`. Text-based PDF up to 2 MiB, 20 pages and 40,000 extracted code units. | JSON with a `text` field. The browser reads TXT files directly. |

Scanned image-only PDFs require OCR in another tool. Encrypted PDFs that require a password are rejected. Validation failures return HTTP 400, and multipart size violations return HTTP 413.

To try the JSON endpoint in PowerShell with the server running:

```powershell
$body = @{ resumeText = 'Built REST APIs with Java.'; jobDescription = 'Java, RESTful APIs and Docker.' } | ConvertTo-Json
Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/resume/analyze -ContentType application/json -Body $body
```

The example returns 67% coverage with Docker missing.

## Publish on GitHub

Create an empty repository such as `foliolens-resume-analyzer`. In the project folder, run the commands below and substitute your repository URL for `YOUR_REPOSITORY_URL`.

```shell
git init
git add .
git commit -m "Build FolioLens resume analysis workspace"
git branch -M main
git remote add origin YOUR_REPOSITORY_URL
git push -u origin main
```

Commit the contents of the extracted **FolioLens** folder. The README screenshot paths assume that `docs/` and `README.md` sit together. The included GitHub Actions workflow verifies the Java build on pushes and pull requests. The executable in `dist/` and generated Maven output in `target/` are ignored. Anyone cloning the repository can run it with Maven. For a binary download from GitHub, attach the packaged JAR to a GitHub Release.

## Resume and interview

**Resume bullet** — Built a Java 21 and Spring Boot resume analyzer that extracts PDF text, compares 78 technical skills against job descriptions and uses a local Naive Bayes model to classify five role families.

**60-second demo** — Load the Java sample, run it and inspect the evidence for REST APIs. Point out the two missing skills. As a demo edit, add “Wrote JUnit tests for the application service” to the sample resume and analyze again. Coverage rises from 71% to 86%. Explain why the role prediction stays the same and why skill coverage alone cannot measure candidate quality.
