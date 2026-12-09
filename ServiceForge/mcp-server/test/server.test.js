import assert from "node:assert/strict";
import { createServer } from "node:http";
import { once } from "node:events";
import path from "node:path";
import { fileURLToPath } from "node:url";
import test from "node:test";
import { Client } from "@modelcontextprotocol/sdk/client/index.js";
import { StdioClientTransport } from "@modelcontextprotocol/sdk/client/stdio.js";

const directory = path.dirname(fileURLToPath(import.meta.url));
const serverPath = path.resolve(directory, "../dist/index.js");

function localDateTime(date) {
  const twoDigits = (value) => String(value).padStart(2, "0");
  return `${date.getFullYear()}-${twoDigits(date.getMonth() + 1)}-${twoDigits(date.getDate())}T${twoDigits(date.getHours())}:${twoDigits(date.getMinutes())}:${twoDigits(date.getSeconds())}`;
}

async function startBackendStub() {
  const requests = [];
  let reservations = [];
  const now = new Date();
  const start = new Date(now);
  start.setHours(14, 0, 0, 0);
  const end = new Date(now);
  end.setHours(15, 30, 0, 0);
  const job = {
    id: 1,
    technicianId: 1,
    customerName: "Private customer",
    startTime: localDateTime(start),
    endTime: localDateTime(end),
    status: "SCHEDULED",
    requiredSkill: "HVAC",
  };
  const technicians = [
    { id: 1, name: "Alex Rivera", skills: ["HVAC", "Electrical"] },
    { id: 2, name: "Jordan Blake", skills: ["Plumbing", "HVAC"] },
    { id: 3, name: "Sam Okonkwo", skills: ["Electrical", "Appliance"] },
  ];
  const part = {
    partId: "P-100",
    name: "Compressor clutch",
    onHandQuantity: 1,
    availableQuantity: 1,
  };

  const backend = createServer(async (request, response) => {
    requests.push({ method: request.method, url: request.url });
    response.setHeader("content-type", "application/json");
    const send = (status, body) => {
      response.statusCode = status;
      response.end(JSON.stringify(body));
    };

    if (request.method === "GET" && request.url === "/api/jobs") {
      send(200, [job]);
    } else if (request.method === "GET" && request.url === "/api/jobs/1") {
      send(200, job);
    } else if (request.method === "GET" && request.url === "/api/technicians") {
      send(200, technicians);
    } else if (request.method === "GET" && request.url.startsWith("/api/technicians/availability?")) {
      send(200, technicians);
    } else if (request.method === "GET" && request.url === "/api/parts") {
      send(200, [part]);
    } else if (request.method === "GET" && request.url === "/api/jobs/1/parts/P-100/availability") {
      send(200, { ...part, availableQuantity: 1 - reservations.reduce((sum, item) => sum + item.quantity, 0) });
    } else if (request.method === "GET" && request.url === "/api/jobs/1/parts/UNKNOWN/availability") {
      send(404, { message: "No part with id UNKNOWN" });
    } else if (request.method === "GET" && request.url === "/api/jobs/1/reservations") {
      send(200, reservations);
    } else if (request.method === "POST" && request.url === "/api/jobs/1/reservations/batch") {
      let payload = "";
      for await (const chunk of request) payload += chunk;
      requests[requests.length - 1].body = payload;
      const body = JSON.parse(payload);
      const line = body.lines[0];
      const available = part.availableQuantity - reservations.reduce((sum, item) => sum + item.quantity, 0);
      if (line.quantity > available) {
        send(200, { lines: [{
          partId: line.partId,
          requestedQuantity: line.quantity,
          availableQuantity: available,
          shortageQuantity: line.quantity - available,
          outcome: "SHORT",
          reservationId: null,
        }] });
      } else {
        reservations.push({
          jobId: 1,
          partId: line.partId,
          quantity: line.quantity,
          status: "ACTIVE",
        });
        send(200, { lines: [{
          partId: line.partId,
          requestedQuantity: line.quantity,
          availableQuantity: available,
          shortageQuantity: 0,
          outcome: "RESERVED",
          reservationId: "reservation-1",
        }] });
      }
    } else {
      send(404, { message: "Not found" });
    }
  });
  backend.listen(0, "127.0.0.1");
  await once(backend, "listening");

  return {
    backend,
    requests,
    url: `http://127.0.0.1:${backend.address().port}`,
  };
}

