let questionsCache = [];
let currentQuestionIndex = 0;
let latestEvaluation = null;
let chartInstance = null;
let secondsElapsed = 0;
let timerInterval = null;
let cameraStream = null;
let recognition = null;
let isRecognizing = false;

function switchView(viewName) {
  document.querySelectorAll(".view").forEach((v) => v.classList.remove("active"));
  document.querySelectorAll(".nav-btn").forEach((b) => b.classList.remove("active"));

  const targetView = document.getElementById(`view-${viewName}`);
  if (targetView) targetView.classList.add("active");

  const activeNav = document.querySelector(`.nav-btn[data-view="${viewName}"]`);
  if (activeNav) activeNav.classList.add("active");

  if (viewName === "dashboard") {
    loadDashboard();
  } else if (viewName === "interview") {
    startTimer();
    if (questionsCache.length === 0) {
      loadQuestionsForInterview("All");
    } else {
      renderCurrentQuestion();
    }
  } else if (viewName === "questions") {
    loadPracticeQuestions();
  } else if (viewName === "performance") {
    renderPerformanceView();
  }
}

function startTimer() {
  if (timerInterval) clearInterval(timerInterval);
  timerInterval = setInterval(() => {
    secondsElapsed++;
    const mins = String(Math.floor(secondsElapsed / 60)).padStart(2, "0");
    const secs = String(secondsElapsed % 60).padStart(2, "0");
    document.getElementById("timerDisplay").textContent = `${mins}:${secs}`;
  }, 1000);
}

async function loadDashboard() {
  try {
    const res = await fetch("/api/dashboard");
    const data = await res.json();

    document.getElementById("kpi-total").textContent = data.totalMockInterviews ?? 0;
    document.getElementById("kpi-avg").textContent = `${data.averageScore ?? 0}%`;
    document.getElementById("kpi-top-skill").textContent = data.topSkill || "Java";

    renderProgressChart(data.progressLabels || [], data.progressScores || []);

    const sessionsRes = await fetch("/api/sessions");
    const sessions = await sessionsRes.json();
    if (sessions && sessions.length > 0 && !latestEvaluation) {
      latestEvaluation = sessions[0];
    }
  } catch (err) {
    console.error("Dashboard load error:", err);
  }
}

function renderProgressChart(labels, scores) {
  const ctx = document.getElementById("progressChart").getContext("2d");
  if (chartInstance) {
    chartInstance.destroy();
  }
  chartInstance = new Chart(ctx, {
    type: "line",
    data: {
      labels: labels.length ? labels : ["No Data"],
      datasets: [{
        label: "Score (%)",
        data: scores.length ? scores : [0],
        borderColor: "#2563eb",
        backgroundColor: "rgba(37, 99, 235, 0.12)",
        fill: true,
        tension: 0.35
      }]
    },
    options: {
      scales: {
        y: { min: 0, max: 100 }
      }
    }
  });
}

async function loadQuestionsForInterview(category) {
  const url = category && category !== "All"
    ? `/api/questions?category=${encodeURIComponent(category)}`
    : "/api/questions";
  const res = await fetch(url);
  questionsCache = await res.json();
  currentQuestionIndex = 0;
  renderCurrentQuestion();
}

function filterQuestionByTopic() {
  const selected = document.getElementById("topicSelect").value;
  loadQuestionsForInterview(selected);
}

function renderCurrentQuestion() {
  if (!questionsCache.length) {
    document.getElementById("questionPrompt").textContent = "No questions found for this topic.";
    return;
  }
  const q = questionsCache[currentQuestionIndex % questionsCache.length];
  document.getElementById("activeTopic").textContent = q.category;
  document.getElementById("questionPrompt").textContent = q.prompt;
}

function loadNextQuestion() {
  if (!questionsCache.length) return;
  currentQuestionIndex = (currentQuestionIndex + 1) % questionsCache.length;
  document.getElementById("answerInput").value = "";
  renderCurrentQuestion();
}

async function submitEvaluation() {
  const topic = document.getElementById("activeTopic").textContent;
  const questionPrompt = document.getElementById("questionPrompt").textContent;
  const userAnswer = document.getElementById("answerInput").value;

  const res = await fetch("/api/evaluate", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ topic, questionPrompt, userAnswer })
  });

  latestEvaluation = await res.json();
  switchView("performance");
}

function renderPerformanceView() {
  if (!latestEvaluation) return;

  document.getElementById("overallScoreText").textContent = `${latestEvaluation.overallScore}%`;
  document.getElementById("evaluatedQuestionText").textContent = `Question: ${latestEvaluation.questionPrompt}`;
  document.getElementById("performanceBadge").textContent =
    latestEvaluation.overallScore >= 75 ? "Strong Performance" : "Needs Practice";

  setMetric("tech", latestEvaluation.technicalScore);
  setMetric("comm", latestEvaluation.communicationScore);
  setMetric("prob", latestEvaluation.problemSolvingScore);
  setMetric("conf", latestEvaluation.confidenceScore);

  fillList("keyFeedbackList", latestEvaluation.keyFeedback);
  fillList("improvementTipsList", latestEvaluation.improvementTips);
}

