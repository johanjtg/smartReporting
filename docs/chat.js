// ── Config ────────────────────────────────────────────────
// Local dev:   http://localhost:8080
// Azure:       https://smart-reporting-api.victoriouscoast-02d90a6a.westeurope.azurecontainerapps.io
const API_BASE = window.BACKEND_URL
    || 'https://smart-reporting-api.victoriouscoast-02d90a6a.westeurope.azurecontainerapps.io';

// ── Helpers ───────────────────────────────────────────────
const chatWindow     = document.getElementById('chatWindow');
const questionInput  = document.getElementById('questionInput');
const loadingOverlay = document.getElementById('loadingOverlay');
const loadingText    = document.getElementById('loadingText');

function showLoading(msg) {
    loadingText.textContent = msg || 'Thinking…';
    loadingOverlay.classList.remove('hidden');
}
function hideLoading() { loadingOverlay.classList.add('hidden'); }

function appendMessage(role, text) {
    const wrap = document.createElement('div');
    wrap.className = `message ${role}`;

    const avatar = document.createElement('div');
    avatar.className = 'avatar';
    avatar.textContent = role === 'user' ? 'You' : 'AI';

    const bubble = document.createElement('div');
    bubble.className = 'bubble';
    bubble.innerHTML = text.replace(/\n/g, '<br>');

    wrap.appendChild(avatar);
    wrap.appendChild(bubble);
    chatWindow.appendChild(wrap);
    chatWindow.scrollTop = chatWindow.scrollHeight;
    return bubble;
}

// ── Chat ──────────────────────────────────────────────────
async function sendQuestion() {
    const q = questionInput.value.trim();
    if (!q) return;
    questionInput.value = '';
    askQuestion(q);
}

async function askQuestion(question) {
    appendMessage('user', question);

    const thinkingBubble = appendMessage('assistant', '…');
    thinkingBubble.classList.add('typing');

    try {
        const res = await fetch(`${API_BASE}/api/chat`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ question })
        });

        if (!res.ok) throw new Error(`Server error ${res.status}`);

        const data = await res.json();
        thinkingBubble.classList.remove('typing');
        thinkingBubble.innerHTML = data.answer.replace(/\n/g, '<br>');
        chatWindow.scrollTop = chatWindow.scrollHeight;

    } catch (err) {
        thinkingBubble.classList.remove('typing');
        thinkingBubble.innerHTML = `<span style="color:#c83232">Sorry, something went wrong: ${err.message}</span>`;
    }
}

// ── Report ────────────────────────────────────────────────
async function generateReport() {
    showLoading('Generating your personalised report…');
    try {
        const res = await fetch(`${API_BASE}/api/report`);
        if (!res.ok) throw new Error(`Server error ${res.status}`);

        const blob = await res.blob();
        const url  = URL.createObjectURL(blob);
        const a    = document.createElement('a');
        a.href     = url;
        a.download = 'smart-report.pdf';
        a.click();
        URL.revokeObjectURL(url);
    } catch (err) {
        alert('Could not generate report: ' + err.message);
    } finally {
        hideLoading();
    }
}

// ── Analysis panel ────────────────────────────────────────
async function loadAnalysis() {
    const panel = document.getElementById('analysisPanel');
    showLoading('Analysing your transactions…');

    try {
        const res = await fetch(`${API_BASE}/api/analyze`);
        if (!res.ok) throw new Error(`Server error ${res.status}`);
        const d = await res.json();

        panel.classList.remove('hidden');
        panel.innerHTML = `
            <div class="kpi-row">
                <div class="kpi-card">
                    <div class="kpi-label">Total Income</div>
                    <div class="kpi-value green">€${d.totalIncome}</div>
                </div>
                <div class="kpi-card">
                    <div class="kpi-label">Total Expenses</div>
                    <div class="kpi-value red">€${d.totalExpenses}</div>
                </div>
                <div class="kpi-card">
                    <div class="kpi-label">Net Savings</div>
                    <div class="kpi-value ${d.netSavings >= 0 ? 'green' : 'red'}">€${d.netSavings}</div>
                </div>
            </div>
            <strong>Spending by Category</strong><br><br>
            ${Object.entries(d.spendingByCategory)
                .sort(([,a],[,b]) => b - a)
                .map(([cat, amt]) => `
                    <div class="category-row">
                        <span>${cat}</span>
                        <strong>€${Number(amt).toFixed(2)}</strong>
                    </div>`).join('')}
            <br>
            <strong>AI Insights</strong>
            <p style="margin-top:8px;line-height:1.6">${d.aiInsights}</p>
        `;
    } catch (err) {
        panel.classList.remove('hidden');
        panel.textContent = 'Could not load analysis: ' + err.message;
    } finally {
        hideLoading();
    }
}
