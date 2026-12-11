# ABN AMRO Smart Reporting

AI-powered financial reporting assistant for retail banking customers.

**Live demo:** https://johanjtg.github.io/smartReporting/

---

## 2-Minute Pitch

> Think about the last time a customer actually read their bank statement.
> They probably didn't. And even if they did, they couldn't ask it a question.

Today, retail customers get a PDF once a month. It's static, it's generic, and it doesn't speak to them. They want to know: where did my money go? Am I spending too much on dining? Can I afford a house in three years? Right now, they have to figure that out themselves.

We built Smart Reporting to change that.

It's an AI assistant embedded in your banking experience. You type a question in plain English — "show me my groceries last month" or "how close am I to saving for a home?" — and you get an instant, personalised answer. Not a list of transactions. An actual answer, with follow-up suggestions, just like talking to a financial advisor.

But here's what makes it different from a chatbot: we close the loop.

After your session, you download a PDF report that reflects exactly what you explored. If you asked about groceries, the report filters to groceries. If you asked about November, it shows November. Your questions and answers are included, the insights are tailored to you, and there's a goal projection showing how long until you reach your savings target. It's something you can save, share with your partner, or bring to a mortgage advisor.

On top of that, it proactively flags things you might miss — duplicate charges, subscriptions you're no longer using, recurring costs creeping up month on month.

Reporting is ABN AMRO's domain. We're not just showing data — we're making it actionable. This reduces support calls, builds customer trust, and gives people a reason to open their banking app beyond just checking their balance.

And this is just day one.

Imagine this running on real transaction data across millions of ABN AMRO customers. The assistant that knows you spent 30% more on energy this winter and suggests switching providers. The one that notices your salary went up and asks if you want to adjust your savings goal. The one that sees you've been paying for a gym membership for eight months without a single visit.

Imagine a couple planning to buy a house — they open the app together, ask their questions, and walk out of that session with a shared PDF they can hand to their mortgage advisor the next morning. No spreadsheets. No manual calculations. Just clarity.

Or a small business owner who asks "was November profitable?" and gets an answer in seconds, not after three hours in Excel.

We talk about personalised banking. This is what it actually looks like — a bank that listens, remembers, and reports back in a way that makes sense to you.

The foundation is here. The AI is live. The only thing missing is the data.

Built on Azure OpenAI, Spring Boot, and deployed on Azure — in one hackathon day.

---

## Tech Stack

| Layer | Technology |
|-------|-----------|
| Backend | Java 21, Spring Boot 3, Spring AI |
| AI | Azure OpenAI (gpt-4o) |
| PDF | OpenPDF |
| Frontend | HTML/CSS/JS, Chart.js, GitHub Pages |
| Deploy | Azure Container Apps |

## Features

- **Natural language Q&A** — ask anything about your finances
- **Smart PDF reports** — personalised to your session, filtered by category and date
- **Spending charts** — donut breakdown + monthly stacked bar
- **Payment intelligence** — duplicate detection, unused subscriptions, recurring costs
- **Goal projection** — home purchase savings timeline
- **Follow-up suggestions** — guided exploration of your finances

## Running Locally

```bash
# Requires Java 21
export AZURE_OPENAI_ENDPOINT=https://your-resource.openai.azure.com/
export AZURE_OPENAI_KEY=your-key
export AZURE_OPENAI_DEPLOYMENT=gpt-4o

cd backend
./mvnw spring-boot:run
```

Then open `docs/index.html` in your browser.
