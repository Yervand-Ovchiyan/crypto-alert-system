// Live page for the notification service.
// Every 3 seconds it calls GET /notifications on the same server and redraws the table.

const REFRESH_MS = 3000;

const statusText = document.getElementById("status");
const emptyState = document.getElementById("empty");
const table = document.getElementById("alerts");
const rows = document.getElementById("rows");

// Ids already on the page, so rows that arrive later can be marked as new.
const seenIds = new Set();
let firstLoad = true;

async function refresh() {
    try {
        const response = await fetch("/notifications?limit=50");
        if (!response.ok) {
            throw new Error("HTTP " + response.status);
        }
        const notifications = await response.json();
        draw(notifications);
        statusText.textContent = "Updated " + new Date().toLocaleTimeString();
        statusText.classList.remove("error");
    } catch (error) {
        statusText.textContent = "Can not reach the notification service. Trying again.";
        statusText.classList.add("error");
    }
}

function draw(notifications) {
    const isEmpty = notifications.length === 0;
    emptyState.hidden = !isEmpty;
    table.hidden = isEmpty;

    rows.replaceChildren(...notifications.map(toRow));

    notifications.forEach(n => seenIds.add(n.id));
    firstLoad = false;
}

function toRow(notification) {
    const row = document.createElement("tr");
    if (!firstLoad && !seenIds.has(notification.id)) {
        row.classList.add("new");
    }

    // textContent, not innerHTML, so text from the server is never run as HTML.
    row.append(
        cell(notification.symbol, "coin"),
        cell(notification.message),
        cell(new Date(notification.triggeredAt).toLocaleString(), "time"),
        labelCell(notification.priceSource));
    return row;
}

function cell(text, className) {
    const td = document.createElement("td");
    td.textContent = text;
    if (className) {
        td.className = className;
    }
    return td;
}

function labelCell(source) {
    const label = document.createElement("span");
    label.textContent = source;
    label.className = "label label-" + String(source).toLowerCase();

    const td = document.createElement("td");
    td.append(label);
    return td;
}

refresh();
setInterval(refresh, REFRESH_MS);