test("stdio MCP exposes only the dispatcher tools, resources, and prompt", async (t) => {
  const backend = await startBackendStub();
  const transport = new StdioClientTransport({
    command: process.execPath,
    args: [serverPath],
    env: { ...process.env, SERVICEFORGE_BASE_URL: backend.url },
  });
  const client = new Client({ name: "serviceforge-mcp-test", version: "1.0.0" });

  t.after(async () => {
    await client.close().catch(() => {});
    backend.backend.close();
  });

  await client.connect(transport);

  const tools = await client.listTools();
  assert.deepEqual(
    tools.tools.map(({ name }) => name).sort(),
    [
      "get_part_stock",
      "get_technician_availability",
      "reserve_part_for_job",
    ],
  );
  assert.deepEqual(tools.tools.find(({ name }) => name === "reserve_part_for_job").inputSchema.required, [
    "jobId",
    "sku",
    "quantity",
    "confirmed",
    "requestId",
  ]);
  assert.deepEqual(tools.tools.find(({ name }) => name === "get_part_stock").inputSchema.required, [
    "jobId",
    "sku",
  ]);

  const resources = await client.listResources();
  assert.deepEqual(
    resources.resources.map(({ uri }) => uri).sort(),
    ["serviceforge://catalog/parts", "serviceforge://session/dispatch-brief"],
  );
  const catalog = await client.readResource({ uri: "serviceforge://catalog/parts" });
  assert.match(catalog.contents[0].text, /"sku":"P-100"/);
  assert.match(catalog.contents[0].text, /"name":"Compressor clutch"/);

  const brief = await client.readResource({ uri: "serviceforge://session/dispatch-brief" });
  assert.ok(brief.contents[0].text.length < 2048);
  assert.doesNotMatch(brief.contents[0].text, /Private customer/);
  assert.match(brief.contents[0].text, /"assignedTechnician"/);

  const availability = await client.callTool({
    name: "get_technician_availability",
    arguments: { jobId: "1", skill: "HVAC" },
  });
  assert.deepEqual(
    availability.structuredContent.availableTechnicians.map(({ id }) => id),
    [1, 2],
  );
  assert.equal(availability.structuredContent.travelBufferMinutes, 45);

  const stock = await client.callTool({
    name: "get_part_stock",
    arguments: { jobId: "1", sku: "P-100" },
  });
  assert.equal(stock.structuredContent.availableQuantity, 1);
  assert.equal(backend.requests.some(({ method, url }) =>
    method === "GET" && url === "/api/jobs/1/parts/P-100/availability"), true);

  const unknownSku = await client.callTool({
    name: "get_part_stock",
    arguments: { jobId: "1", sku: "UNKNOWN" },
  });
  assert.equal(unknownSku.isError, true);
  assert.match(unknownSku.content[0].text, /Unknown SKU 'UNKNOWN'; known SKUs are P-100/);

  const unconfirmed = await client.callTool({
    name: "reserve_part_for_job",
    arguments: { jobId: "1", sku: "P-100", quantity: 1, confirmed: false, requestId: "proposal-test-1" },
  });
  assert.equal(unconfirmed.isError, true);
  assert.equal(backend.requests.some(({ method }) => method === "POST"), false);

  const invalidQuantity = await client.callTool({
    name: "reserve_part_for_job",
    arguments: { jobId: "1", sku: "P-100", quantity: 0, confirmed: true, requestId: "proposal-test-2" },
  });
  assert.equal(invalidQuantity.isError, true);
  assert.equal(backend.requests.some(({ method }) => method === "POST"), false);

  const reservation = await client.callTool({
    name: "reserve_part_for_job",
    arguments: { jobId: "1", sku: "P-100", quantity: 1, confirmed: true, requestId: "proposal-test-3" },
  });
  assert.equal(reservation.structuredContent.status, "ACTIVE");
  assert.equal(reservation.structuredContent.sku, "P-100");
  const stableReservationRequest = backend.requests
    .filter(({ method, url }) => method === "POST" && url === "/api/jobs/1/reservations/batch");
  assert.equal(stableReservationRequest.length, 1);
  const submittedBatch = JSON.parse(stableReservationRequest[0].body);
  assert.deepEqual(submittedBatch.lines, [{ partId: "P-100", quantity: 1, requestId: "proposal-test-3" }]);
  assert.equal(Object.hasOwn(submittedBatch, "userId"), false);

  const briefAfterReservation = await client.readResource({
    uri: "serviceforge://session/dispatch-brief",
  });
  assert.match(briefAfterReservation.contents[0].text, /"sku":"P-100","name":"Compressor clutch","quantity":1/);

  const stockAfterReservation = await client.callTool({
    name: "get_part_stock",
    arguments: { jobId: "1", sku: "P-100" },
  });
  assert.equal(stockAfterReservation.structuredContent.availableQuantity, 0);

  const shortage = await client.callTool({
    name: "reserve_part_for_job",
    arguments: { jobId: "1", sku: "P-100", quantity: 1, confirmed: true, requestId: "proposal-test-4" },
  });
  assert.equal(shortage.isError, true);
  assert.match(shortage.content[0].text, /Insufficient stock for P-100: requested 1, available 0/);

  const prompts = await client.listPrompts();
  assert.deepEqual(prompts.prompts.map(({ name }) => name), ["prep-job-dispatch"]);
  const prompt = await client.getPrompt({
    name: "prep-job-dispatch",
    arguments: { jobId: "1" },
  });
  assert.match(prompt.messages[0].content.text, /Only call reserve_part_for_job/);
  assert.match(prompt.messages[0].content.text, /serviceforge:\/\/session\/dispatch-brief/);
});

test("backend connection failures give a startup hint", async (t) => {
  const transport = new StdioClientTransport({
    command: process.execPath,
    args: [serverPath],
    env: { ...process.env, SERVICEFORGE_BASE_URL: "http://127.0.0.1:1" },
  });
  const client = new Client({ name: "serviceforge-offline-test", version: "1.0.0" });

  t.after(async () => {
    await client.close().catch(() => {});
  });

  await client.connect(transport);
  const response = await client.callTool({
    name: "get_part_stock",
    arguments: { jobId: "1", sku: "P-100" },
  });
  assert.equal(response.isError, true);
  assert.match(response.content[0].text, /ServiceForge at 127\.0\.0\.1:1 did not respond/);
  assert.match(response.content[0].text, /is mvn spring-boot:run up\?/);
});
