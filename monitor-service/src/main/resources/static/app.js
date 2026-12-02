function row(values, stateIndex) {
    const tr = document.createElement('tr');
    values.forEach((value, index) => {
        const td = document.createElement('td');
        if (index === stateIndex) {
            const badge = document.createElement('span');
            badge.className = 'badge ' + value;
            badge.textContent = value;
            td.appendChild(badge);
        } else {
            td.textContent = value;
        }
        tr.appendChild(td);
    });
    return tr;
}

async function getJson(url) {
    const response = await fetch(url);
    if (!response.ok) {
        throw new Error('HTTP ' + response.status);
    }
    return response.json();
}

async function refresh() {
    const connection = document.getElementById('connection');
    try {
        const [statuses, events] = await Promise.all([getJson('/api/status'), getJson('/api/events')]);

        document.getElementById('status').replaceChildren(...statuses.map(s =>
            row(['P' + s.philosopherId, s.state, s.logicalClock, s.mealsCompleted], 1)));

        // Le plus récent en haut du journal.
        document.getElementById('events').replaceChildren(...events.reverse().map(e =>
            row([new Date(e.timestamp).toLocaleTimeString(), 'P' + e.philosopherId, e.state, e.logicalClock], 2)));

        connection.hidden = true;
    } catch (error) {
        connection.hidden = false;
    }
}

refresh();
setInterval(refresh, 1000);
