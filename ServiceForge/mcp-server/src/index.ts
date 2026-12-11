import { McpServer } from "@modelcontextprotocol/sdk/server/mcp.js";
import { StdioServerTransport } from "@modelcontextprotocol/sdk/server/stdio.js";
import { z } from "zod";

type Job = {
  id: number;
  technicianId: number | null;
  startTime: string;
  endTime: string;
  status: string;
  requiredSkill?: string;
};

type Technician = {
  id: number;
  name: string;
  skills?: string[];
};

type PartAvailability = {
  partId: string;
  name: string;
  onHandQuantity: number;
  availableQuantity: number;
};

type ReservationSummary = {
  jobId: number;
  partId: string;
  quantity: number;
  status: string;
};

type ApiErrorBody = { message?: string };

class ServiceForgeHttpError extends Error {
  constructor(
    readonly status: number,
    readonly body: ApiErrorBody,
  ) {
    super(body.message ?? `ServiceForge returned HTTP ${status}`);
  }
}

const configuredBaseUrl = process.env.SERVICEFORGE_BASE_URL ?? "http://localhost:8080";
const normalizedBaseUrl = configuredBaseUrl.replace(/\/+$/, "");
const apiBaseUrl = normalizedBaseUrl.endsWith("/api")
  ? normalizedBaseUrl
  : `${normalizedBaseUrl}/api`;
const displayHost = new URL(normalizedBaseUrl).host || "localhost:8080";
const requestTimeoutMs = 5_000;

async function serviceforge<T>(pathname: string, init?: RequestInit): Promise<T> {
  let response: Response;
  try {
    response = await fetch(`${apiBaseUrl}${pathname}`, {
      ...init,
      signal: AbortSignal.timeout(requestTimeoutMs),
    });
  } catch {
    throw new Error(
      `ServiceForge at ${displayHost} did not respond; is mvn spring-boot:run up?`,
    );
  }

  const responseText = await response.text();
  let body: unknown;
  try {
    body = responseText ? JSON.parse(responseText) : null;
  } catch {
    body = null;
  }

  if (!response.ok) {
    const errorBody: ApiErrorBody =
      typeof body === "object" &&
      body !== null &&
      "message" in body &&
      typeof body.message === "string"
        ? { message: body.message }
        : {};
    throw new ServiceForgeHttpError(response.status, errorBody);
  }
  return body as T;
}

function result(value: Record<string, unknown>) {
  return {
    content: [{ type: "text" as const, text: JSON.stringify(value) }],
    structuredContent: value,
  };
}

function toolError(error: unknown) {
  return {
    isError: true,
    content: [
      {
        type: "text" as const,
        text: error instanceof Error ? error.message : "Unexpected ServiceForge error.",
      },
    ],
  };
}

function isUnknownJob(error: unknown): error is ServiceForgeHttpError {
  return error instanceof ServiceForgeHttpError && error.status === 404;
}

async function getParts(): Promise<PartAvailability[]> {
  return serviceforge<PartAvailability[]>("/parts");
}

async function getJob(jobId: string): Promise<Job> {
  return serviceforge<Job>(`/jobs/${encodeURIComponent(jobId)}`);
}

const server = new McpServer({
  name: "serviceforge-dispatch",
  version: "1.0.0",
});

const availabilityOutput = z.object({
  jobId: z.string(),
  windowStart: z.string(),
  windowEnd: z.string(),
  travelBufferMinutes: z.number(),
  availableTechnicians: z.array(
    z.object({
      id: z.number(),
      name: z.string(),
      skills: z.array(z.string()).optional(),
    }),
  ),
});

