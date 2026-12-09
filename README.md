# StockDragon

## Local Development Setup

### Prerequisites
- Java 21
- Docker & Docker Compose (for PostgreSQL, Flyway migrations, and SeaweedFS)
- Node.js & npm (for `applications/frontend-app`)

### 1. Start Infrastructure
Start PostgreSQL (with Flyway migrations) and SeaweedFS using the helper scripts in `tools/local/scripts/`:

- **Windows (PowerShell):**
  - `.\tools\local\scripts\windows\start-and-patch-db.ps1`
  - `.\tools\local\scripts\windows\start-seaweedfs.ps1`
- **Linux / macOS:**
  - `./tools/local/scripts/linux/start-and-patch-db.sh`
  - `./tools/local/scripts/linux/start-seaweedfs.sh`

### 2. Configure Environment Variables (`.env`)
Copy `.env.example` to `.env` in the repository root and fill in the required values:

```bash
cp .env.example .env
```

`applications/backend-api` validates required properties at startup and will fail to boot if required variables are missing or blank.

| Variable | Required | Description |
| :--- | :--- | :--- |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Yes | PostgreSQL connection settings (defaults match local Docker setup). |
| `JWT_SECRET` | Yes | Signing secret for JWT tokens (use a random string of at least 32 characters). |
| `SEC_USER_AGENT` | Yes | User-Agent sent to SEC EDGAR API (e.g., `YourName your.email@domain.com`). |
| `SEAWEED_*` | Yes | SeaweedFS S3 credentials and endpoint (defaults match local Docker setup). |
| `ALPACA_API_KEY_ID`, `ALPACA_API_SECRET_KEY` | Yes | Alpaca Market Data API credentials for live US stock quotes. |

#### Generating Alpaca API Keys (Free Paper Trading Account)
StockDragon uses **Alpaca Market Data API v2** (`iex` real-time feed by default) to fetch live US equity quotes. A free **Paper Trading** account is sufficient — **no live brokerage application, KYC, or deposit is required**.

1. Sign up at [app.alpaca.markets/signup](https://app.alpaca.markets/signup) using your name, email, and country of tax residence (e.g., `Poland` — if the country dropdown does not open immediately, start typing the country name).
2. Complete email verification and enable Multi-Factor Authentication (MFA).
3. In the dashboard, make sure you are in the **Paper Trading** view (top-left account selector), not *Live Trading*.
4. Open the **API Keys** panel and click **Generate New Key**.
5. Immediately copy both the **API Key ID** and **Secret Key** into your `.env` file (`ALPACA_API_KEY_ID` and `ALPACA_API_SECRET_KEY`). The Secret Key is displayed only once.

Optional overrides in `.env` / `application.properties`:
- `ALPACA_DATA_FEED` (`iex` by default for real-time IEX quotes; `delayed_sip` for 15-minute delayed consolidated US market data)
- `STOCK_QUOTES_CACHE_TTL` (default `PT30S`)
- `STOCK_QUOTES_RATE_LIMIT_PER_MINUTE` (default `180`, below Alpaca Basic's `200 req/min` limit)

### 3. Run & Test
- **Run backend:** `./gradlew :applications:backend-api:bootRun` (or `.\gradlew.bat :applications:backend-api:bootRun` on Windows)
- **Run frontend:** `cd applications/frontend-app && npm install && npm run dev`
- **Run tests:**
  - Libraries: `./gradlew -p libraries test`
  - Modules & apps: `./gradlew test`