function setMetric(prefix, score) {
  const safe = score ?? 0;
  document.getElementById(`${prefix}ScoreText`).textContent = `${safe}%`;
  document.getElementById(`${prefix}Bar`).style.width = `${safe}%`;
}

function fillList(elementId, pipeSeparatedText) {
  const ul = document.getElementById(elementId);
  ul.innerHTML = "";
  const items = (pipeSeparatedText || "").split("|").map((s) => s.trim()).filter(Boolean);
  items.forEach((item) => {
    const li = document.createElement("li");
    li.textContent = item;
    ul.appendChild(li);
  });
}

async function loadPracticeQuestions() {
  const category = document.getElementById("categoryFilter").value;
  const url = category && category !== "All"
    ? `/api/questions?category=${encodeURIComponent(category)}`
    : "/api/questions";

  const res = await fetch(url);
  const list = await res.json();
  const container = document.getElementById("questionsContainer");
  container.innerHTML = "";

  list.forEach((q, idx) => {
    const card = document.createElement("div");
    card.className = "card question-card";
    card.innerHTML = `
      <div>
        <strong>${idx + 1}. ${q.prompt}</strong>
        <div class="question-meta">
          <span class="badge">${q.category}</span>
          <span class="tag">${q.difficulty}</span>
        </div>
        <div class="answer-preview" id="ans-${q.id}">${q.referenceAnswer}</div>
      </div>
      <button class="btn-secondary" onclick="toggleAnswer(${q.id})">View Answer</button>
    `;
    container.appendChild(card);
  });
}

function toggleAnswer(id) {
  const el = document.getElementById(`ans-${id}`);
  if (el) el.classList.toggle("open");
}

function downloadReport() {
  if (!latestEvaluation) return;
  const content = [
    "PrepPulse AI - Mock Interview Evaluation Report",
    "============================================",
    `Topic: ${latestEvaluation.topic}`,
    `Question: ${latestEvaluation.questionPrompt}`,
    `Overall Score: ${latestEvaluation.overallScore}%`,
    `Technical: ${latestEvaluation.technicalScore}% | Communication: ${latestEvaluation.communicationScore}% | Problem Solving: ${latestEvaluation.problemSolvingScore}% | Confidence: ${latestEvaluation.confidenceScore}%`,
    `Key Feedback: ${latestEvaluation.keyFeedback}`,
    `Improvement Tips: ${latestEvaluation.improvementTips}`
  ].join("\n");

  const blob = new Blob([content], { type: "text/plain" });
  const a = document.createElement("a");
  a.href = URL.createObjectURL(blob);
  a.download = `interview-report-${latestEvaluation.id || "latest"}.txt`;
  a.click();
}

async function toggleCamera() {
  const video = document.getElementById("cameraPreview");
  const placeholder = document.getElementById("cameraPlaceholder");
  const btn = document.getElementById("camBtn");

  if (!cameraStream) {
    try {
      cameraStream = await navigator.mediaDevices.getUserMedia({ video: true, audio: false });
      video.srcObject = cameraStream;
      video.classList.add("active");
      placeholder.style.display = "none";
      btn.textContent = "Camera: On";
    } catch (e) {
      alert("Camera permission not available or denied.");
    }
  } else {
    cameraStream.getTracks().forEach((t) => t.stop());
    cameraStream = null;
    video.classList.remove("active");
    placeholder.style.display = "block";
    btn.textContent = "Camera: Off";
  }
}

function toggleSpeechRecognition() {
  const SpeechRecognition = window.SpeechRecognition || window.webkitSpeechRecognition;
  const btn = document.getElementById("micBtn");

  if (!SpeechRecognition) {
    alert("Speech recognition works best in Chrome/Edge. You can type directly in the answer box.");
    return;
  }

  if (!isRecognizing) {
    recognition = new SpeechRecognition();
    recognition.lang = "en-US";
    recognition.continuous = true;
    recognition.onresult = (event) => {
      const transcript = Array.from(event.results)
        .map((r) => r[0].transcript)
        .join(" ");
      document.getElementById("answerInput").value = transcript;
    };
    recognition.start();
    isRecognizing = true;
    btn.textContent = "Mic: Listening";
  } else {
    recognition.stop();
    isRecognizing = false;
    btn.textContent = "Mic: Off";
  }
}

document.addEventListener("DOMContentLoaded", () => {
  loadDashboard();
});