server.registerTool(
  "get_technician_availability",
  {
    title: "Check technician availability for a job",
    description:
      "Use when a dispatcher asks whether a technician, or any technician with a stated skill, can take an existing job. Provide the numeric jobId from the dispatch brief and optionally a technicianId or skill. ServiceForge applies its 45-minute travel-buffer rule; this tool does not book or change a job.",
    inputSchema: {
      jobId: z.string().regex(/^[1-9]\d*$/, "Use a numeric ServiceForge job ID."),
      technicianId: z.number().int().positive().optional(),
      skill: z.string().trim().min(1).optional(),
    },
    outputSchema: availabilityOutput,
    annotations: { readOnlyHint: true, destructiveHint: false },
  },
  async ({ jobId, technicianId, skill }) => {
    try {
      const job = await getJob(jobId);
      const query = new URLSearchParams({
        startTime: job.startTime,
        endTime: job.endTime,
      });
      const [available, technicians] = await Promise.all([
        serviceforge<Technician[]>(`/technicians/availability?${query}`),
        serviceforge<Technician[]>("/technicians"),
      ]);
      const availableIds = new Set(available.map((technician) => technician.id));
      let candidates = technicians.filter((technician) => availableIds.has(technician.id));

      if (technicianId !== undefined) {
        candidates = candidates.filter((technician) => technician.id === technicianId);
      }
      if (skill) {
        if (technicians.some((technician) => !Array.isArray(technician.skills))) {
          throw new Error(
            "ServiceForge technician records do not include skills, so skill matching is unavailable. Check a technicianId or add skill data to the backend.",
          );
        }
        const normalizedSkill = skill.toLocaleLowerCase();
        candidates = candidates.filter((technician) =>
          technician.skills?.some((candidateSkill) =>
            candidateSkill.toLocaleLowerCase() === normalizedSkill,
          ),
        );
      }

      return result({
        jobId,
        windowStart: job.startTime,
        windowEnd: job.endTime,
        travelBufferMinutes: 45,
        availableTechnicians: candidates.map(({ id, name, skills }) => ({
          id,
          name,
          ...(skills ? { skills } : {}),
        })),
      });
    } catch (error) {
      if (isUnknownJob(error)) {
        return toolError(
          new Error(
            `Unknown job '${jobId}'; use serviceforge://session/dispatch-brief to find a valid job ID.`,
          ),
        );
      }
      return toolError(error);
    }
  },
);

server.registerTool(
  "get_part_stock",
  {
    title: "Check live stock for a part",
    description:
      "Use for an existing scheduled job when the dispatcher asks whether a part can be committed or how many remain after reservations. Input is a job ID and SKU, not a free-text part name; resolve a name first using serviceforge://catalog/parts. Read-only and returns live on-hand and available quantities.",
    inputSchema: {
      jobId: z.string().regex(/^[1-9]\d*$/, "Use a numeric ServiceForge job ID."),
      sku: z.string().trim().min(1).describe("Exact ServiceForge part SKU."),
    },
    outputSchema: z.object({
      jobId: z.string(),
      sku: z.string(),
      name: z.string(),
      quantityOnHand: z.number().int(),
      availableQuantity: z.number().int(),
    }),
    annotations: { readOnlyHint: true, destructiveHint: false },
  },
  async ({ jobId, sku }) => {
    try {
      let part: PartAvailability;
      try {
        part = await serviceforge<PartAvailability>(
          `/jobs/${encodeURIComponent(jobId)}/parts/${encodeURIComponent(sku)}/availability`,
        );
      } catch (error) {
        if (!(error instanceof ServiceForgeHttpError) || error.status !== 404) {
          throw error;
        }
        if (error.message.toLocaleLowerCase().includes("job")) {
          throw new Error(
            `Unknown job '${jobId}'; use serviceforge://session/dispatch-brief to find a valid job ID.`,
          );
        }
        const parts = await getParts();
        const knownSkus = parts.map(({ partId }) => partId);
        throw new Error(
          `Unknown SKU '${sku}'; known SKUs are ${knownSkus.join(", ") || "none"}.`,
        );
      }
      return result({
        jobId,
        sku: part.partId,
        name: part.name,
        quantityOnHand: part.onHandQuantity,
        availableQuantity: part.availableQuantity,
      });
    } catch (error) {
      return toolError(error);
    }
  },
);

