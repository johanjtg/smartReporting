const API_BASE = window.BACKEND_URL
    || 'https://smart-reporting-api.victoriouscoast-02d90a6a.westeurope.azurecontainerapps.io';

// Category → emoji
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

let allTransactions = [];

// ── Boot ──────────────────────────────────────────────────
window.addEventListener('DOMContentLoaded', () => {
    loadDashboard();
});

async function loadDashboard() {
    await Promise.all([loadTransactions(), loadAnalysis()]);
}

// ── Transactions ──────────────────────────────────────────
async function loadTransactions() {
    try {
        const res = await fetch(`${API_BASE}/api/transactions`);
        allTransactions = await res.json();
        populateCategoryFilter();
        renderTransactions(allTransactions);
    } catch {
        document.getElementById('txList').innerHTML =
            '<div class="tx-loading">Could not load transactions.</div>';
    }
}

function populateCategoryFilter() {
    const cats = [...new Set(allTransactions.map(t => t.category))].sort();
    const sel = document.getElementById('txCategory');
    cats.forEach(c => {
        const opt = document.createElement('option');
        opt.value = c; opt.textContent = c;
        sel.appendChild(opt);
    });
}

function renderTransactions(list) {
    const container = document.getElementById('txList');
    if (!list.length) {
        container.innerHTML = '<div class="tx-loading">No transactions match.</div>';
        return;
    }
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
    const filtered = allTransactions.filter(t =>
        (!cat || t.category === cat) &&
        (!q   || t.merchant.toLowerCase().includes(q) || (t.description || '').toLowerCase().includes(q))
    );
    renderTransactions(filtered);
}

// ── Analysis / KPIs ───────────────────────────────────────
async function loadAnalysis() {
    try {
        const res  = await fetch(`${API_BASE}/api/analyze`);
        const data = await res.json();

        document.getElementById('customerName').textContent = data.customerName;
        document.getElementById('customerAvatar').textContent =
            data.customerName.split(' ').map(n => n[0]).join('').slice(0, 2).toUpperCase();

        document.getElementById('kpiIncome').textContent   = `€${Number(data.totalIncome).toFixed(2)}`;
        document.getElementById('kpiExpenses').textContent = `€${Number(data.totalExpenses).toFixed(2)}`;

        const savings = Number(data.netSavings);
        const kpiSav  = document.getElementById('kpiSavings');
        kpiSav.textContent = `€${savings.toFixed(2)}`;
        kpiSav.classList.add(savings >= 0 ? 'green' : 'red');

        document.getElementById('kpiTop').textContent = data.topSpendingCategory;
    } catch {
        document.getElementById('customerName').textContent = 'Alex van der Berg';
    }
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
        bodyEl.innerHTML = data.answer
            .replace(/\n/g, '<br>')
            .replace(/\*\*(.*?)\*\*/g, '<strong>$1</strong>');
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
        const res  = await fetch(`${API_BASE}/api/report`);
        const blob = await res.blob();
        const url  = URL.createObjectURL(blob);
        const a    = document.createElement('a');
        a.href = url; a.download = 'smart-report.pdf';
        a.click();
        URL.revokeObjectURL(url);
    } catch (err) {
        alert('Could not generate report: ' + err.message);
    } finally {
        overlay.classList.add('hidden');
    }
}
