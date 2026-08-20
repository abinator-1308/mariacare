const state = {
  page: 0,
  limit: 20,
  mode: "search",
  q: "",
  filters: {},
  total: 0,
};

const results = document.getElementById("results");
const count = document.getElementById("count");
const pageLabel = document.getElementById("page-label");
const prev = document.getElementById("prev");
const next = document.getElementById("next");
const sheet = document.getElementById("sheet");
const searchForm = document.getElementById("search-form");
const filterForm = document.getElementById("filter-form");
const qInput = document.getElementById("q");

function params(extra = {}) {
  const search = new URLSearchParams({ page: String(state.page), limit: String(state.limit), ...extra });
  Object.entries(extra).forEach(([key, value]) => {
    if (value === undefined || value === null || value === "") {
      search.delete(key);
    }
  });
  return search;
}

async function load() {
  const url =
    state.mode === "filters"
      ? `/api/providers?${params(state.filters)}`
      : `/api/search?${params({ q: state.q })}`;
  const response = await fetch(url);
  const data = await response.json();
  state.total = data.total;
  render(data);
}

function render(data) {
  const pages = Math.max(1, Math.ceil(data.total / data.limit) || 1);
  count.textContent = `${data.total.toLocaleString()} providers`;
  pageLabel.textContent = `Page ${data.page + 1} of ${pages}`;
  prev.disabled = data.page <= 0;
  next.disabled = data.page + 1 >= pages;

  if (!data.items.length) {
    results.innerHTML = `<p class="empty">No providers match.</p>`;
    return;
  }

  results.innerHTML = data.items
    .map((item) => {
      const languages = (item.languages || []).join(", ");
      return `<article class="row">
        <h2>${escapeHtml(item.name)}</h2>
        <p>${escapeHtml(item.speciality)} · ${escapeHtml(item.clinic_name)}</p>
        <p>${escapeHtml(item.location)} · ${item.rating.toFixed(1)} · ${item.years_experience} yrs</p>
        <p>${escapeHtml(item.availability)}${languages ? ` · ${escapeHtml(languages)}` : ""}</p>
      </article>`;
    })
    .join("");
}

function escapeHtml(value) {
  return String(value ?? "")
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;");
}

function formValues(form) {
  const data = {};
  new FormData(form).forEach((value, key) => {
    if (String(value).trim()) {
      data[key] = String(value).trim();
    }
  });
  return data;
}

searchForm.addEventListener("submit", (event) => {
  event.preventDefault();
  state.mode = "search";
  state.q = qInput.value.trim();
  state.page = 0;
  load();
});

qInput.addEventListener("input", () => {
  window.clearTimeout(qInput._timer);
  qInput._timer = window.setTimeout(() => {
    state.mode = "search";
    state.q = qInput.value.trim();
    state.page = 0;
    load();
  }, 220);
});

document.getElementById("open-filters").addEventListener("click", () => {
  sheet.hidden = false;
});

document.getElementById("sheet-backdrop").addEventListener("click", () => {
  sheet.hidden = true;
});

filterForm.addEventListener("submit", (event) => {
  event.preventDefault();
  state.mode = "filters";
  state.filters = formValues(filterForm);
  state.page = 0;
  sheet.hidden = true;
  load();
});

document.getElementById("reset-filters").addEventListener("click", () => {
  filterForm.reset();
  state.filters = {};
  state.mode = "search";
  state.page = 0;
  sheet.hidden = true;
  load();
});

prev.addEventListener("click", () => {
  if (state.page > 0) {
    state.page -= 1;
    load();
  }
});

next.addEventListener("click", () => {
  state.page += 1;
  load();
});

load();