server.registerTool(
  "reserve_part_for_job",
  {
    title: "Reserve a part after dispatcher confirmation",
    description:
      "Use only after the human dispatcher explicitly confirms reserving the stated quantity of the exact SKU for the exact job. Requires confirmed=true as an additional guard. This is the only tool that changes ServiceForge state.",
    inputSchema: {
      jobId: z.string().regex(/^[1-9]\d*$/, "Use a numeric ServiceForge job ID."),
      sku: z.string().trim().min(1),
      quantity: z.number().int().min(1),
      confirmed: z.literal(true).describe("Set true only after explicit human confirmation."),
      requestId: z.string().trim().min(1).describe("Stable proposal request ID supplied by the chat backend."),
    },
    outputSchema: z.object({
      jobId: z.string(),
      sku: z.string(),
      quantity: z.number().int(),
      status: z.string(),
    }),
    annotations: { readOnlyHint: false, destructiveHint: true },
  },
  async ({ jobId, sku, quantity, requestId }) => {
    try {
      const batch = await serviceforge<{
        lines: Array<{
          partId: string;
          requestedQuantity: number;
          availableQuantity: number;
          shortageQuantity: number;
          outcome: string;
          reservationId: string | null;
        }>;
      }>(`/jobs/${encodeURIComponent(jobId)}/reservations/batch`, {
        method: "POST",
        headers: { "content-type": "application/json" },
        body: JSON.stringify({ lines: [{ partId: sku, quantity, requestId }] }),
      });
      const line = batch.lines[0];
      if (line.outcome !== "RESERVED") {
        throw new Error(
          `Insufficient stock for ${sku}: requested ${line.requestedQuantity}, available ${line.availableQuantity}.`,
        );
      }
      return result({
        jobId,
        sku: line.partId,
        quantity: line.requestedQuantity,
        status: "ACTIVE",
      });
    } catch (error) {
      if (error instanceof ServiceForgeHttpError) {
        if (error.status === 404) {
          const message = error.message.toLocaleLowerCase();
          if (message.includes("part")) {
            const parts = await getParts();
            return toolError(
              new Error(
                `Unknown SKU '${sku}'; known SKUs are ${parts.map(({ partId }) => partId).join(", ") || "none"}.`,
              ),
            );
          }
          throw new Error(
            `Unknown job '${jobId}'; use serviceforge://session/dispatch-brief to find a valid job ID.`,
          );
        }
        if (error.status === 409) {
          const stockError = error.message.match(
            /requested\s+(\d+),\s*available\s+(\d+)/i,
          );
          if (stockError) {
            throw new Error(
              `Insufficient stock for ${sku}: requested ${stockError[1]}, available ${stockError[2]}.`,
            );
          }
          throw new Error(`ServiceForge rejected the reservation: ${error.message}`);
        }
        if (error.status === 400) {
          throw new Error(`Invalid reservation request: ${error.message}`);
        }
      }
      return toolError(error);
    }
  },
);

server.registerResource(
  "parts-catalog",
  "serviceforge://catalog/parts",
  {
    title: "ServiceForge parts catalog",
    description: "Current part SKUs, names, on-hand quantities, and available quantities.",
    mimeType: "application/json",
  },
  async (uri) => {
    const parts = await getParts();
    const catalog = parts.map((part) => ({
      sku: part.partId,
      name: part.name,
      quantityOnHand: part.onHandQuantity,
      availableQuantity: part.availableQuantity,
    }));
    return {
      contents: [
        { uri: uri.href, mimeType: "application/json", text: JSON.stringify(catalog) },
      ],
    };
  },
);

function localDateTime(date: Date): string {
  const twoDigits = (value: number) => String(value).padStart(2, "0");
  return `${date.getFullYear()}-${twoDigits(date.getMonth() + 1)}-${twoDigits(date.getDate())}T${twoDigits(date.getHours())}:${twoDigits(date.getMinutes())}:${twoDigits(date.getSeconds())}`;
}

