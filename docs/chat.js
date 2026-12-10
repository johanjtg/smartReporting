const API_BASE = window.BACKEND_URL
    || 'https://smart-reporting-api.victoriouscoast-02d90a6a.westeurope.azurecontainerapps.io';

const ICONS = {
    Income:        { emoji: '💰', cls: 'icon-income' },
    Housing:       { emoji: '🏠', cls: 'icon-housing' },
    Groceries:     { emoji: '🛒', cls: 'icon-groceries' },
    Dining:        { emoji: '🍽️', cls: 'icon-dining' },
    Transport:     { emoji: '🚆', cls: 'icon-transport' },
    Subscriptions: { emoji: '📱', cls: 'icon-subscriptions' },
    Health:        { emoji: '💊', cls: 'icon-health' },
    Shopping:      { emoji: '🛍️', cls: 'icon-shopping' },
    Savings:       { emoji: '🐷', cls: 'icon-savings' },
};

const CHART_COLORS = [
    '#009b77','#3b82f6','#f59e0b','#ef4444',
    '#8b5cf6','#ec4899','#14b8a6','#f97316'
];

let allTransactions = [];
let donutChart = null;
let barChart   = null;
let sessionHistory = [];   // tracks {q, a} pairs for personalised PDF

window.addEventListener('DOMContentLoaded', () => {
    Promise.all([loadTransactions(), loadAnalysis(), loadAlerts()]);
});

// ── KPIs + charts ─────────────────────────────────────────
async function loadAnalysis() {
    try {
        const res  = await fetch(`${API_BASE}/api/analyze`);
        const data = await res.json();

        document.getElementById('customerName').textContent = data.customerName;
        document.getElementById('customerAvatar').textContent =
            data.customerName.split(' ').map(n => n[0]).join('').slice(0,2).toUpperCase();

        const income   = Number(data.totalIncome)   / 3;
        const expenses = Number(data.totalExpenses) / 3;
        const savings  = Number(data.netSavings)    / 3;

        document.getElementById('kpiIncome').textContent   = `€${income.toFixed(0)}/mo`;
        document.getElementById('kpiExpenses').textContent = `€${expenses.toFixed(0)}/mo`;
        const kpiSav = document.getElementById('kpiSavings');
        kpiSav.textContent = `€${savings.toFixed(0)}/mo`;
        kpiSav.classList.add(savings >= 0 ? 'green' : 'red');
        document.getElementById('kpiTop').textContent = data.topSpendingCategory;

        renderCharts(data.spendingByCategory);
    } catch {
        document.getElementById('customerName').textContent = 'Alex van der Berg';
    }
}

function renderCharts(spendingByCategory) {
    const sorted = Object.entries(spendingByCategory)
        .sort(([,a],[,b]) => b - a);
    const labels = sorted.map(([k]) => k);
    const values = sorted.map(([,v]) => Number(v).toFixed(2));

    // Donut
    const donutCtx = document.getElementById('donutChart').getContext('2d');
    if (donutChart) donutChart.destroy();
    donutChart = new Chart(donutCtx, {
        type: 'doughnut',
        data: {
            labels,
            datasets: [{ data: values, backgroundColor: CHART_COLORS, borderWidth: 2, borderColor: '#fff' }]
        },
        options: {
            cutout: '65%',
            plugins: {
                legend: { position: 'right', labels: { font: { size: 11 }, boxWidth: 12, padding: 10 } }
            }
        }
    });

    // Bar — monthly breakdown from transactions
    const months = ['Sep', 'Oct', 'Nov'];
    const monthNums = [9, 10, 11];
    const topCats = labels.slice(0, 4);
    const barCtx = document.getElementById('barChart').getContext('2d');
    if (barChart) barChart.destroy();
    barChart = new Chart(barCtx, {
        type: 'bar',
        data: {
            labels: months,
            datasets: topCats.map((cat, i) => ({
                label: cat,
                data: monthNums.map(m =>
                    allTransactions
                        .filter(t => t.category === cat && new Date(t.date).getMonth() + 1 === m && t.amount < 0)
                        .reduce((sum, t) => sum + Math.abs(t.amount), 0)
                        .toFixed(2)
                ),
                backgroundColor: CHART_COLORS[i],
                borderRadius: 4,
            }))
        },
        options: {
            plugins: { legend: { labels: { font: { size: 11 }, boxWidth: 12 } } },
            scales: {
                x: { stacked: true, grid: { display: false } },
                y: { stacked: true, ticks: { callback: v => `€${v}` } }
            }
        }
    });
}

// ── Payment alerts ────────────────────────────────────────
async function loadAlerts() {
    const list = document.getElementById('alertsList');
    try {
        const res    = await fetch(`${API_BASE}/api/payments/alerts`);
        const alerts = await res.json();

        if (!alerts.length) {
            list.innerHTML = '<div class="alert-loading">No issues detected in your recent payments.</div>';
            return;
        }

        const typeClass = { DUPLICATE: 'duplicate', UNUSED_SUBSCRIPTION: 'unused', RECURRING: 'recurring' };
        list.innerHTML = alerts.map(a => `
            <div class="alert-item ${typeClass[a.type] || ''}">
                <div class="alert-emoji">${a.icon}</div>
                <div class="alert-content">
                    <div class="alert-title">${a.title}</div>
                    <div class="alert-desc">${a.description}</div>
                </div>
                <div class="alert-amount">${a.amount}</div>
            </div>`).join('');
    } catch {
        list.innerHTML = '<div class="alert-loading">Could not load payment alerts.</div>';
    }
}

