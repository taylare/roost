# Roost

A home loan and mortgage engine that shows its working. Built with Java 21 and Spring Boot.

Move a slider and watch the repayment, the balance chart and the full schedule update. Compare
"what if" scenarios side by side, and check affordability with a reason given for every rule.

> Roost is a portfolio project. It is not a lender and nothing in it is financial advice.
> The lending rules and tax brackets are illustrative.

## What it does

- Weekly, fortnightly and monthly repayment schedules
- Offset account, extra repayments, interest-only periods and rate changes
- Side-by-side comparison of up to four scenarios
- Affordability result of approved, needs review or declined, with plain-English reasons
- Maximum borrowing estimate

## How the money maths works

- Every amount is a `BigDecimal`. Floating point never touches money on the server.
- Interest accrues daily on a 365-day year.
- Each interest charge is rounded to the cent once, using half-up rounding.
- Money in the offset account reduces the balance that earns interest.
- A rate change recalculates the repayment from the current balance and remaining term.
- The final repayment is adjusted so the loan closes at exactly zero.

## Run it

You need Java 21 and Maven.

```bash
mvn spring-boot:run
```

Then open http://localhost:8080.

```bash
mvn test
```

## API

| Method | Path | Purpose |
| --- | --- | --- |
| POST | `/api/loans/calculate` | Summary and schedule for one loan |
| POST | `/api/loans/compare` | Compare two to four scenarios |
| POST | `/api/affordability` | Affordability decision with reasons |
| GET | `/api/affordability/policy` | The lending rules in use |
| GET | `/actuator/health` | Health check |

```bash
curl -s http://localhost:8080/api/loans/calculate \
  -H 'Content-Type: application/json' \
  -d '{"amount": 600000, "annualRate": 6, "termYears": 30, "frequency": "MONTHLY"}'
```

Invalid input returns problem details (RFC 9457) with a message for each field.

## Changing the lending rules

The thresholds live under `roost.affordability` in `src/main/resources/application.yml`,
so they can be changed without touching the code.

## Deploying

See [deploy/README.md](deploy/README.md).
