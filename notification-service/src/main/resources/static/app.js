// Live page for the notification service.
// Every 3 seconds it calls GET /notifications on the same server and updates the list.
// Rows already on the page are kept as they are, so a new alert's mark is not restarted by the next refresh.

const REFRESH_MS = 3000;
const NEW_FOR_MS = 6000; // the same as --new-for in styles.css

const SOURCE_NAMES = { LIVE: "Live", CACHED: "Cached", SAMPLE: "Sample" };

const statusLine = document.getElementById("status");
const sampleNote = document.getElementById("sample-note");
const emptyState = document.getElementById("empty");
const list = document.getElementById("alerts");

// One list item per notification id that is on the page.
const items = new Map();
let firstLoad = true;

async function refresh() {
    try {
        const response = await fetch("/notifications?limit=50");
        if (!response.ok) {
            throw new Error("HTTP " + response.status);
        }
        draw(await response.json());
        showStatus("Updated " + new Date().toLocaleTimeString(), false);
    } catch (error) {
        showStatus("Can not reach the notification service. Trying again every 3 seconds.", true);
    }
}

function showStatus(text, isError) {
    statusLine.textContent = text;
    statusLine.classList.toggle("status-error", isError);
}

function draw(notifications) {
    emptyState.hidden = notifications.length > 0;
    list.hidden = notifications.length === 0;
    sampleNote.hidden = !notifications.some(n => n.priceSource === "SAMPLE");

    // Walk the list in the new order. Existing items are only moved when they are out of place.
    let position = list.firstChild;
    for (const notification of notifications) {
        const item = items.get(notification.id) ?? createItem(notification);
        if (item === position) {
            position = position.nextSibling;
        } else {
            list.insertBefore(item, position);
        }
    }
    // Whatever is left after the last wanted item fell off the end of the list.
    while (position) {
        const next = position.nextSibling;
        items.delete(Number(position.dataset.id));
        position.remove();
        position = next;
    }
    firstLoad = false;
}

function createItem(notification) {
    const item = document.createElement("li");
    item.className = "alert";
    item.dataset.id = notification.id;

    // textContent, not innerHTML, so text from the server is never run as HTML.
    item.append(
        textElement("span", "coin", notification.symbol),
        textElement("span", "message", notification.message),
        timeElement(notification.triggeredAt),
        sourceLabel(notification.priceSource));

    if (!firstLoad) {
        item.classList.add("is-new");
        setTimeout(() => item.classList.remove("is-new"), NEW_FOR_MS);
    }
    items.set(notification.id, item);
    return item;
}

function textElement(tag, className, text) {
    const element = document.createElement(tag);
    element.className = className;
    element.textContent = text;
    return element;
}

// Shows the time of day, with the date added for older alerts. Hover shows the exact time.
function timeElement(isoTime) {
    const when = new Date(isoTime);
    const element = document.createElement("time");
    element.dateTime = isoTime;
    element.title = when.toLocaleString(undefined, { dateStyle: "full", timeStyle: "long" });

    const isToday = when.toDateString() === new Date().toDateString();
    element.textContent = isToday
        ? when.toLocaleTimeString()
        : when.toLocaleString(undefined, { month: "short", day: "numeric", hour: "numeric", minute: "2-digit" });
    return element;
}

function sourceLabel(source) {
    const known = SOURCE_NAMES[source];
    const label = textElement("span", "source", known ?? String(source));
    if (known) {
        label.classList.add("source-" + source.toLowerCase());
    }
    return label;
}

refresh();
setInterval(refresh, REFRESH_MS);
