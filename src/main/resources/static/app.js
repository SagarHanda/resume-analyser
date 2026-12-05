"use strict";
const byId = id => document.getElementById(id);
const resume = byId("resume");
const job = byId("job");
const guide = byId("guide");
const sample = {
  resumeText: "PROJECT EXPERIENCE\nCareerTrack — Job Application Tracker\nBuilt a Java and Spring Boot application for managing job applications.\nDesigned REST APIs for search and status updates. Stored application records in MySQL.\nUsed Git for version control and Maven to build the project.\n\nStockWise — Inventory Management\nDesigned a responsive product dashboard with HTML, CSS and JavaScript.",
  jobDescription: "Junior Java Backend Developer\nBuild backend services with Java and Spring Boot. Design RESTful APIs and maintain MySQL databases. Use Git to collaborate on changes. Write JUnit tests and package services with Docker."
};
let latest = null;
let busy = false;

function status(message, error = false) {
  const node = byId("status");
  node.textContent = message;
  node.dataset.error = String(error);
}
function refreshInputs() {
  for (const field of [resume, job]) {
    byId(field.id + "-count").textContent = field.value.length.toLocaleString("en-US") + " / 40,000";
    field.setCustomValidity("");
  }
  latest = null;
  byId("report").hidden = true;
  status("");
}
function setBusy(value) {
  busy = value;
  for (const id of ["sample", "import", "analyze"]) byId(id).disabled = value;
  resume.readOnly = value;
  job.readOnly = value;
  byId("analyzer").setAttribute("aria-busy", String(value));
}
for (const field of [resume, job]) field.addEventListener("input", refreshInputs);
byId("sample").addEventListener("click", () => {
  if ((resume.value || job.value) && !window.confirm("Replace both documents with the Java backend sample?")) return;
  resume.value = sample.resumeText;
  job.value = sample.jobDescription;
  refreshInputs();
  status("Sample loaded. Select Analyze match to see the evidence.");
});
byId("method").addEventListener("click", () => guide.showModal());
byId("close").addEventListener("click", () => guide.close());
byId("import").addEventListener("click", () => byId("file").click());

async function post(url, options) {
  let response;
  try {
    response = await fetch(url, { method: "POST", ...options });
  } catch {
    throw new Error("Could not reach FolioLens. Check that the server is running and try again.");
  }
  const body = await response.json().catch(() => ({}));
  if (!response.ok) throw new Error(body.message || "The request failed. Check the input and try again.");
  return body;
}
byId("file").addEventListener("change", async event => {
  const file = event.target.files[0];
  event.target.value = "";
  if (!file || busy) return;
  if (resume.value.trim() && !window.confirm("Replace the current resume with this file?")) return;
  setBusy(true);
  status("Reading your document…");
  try {
    if (file.size > 2 * 1024 * 1024) throw new Error("Choose a file under 2 MB.");
    let content;
    if (/\.pdf$/i.test(file.name)) {
      const form = new FormData();
      form.append("file", file);
      content = (await post("/api/resume/extract", { body: form })).text;
    } else if (/\.txt$/i.test(file.name)) {
      content = await file.text();
    } else {
      throw new Error("Choose a PDF or UTF-8 TXT file.");
    }
    if (!content?.trim()) throw new Error("The file has no readable text.");
    if (content.length > 40000) throw new Error("Imported text exceeds 40,000 characters. Paste a shorter excerpt.");
    resume.value = content;
    refreshInputs();
    status("Resume imported. Review the text before analyzing.");
  } catch (error) {
    status(error.message, true);
  } finally {
    setBusy(false);
  }
});

function chips(container, values, emptyMessage) {
  container.replaceChildren();
  if (!values.length) {
    const message = document.createElement("span");
    message.className = "empty";
    message.textContent = emptyMessage;
    container.append(message);
    return;
  }
  for (const value of values) {
    const tag = document.createElement("span");
    tag.className = "chip";
    tag.textContent = value;
    container.append(tag);
  }
}
function renderReport(report) {
  const { coverage, requiredCount, matchingSkills, missingSkills, evidence } = report;
  byId("score").textContent = coverage === null ? "N/A" : coverage + "%";
  byId("ring").style.setProperty("--arc", (coverage || 0) + "%");
  byId("score-detail").textContent = requiredCount
    ? matchingSkills.length + " of " + requiredCount + " recognized job skills also appear in your resume."
    : "No catalog skills were recognized in the description. Try a listing with specific tools or technologies.";
  byId("role").textContent = report.roleFamily;
  byId("matched-num").textContent = matchingSkills.length;
  byId("gap-num").textContent = missingSkills.length;
  const container = byId("matches");
  const quote = byId("excerpt");
  chips(container, [], "No matching mentions found.");
  quote.hidden = true;
  if (evidence.length) {
    container.replaceChildren();
    for (const [index, item] of evidence.entries()) {
      const button = document.createElement("button");
      button.type = "button";
      button.className = "chip";
      button.textContent = item.skill;
      button.setAttribute("aria-controls", "excerpt");
      button.setAttribute("aria-pressed", "false");
      button.addEventListener("click", () => {
        for (const chip of container.children) chip.setAttribute("aria-pressed", String(chip === button));
        quote.textContent = "“" + item.excerpt + "”";
        quote.hidden = false;
      });
      container.append(button);
      if (index === 0) button.click();
    }
  }
  chips(byId("gaps"), missingSkills, requiredCount ? "Every recognized job skill has a resume mention." : "No recognized job skills to compare.");
  chips(byId("extra"), report.additionalSkills, "No additional catalog skills found.");
  byId("report").hidden = false;
  byId("report-title").focus({ preventScroll: true });
  byId("report").scrollIntoView({ behavior: window.matchMedia("(prefers-reduced-motion: reduce)").matches ? "instant" : "smooth" });
}
byId("analyzer").addEventListener("submit", async event => {
  event.preventDefault();
  if (busy) return;
  for (const field of [resume, job]) {
    if (!field.value.trim()) {
      field.setCustomValidity("Enter some text to compare.");
      field.reportValidity();
      return;
    }
  }
  setBusy(true);
  status("Comparing documents…");
  try {
    latest = await post("/api/resume/analyze", {
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ resumeText: resume.value, jobDescription: job.value })
    });
    status("Report ready.");
    renderReport(latest);
  } catch (error) {
    latest = null;
    byId("report").hidden = true;
    status(error.message, true);
  } finally {
    setBusy(false);
  }
});
byId("download").addEventListener("click", () => {
  if (!latest) return;
  const r = latest;
  const lines = ["FolioLens | Resume analysis", "", "Role prediction: " + r.roleFamily,
    "Skill coverage: " + (r.coverage === null ? "N/A" : r.coverage + "%") + " (" + r.matchingSkills.length + "/" + r.requiredCount + ")",
    "", "MATCHED SKILLS AND RESUME EVIDENCE", ...r.evidence.map(e => e.skill + " — " + e.excerpt),
    "", "SKILLS TO REVIEW", r.missingSkills.join(", ") || "None identified",
    "", "OTHER SKILLS IN THE RESUME", r.additionalSkills.join(", ") || "None identified",
    "", "Coverage measures recognized skill mentions. Review the evidence in context."];
  const url = URL.createObjectURL(new Blob([lines.join("\n")], { type: "text/plain;charset=utf-8" }));
  const link = document.createElement("a");
  link.href = url;
  link.download = "FolioLens-match-report.txt";
  document.body.append(link);
  link.click();
  link.remove();
  setTimeout(() => URL.revokeObjectURL(url), 1000);
});
