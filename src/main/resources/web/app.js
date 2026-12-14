const rows = document.querySelector("#student-rows");
const notice = document.querySelector("#notice");
let noticeTimer;

function showNotice(message, isError = false) {
  notice.textContent = message;
  notice.classList.toggle("error", isError);
  clearTimeout(noticeTimer);
  noticeTimer = setTimeout(() => { notice.textContent = ""; }, 4500);
}

async function request(url, options = {}) {
  const response = await fetch(url, options);
  const payload = response.headers.get("content-type")?.includes("application/json")
    ? await response.json() : null;
  if (!response.ok) throw new Error(payload?.error || "Не вдалося виконати запит.");
  return payload;
}

function render(data) {
  document.querySelector("#average").textContent = data.stats.average.toFixed(2);
  document.querySelector("#success-rate").textContent = `${data.stats.successRate.toFixed(1)}%`;
  document.querySelector("#good-count").textContent = data.stats.good;
  document.querySelector("#excellent-count").textContent = data.stats.excellent;
  document.querySelector("#student-count").textContent = `${data.students.length} студентів у групі`;
  rows.replaceChildren();

  if (data.students.length === 0) {
    const empty = document.createElement("tr");
    empty.innerHTML = '<td class="empty" colspan="5">У файлі немає студентів.</td>';
    rows.append(empty);
    return;
  }

  for (const student of data.students) {
    const row = document.createElement("tr");
    const name = document.createElement("td");
    name.className = "student-name";
    name.textContent = student.name;
    row.append(name);
    for (const [field, value] of [
      ["mathematics", student.mathematics],
      ["english", student.english],
      ["programming", student.programming]
    ]) {
      const cell = document.createElement("td");
      const input = document.createElement("input");
      input.className = "grade-input";
      input.type = "number";
      input.min = "0";
      input.max = "100";
      input.step = "1";
      input.value = value;
      input.setAttribute("aria-label", `${student.name}: ${field}`);
      input.addEventListener("change", () => updateGrade(student, input));
      input.addEventListener("keydown", event => {
        if (event.key === "Enter") input.blur();
        if (event.key === "Escape") {
          input.value = value;
          input.blur();
        }
      });
      cell.append(input);
      row.append(cell);
    }
    const average = document.createElement("td");
    average.className = "average-cell";
    average.textContent = student.average.toFixed(2);
    row.append(average);
    rows.append(row);
  }
}

async function updateGrade(student, changedInput) {
  const inputs = [...changedInput.closest("tr").querySelectorAll(".grade-input")];
  if (inputs.some(input => !input.value || !input.validity.valid)) {
    changedInput.classList.add("invalid");
    showNotice("Введіть цілу оцінку від 0 до 100.", true);
    return;
  }
  changedInput.classList.remove("invalid");
  const values = new URLSearchParams({
    mathematics: inputs[0].value,
    english: inputs[1].value,
    programming: inputs[2].value
  });
  try {
    render(await request(`/api/students/${student.index}`, { method: "PUT", body: values }));
    showNotice("Оцінки оновлено.");
  } catch (error) {
    showNotice(error.message, true);
    loadStudents();
  }
}

async function loadStudents() {
  try {
    render(await request("/api/students"));
  } catch (error) {
    showNotice(error.message, true);
  }
}

document.querySelector("#save-button").addEventListener("click", async () => {
  try {
    const result = await request("/api/save", { method: "POST" });
    showNotice(result.message);
  } catch (error) {
    showNotice(error.message, true);
  }
});

document.querySelector("#load-button").addEventListener("click", async () => {
  try {
    render(await request("/api/load", { method: "POST" }));
    showNotice("Збережені дані завантажено.");
  } catch (error) {
    showNotice(error.message, true);
  }
});

document.querySelector("#file-input").addEventListener("change", async event => {
  const [file] = event.target.files;
  if (!file) return;
  try {
    render(await request("/api/upload", {
      method: "POST",
      headers: { "Content-Type": "text/plain; charset=utf-8" },
      body: await file.text()
    }));
    showNotice("Дані з файлу завантажено й збережено.");
  } catch (error) {
    showNotice(error.message, true);
  } finally {
    event.target.value = "";
  }
});

loadStudents();