// ── Transactions ──────────────────────────────────────────
async function loadTransactions() {
    try {
        const res = await fetch(`${API_BASE}/api/transactions`);
        allTransactions = await res.json();
        populateCategoryFilter();
        renderTransactions(allTransactions);
    } catch {
        document.getElementById('txList').innerHTML = '<div class="tx-loading">Could not load transactions.</div>';
    }
}

function populateCategoryFilter() {
    const cats = [...new Set(allTransactions.map(t => t.category))].sort();
    const sel  = document.getElementById('txCategory');
    cats.forEach(c => { const o = document.createElement('option'); o.value = c; o.textContent = c; sel.appendChild(o); });
}

function renderTransactions(list) {
    const container = document.getElementById('txList');
    if (!list.length) { container.innerHTML = '<div class="tx-loading">No transactions match.</div>'; return; }
    container.innerHTML = list.map(t => {
        const icon   = ICONS[t.category] || { emoji: '💳', cls: 'icon-default' };
        const pos    = t.amount > 0;
        const amount = `${pos ? '+' : ''}€${Math.abs(t.amount).toFixed(2)}`;
        const date   = new Date(t.date).toLocaleDateString('en-GB', { day:'2-digit', month:'short', year:'numeric' });
        return `
        <div class="tx-row">
            <div class="tx-icon ${icon.cls}">${icon.emoji}</div>
            <div class="tx-info">
                <div class="tx-merchant">${t.merchant}</div>
                <div class="tx-meta">
                    <span class="tx-date">${date}</span>
                    <span class="tx-category">${t.category}</span>
                </div>
            </div>
            <div class="tx-amount ${pos ? 'positive' : 'negative'}">${amount}</div>
        </div>`;
    }).join('');
}

function filterTransactions() {
    const q   = document.getElementById('txSearch').value.toLowerCase();
    const cat = document.getElementById('txCategory').value;
    renderTransactions(allTransactions.filter(t =>
        (!cat || t.category === cat) &&
        (!q   || t.merchant.toLowerCase().includes(q) || (t.description||'').toLowerCase().includes(q))
    ));
}

// ── Search / AI ───────────────────────────────────────────
function fillAndSearch(q) {
    document.getElementById('searchInput').value = q;
    runSearch();
}

async function runSearch() {
    const q = document.getElementById('searchInput').value.trim();
    if (!q) return;

    const overlay    = document.getElementById('loadingOverlay');
    const panel      = document.getElementById('answerPanel');
    const bodyEl     = document.getElementById('answerBody');
    const questionEl = document.getElementById('answerQuestion');
    const fuEl       = document.getElementById('followUps');

    overlay.classList.remove('hidden');
    document.getElementById('loadingText').textContent = 'Analysing your finances…';

    try {
        const res  = await fetch(`${API_BASE}/api/chat`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ question: q })
        });
        const data = await res.json();

        questionEl.textContent = `"${q}"`;
        const answer = data.answer || '';
        bodyEl.innerHTML = answer
            .replace(/\n/g, '<br>')
            .replace(/\*\*(.*?)\*\*/g, '<strong>$1</strong>');

        // Record Q&A for personalised PDF
        sessionHistory.push({ q, a: answer });

        // Follow-ups
        fuEl.innerHTML = '';
        if (data.followUps && data.followUps.length) {
            const label = document.createElement('div');
            label.className = 'followups-label';
            label.textContent = 'People also ask:';
            fuEl.appendChild(label);
            data.followUps.forEach(fu => {
                const btn = document.createElement('button');
                btn.className = 'followup-chip';
                btn.textContent = fu;
                btn.onclick = () => fillAndSearch(fu);
                fuEl.appendChild(btn);
            });
            fuEl.classList.remove('hidden');
        }

        panel.classList.remove('hidden');
        panel.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
    } catch (err) {
        panel.classList.remove('hidden');
        bodyEl.textContent = 'Could not get an answer: ' + err.message;
    } finally {
        overlay.classList.add('hidden');
    }
}

// ── PDF ───────────────────────────────────────────────────
async function generateReport() {
    const overlay = document.getElementById('loadingOverlay');
    overlay.classList.remove('hidden');
    document.getElementById('loadingText').textContent = 'Generating your report…';
    try {
        const res  = await fetch(`${API_BASE}/api/report`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ questions: sessionHistory })
        });
        const blob = await res.blob();
        const url  = URL.createObjectURL(blob);
        const a    = document.createElement('a');
        a.href = url; a.download = 'smart-report.pdf'; a.click();
        URL.revokeObjectURL(url);
    } catch (err) {
        alert('Could not generate report: ' + err.message);
    } finally {
        overlay.classList.add('hidden');
    }
}
