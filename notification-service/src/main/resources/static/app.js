// Live page for the notification service.
// Every 3 seconds it calls GET /notifications on the same server and updates the list.
// Rows already on the page are kept as they are, so a new alert's mark is not restarted by the next refresh.

const REFRESH_MS = 3000;
const NEW_FOR_MS = 6000; // the same as --new-for in styles.css

const SOURCE_NAMES = { LIVE: "Live", CACHED: "Cached", SAMPLE: "Sample" };

// Each coin gets its own tile color in styles.css. A coin not listed here gets a plain tile.
const COIN_NAMES = { BTC: "Bitcoin", ETH: "Ethereum", SOL: "Solana" };

const statusLine = document.getElementById("status");
const statusText = statusLine.querySelector(".status-text");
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
        showStatus("Checking every 3 seconds. Last update " + new Date().toLocaleTimeString() + ".", false);
    } catch (error) {
        showStatus("Can not reach the notification service. Trying again every 3 seconds.", true);
    }
}

function showStatus(text, isError) {
    statusText.textContent = text;
    statusLine.classList.toggle("status-error", isError);

    // Restart the dot's short beat, so each good refresh is visible.
    statusLine.classList.remove("beat");
    if (!isError) {
        void statusLine.offsetWidth; // forces the browser to see the class was removed
        statusLine.classList.add("beat");
    }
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

    // Screen readers announce rows added after the first load, not the whole list at once.
    if (firstLoad) {
        list.setAttribute("aria-live", "polite");
    }
    firstLoad = false;
}

function createItem(notification) {
    const item = document.createElement("li");
    item.className = "alert";
    item.dataset.id = notification.id;

    // textContent, not innerHTML, so text from the server is never run as HTML.
    const body = document.createElement("div");
    body.className = "body";
    const coinName = COIN_NAMES[notification.symbol];
    if (coinName) {
        body.append(textElement("span", "coin-name", coinName));
    }
    body.append(textElement("span", "message", notification.message));

    const when = document.createElement("div");
    when.className = "when";
    when.append(textElement("span", "new-tag", "New"), timeElement(notification.triggeredAt));

    item.append(coinTile(notification.symbol), body, when, sourceLabel(notification.priceSource));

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

function coinTile(symbol) {
    const tile = textElement("span", "coin-tile", symbol);
    if (COIN_NAMES[symbol]) {
        tile.classList.add("coin-" + symbol.toLowerCase());
    }
    return tile;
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
