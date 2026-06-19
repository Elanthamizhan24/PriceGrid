const state = {
    grid: null,
    selectedHeight: "all",
    selectedWidth: "all",
    editingCell: null
};

const elements = {
    apiStatus: document.querySelector("#apiStatus"),
    tableFrame: document.querySelector("#tableFrame"),
    errorPanel: document.querySelector("#errorPanel"),
    errorText: document.querySelector("#errorText"),
    retryButton: document.querySelector("#retryButton"),
    heightFilter: document.querySelector("#heightFilter"),
    widthFilter: document.querySelector("#widthFilter"),
    clearFilters: document.querySelector("#clearFilters"),
    priceDialog: document.querySelector("#priceDialog"),
    priceForm: document.querySelector("#priceForm"),
    dialogTitle: document.querySelector("#dialogTitle"),
    priceInput: document.querySelector("#priceInput"),
    formError: document.querySelector("#formError"),
    cancelEdit: document.querySelector("#cancelEdit")
};

const money = new Intl.NumberFormat("en-US", {
    style: "currency",
    currency: "USD",
    maximumFractionDigits: 0
});

function setStatus(text, mode) {
    elements.apiStatus.textContent = text;
    elements.apiStatus.classList.toggle("is-ready", mode === "ready");
    elements.apiStatus.classList.toggle("is-error", mode === "error");
}

function showError(message) {
    elements.errorText.textContent = message;
    elements.errorPanel.hidden = false;
    setStatus("API Error", "error");
}

function clearError() {
    elements.errorPanel.hidden = true;
    elements.errorText.textContent = "";
}

async function loadGrid() {
    clearError();
    setStatus("Loading API");
    elements.tableFrame.className = "table-frame is-loading";
    elements.tableFrame.textContent = "Loading price grid";

    try {
        state.grid = await fetchJson("/api/prices", {
            headers: {
                "Accept": "application/json"
            }
        });
        applyInitialFilters();
        populateFilters();
        renderTable();
        setStatus("API Ready", "ready");
    } catch (error) {
        elements.tableFrame.className = "table-frame";
        elements.tableFrame.innerHTML = '<div class="empty-state">Price grid unavailable</div>';
        showError(error.message || "Unable to load prices");
    }
}

async function fetchJson(url, options) {
    const response = await fetch(url, options);
    const payload = await response.json().catch(() => null);

    if (!response.ok) {
        throw new Error(payload?.message || `API returned ${response.status}`);
    }

    return payload;
}

function applyInitialFilters() {
    const params = new URLSearchParams(window.location.search);
    const height = Number(params.get("height"));
    const width = Number(params.get("width"));

    if (state.grid.heights.includes(height)) {
        state.selectedHeight = String(height);
    }

    if (state.grid.widths.includes(width)) {
        state.selectedWidth = String(width);
    }
}

function populateFilters() {
    const heightOptions = ['<option value="all">All heights</option>']
        .concat(state.grid.heights.map((height) => `<option value="${height}">${height}"</option>`));
    const widthOptions = ['<option value="all">All widths</option>']
        .concat(state.grid.widths.map((width) => `<option value="${width}">${width}"</option>`));

    elements.heightFilter.innerHTML = heightOptions.join("");
    elements.widthFilter.innerHTML = widthOptions.join("");
    elements.heightFilter.value = state.selectedHeight;
    elements.widthFilter.value = state.selectedWidth;
}

function filteredRows() {
    if (state.selectedHeight === "all") {
        return state.grid.prices;
    }

    const height = Number(state.selectedHeight);
    return state.grid.prices.filter((row) => row.height === height);
}

function filteredWidths() {
    if (state.selectedWidth === "all") {
        return state.grid.widths.map((width, index) => ({ width, index }));
    }

    const width = Number(state.selectedWidth);
    return state.grid.widths
        .map((item, index) => ({ width: item, index }))
        .filter((item) => item.width === width);
}

