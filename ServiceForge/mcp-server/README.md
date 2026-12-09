# ServiceForge Dispatcher MCP Server

A TypeScript MCP server that runs over **stdio** and acts as a client of the local ServiceForge Spring API. It exposes three focused tools, two compact read-only resources, and one user-invoked dispatch prompt. It does not expose the in-memory store or start an HTTP MCP server.

## Requirements and start

- Node.js 18 or newer
- ServiceForge backend running at `http://localhost:8080`

From `mcp-server/`:

```powershell
npm install
npm start
```

`npm start` compiles `src/index.ts` and starts the stdio process. The server writes MCP protocol messages to stdout and no customer data or request bodies to logs.

The backend base URL defaults to `http://localhost:8080`. Set `SERVICEFORGE_BASE_URL` to override it. The MCP client limits each backend request to five seconds and returns an actionable connection message if ServiceForge does not respond.

## VS Code MCP configuration

The included `.vscode/mcp.json` configures this server for VS Code. Open the `ServiceForge` directory as the workspace folder, run `npm install` in `mcp-server`, and then start the Spring backend. VS Code starts `node` with the compiled `mcp-server/dist/index.js` process.

```json
{
  "servers": {
    "serviceforge-dispatch": {
      "type": "stdio",
      "command": "node",
      "args": ["${workspaceFolder}\\mcp-server\\dist\\index.js"],
      "env": {
        "SERVICEFORGE_BASE_URL": "http://localhost:8080"
      }
    }
  }
}
```

## MCP surface

| Primitive | Name / URI | Use |
|---|---|---|
| Tool | `get_technician_availability` | Check whether a technician or eligible technicians are free for an existing job's window. Uses the backend's 45-minute buffer. |
| Tool | `get_part_stock` | Check live on-hand and available quantities for an exact SKU in an existing scheduled job. Requires job ID; resolve a part name with the catalog resource first. |
| Tool | `reserve_part_for_job` | The only write. Requires positive quantity, job ID, SKU, and `confirmed: true` after explicit human confirmation. |
| Resource | `serviceforge://catalog/parts` | Current part SKUs, names, on-hand quantities, and available quantities. |
| Resource | `serviceforge://session/dispatch-brief` | Scheduled jobs overlapping 12:00–17:00 local time, assigned technicians, and active reservations. Omits customer details and remains below 2 KB. |
| Prompt | `prep-job-dispatch(jobId)` | User-invoked workflow: read the brief, check availability and stock, and wait for confirmation before reserving. |

Tool inputs are schema-validated before a request is sent. Stock checks use `GET /api/jobs/{jobId}/parts/{partId}/availability`; confirmed reservations use the batch endpoint with one request-ID-bearing line. ServiceForge 400, 404, and 409 responses are returned as actionable messages; the backend remains the source of truth for stock and job validity.

## Backend compatibility notes

This checkout seeds the compressor clutch as SKU `P-100` with one unit. The technician records currently expose names and regions, but not skills, and job records do not expose `requiredSkill`. Availability checks work by job and optional technician ID; a skill-filtered request reports that matching is unavailable rather than guessing. The prompt also instructs the agent to disclose when skill matching cannot be verified.

The existing API did not expose which job owned a reservation. The backend now has a narrow `GET /api/jobs/{jobId}/reservations` read endpoint that returns only job ID, SKU, quantity, and status; the brief uses it to show active reservations without exposing user IDs or request IDs.

## Test

```powershell
npm test
```

The tests build the TypeScript server and run it over stdio against a stub ServiceForge API. They verify the exact tool/resource/prompt surface, the 45-minute availability contract, resource contents and size, name-to-SKU catalog lookup, confirmation gating, and actionable stock-shortage errors.