server.registerResource(
  "dispatch-brief",
  "serviceforge://session/dispatch-brief",
  {
    title: "This afternoon's dispatch brief",
    description: "A compact view of scheduled afternoon jobs, assigned technicians, and active reservations.",
    mimeType: "application/json",
  },
  async (uri) => {
    const now = new Date();
    const afternoonStart = new Date(now);
    afternoonStart.setHours(12, 0, 0, 0);
    const afternoonEnd = new Date(now);
    afternoonEnd.setHours(17, 0, 0, 0);

    const [jobs, technicians, parts] = await Promise.all([
      serviceforge<Job[]>("/jobs"),
      serviceforge<Technician[]>("/technicians"),
      getParts(),
    ]);
    const technicianNames = new Map(technicians.map(({ id, name }) => [id, name]));
    const partNames = new Map(parts.map(({ partId, name }) => [partId, name]));
    const afternoonJobs = jobs.filter((job) => {
      const start = new Date(job.startTime);
      const end = new Date(job.endTime);
      return (
        job.status === "SCHEDULED" &&
        start < afternoonEnd &&
        end > afternoonStart
      );
    });

    const briefJobs = await Promise.all(
      afternoonJobs.map(async (job) => {
        const reservations = await serviceforge<ReservationSummary[]>(
          `/jobs/${encodeURIComponent(String(job.id))}/reservations`,
        );
        return {
          jobId: String(job.id),
          windowStart: job.startTime,
          windowEnd: job.endTime,
          assignedTechnician:
            job.technicianId === null
              ? null
              : {
                  id: job.technicianId,
                  name: technicianNames.get(job.technicianId) ?? "Unknown technician",
                },
          activeReservations: reservations
            .filter((reservation) => reservation.status === "ACTIVE")
            .map((reservation) => ({
              sku: reservation.partId,
              name: partNames.get(reservation.partId) ?? "Unknown part",
              quantity: reservation.quantity,
            })),
        };
      }),
    );

    const brief = {
      date: localDateTime(now).slice(0, 10),
      window: "12:00-17:00 local time",
      jobs: briefJobs,
      truncated: false,
    };
    while (JSON.stringify(brief).length > 2048 && brief.jobs.length > 0) {
      brief.jobs.pop();
      brief.truncated = true;
    }
    if (JSON.stringify(brief).length > 2048) {
      throw new Error("Dispatch brief could not be kept under the 2 KB resource limit.");
    }

    return {
      contents: [
        { uri: uri.href, mimeType: "application/json", text: JSON.stringify(brief) },
      ],
    };
  },
);

server.registerPrompt(
  "prep-job-dispatch",
  {
    title: "Prepare a job dispatch",
    description:
      "Review the dispatch brief, check technician availability and relevant part stock, and wait for confirmation before reserving.",
    argsSchema: {
      jobId: z.string().trim().min(1).describe("ServiceForge job ID from the dispatch brief."),
    },
  },
  ({ jobId }) => ({
    description: `Prepare dispatch recommendations for job ${jobId}.`,
    messages: [
      {
        role: "user",
        content: {
          type: "text",
          text: [
            `Prepare dispatch for ServiceForge job ${jobId}.`,
            "1. Read serviceforge://session/dispatch-brief. If the host did not attach it or the job is absent, say so and ask the dispatcher for the correct job details; do not invent a job window.",
            "2. Use the job's required skill, if the backend provides one, to check matching technicians with get_technician_availability. Otherwise check availability for the job window and clearly state that skill matching cannot be verified. ServiceForge's 45-minute travel buffer is authoritative.",
            "3. If the job requires HVAC work, use the parts catalog resource to look for a compressor clutch or filter; do not hardcode a SKU or assume the part exists.",
            "4. Call get_part_stock with this job ID and each exact SKU before describing stock or offering a reservation.",
            "5. Only call reserve_part_for_job after the human explicitly confirms the exact job, SKU, and quantity. Stock checks are read-only; reservations are not.",
          ].join("\n"),
        },
      },
    ],
  }),
);

const transport = new StdioServerTransport();
await server.connect(transport);