function renderTable() {
    const rows = filteredRows();
    const widths = filteredWidths();
    const isHeightFiltered = state.selectedHeight !== "all";
    const isWidthFiltered = state.selectedWidth !== "all";

    if (!rows.length || !widths.length) {
        elements.tableFrame.className = "table-frame";
        elements.tableFrame.innerHTML = '<div class="empty-state">No prices match the selected filters</div>';
        return;
    }

    const headerCells = widths
        .map(({ width }) => `<th class="width-heading" scope="col">${width}${width === 24 ? '"' : ""}</th>`)
        .join("");
    const axisHeader = isHeightFiltered || isWidthFiltered
        ? '<th class="axis-corner compact-axis" scope="col"><span>WIDTH TO</span><span>HEIGHT TO</span></th>'
        : '<th class="axis-corner" scope="col" colspan="2">WIDTH TO</th>';

    const bodyRows = rows.map((row, rowIndex) => {
        const priceCells = widths.map(({ width, index }) => `
            <td>
                <button class="price-button" type="button" data-height="${row.height}" data-width="${width}" data-price="${row.values[index]}" aria-label="Edit ${row.height} inch by ${width} inch price">
                    ${money.format(row.values[index])}
                </button>
            </td>
        `).join("");

        const verticalAxis = !isHeightFiltered && !isWidthFiltered && rowIndex === 0
            ? `<th class="vertical-axis" scope="rowgroup" rowspan="${rows.length}">HEIGHT TO</th>`
            : "";

        return `
            <tr>
                ${verticalAxis}
                <th class="height-heading" scope="row">${row.height}${isHeightFiltered ? '"' : ""}</th>
                ${priceCells}
            </tr>
        `;
    }).join("");

    elements.tableFrame.className = `table-frame${isWidthFiltered ? " is-compact" : ""}`;
    elements.tableFrame.innerHTML = `
        <table class="price-grid${isHeightFiltered ? " is-height-filtered" : ""}${isWidthFiltered ? " is-width-filtered" : ""}">
            <thead>
                <tr>
                    ${axisHeader}
                    ${headerCells}
                </tr>
            </thead>
            <tbody>${bodyRows}</tbody>
        </table>
    `;
}

function openEditor(button) {
    state.editingCell = {
        height: Number(button.dataset.height),
        width: Number(button.dataset.width)
    };

    elements.dialogTitle.textContent = `${state.editingCell.height}" height / ${state.editingCell.width}" width`;
    elements.priceInput.value = button.dataset.price;
    elements.formError.hidden = true;
    elements.formError.textContent = "";
    elements.priceDialog.showModal();
    elements.priceInput.select();
}

async function savePrice(event) {
    event.preventDefault();
    const price = Number(elements.priceInput.value);

    if (!Number.isInteger(price) || price < 0) {
        elements.formError.textContent = "Enter a whole dollar amount.";
        elements.formError.hidden = false;
        return;
    }

    const payload = {
        height: state.editingCell.height,
        width: state.editingCell.width,
        price
    };

    try {
        state.grid = await fetchJson("/api/prices", {
            method: "POST",
            headers: {
                "Accept": "application/json",
                "Content-Type": "application/json"
            },
            body: JSON.stringify(payload)
        });
        elements.priceDialog.close();
        populateFilters();
        renderTable();
        setStatus("Price Saved", "ready");
    } catch (error) {
        elements.formError.textContent = error.message || "Unable to save price.";
        elements.formError.hidden = false;
        setStatus("API Error", "error");
    }
}

elements.tableFrame.addEventListener("click", (event) => {
    const button = event.target.closest(".price-button");
    if (button) {
        openEditor(button);
    }
});

elements.heightFilter.addEventListener("change", (event) => {
    state.selectedHeight = event.target.value;
    renderTable();
});

elements.widthFilter.addEventListener("change", (event) => {
    state.selectedWidth = event.target.value;
    renderTable();
});

elements.clearFilters.addEventListener("click", () => {
    state.selectedHeight = "all";
    state.selectedWidth = "all";
    populateFilters();
    renderTable();
});

elements.retryButton.addEventListener("click", loadGrid);
elements.priceForm.addEventListener("submit", savePrice);
elements.cancelEdit.addEventListener("click", () => elements.priceDialog.close());

loadGrid();
