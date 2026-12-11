from math import ceil

SYSTEM_CHARS = 900
KB_CHARS = 5_000
TICKET_CHARS = 300
CHARS_PER_TOKEN = 4
STEPS = 6
OUTPUT_TOKENS_PER_STEP = 150
SUMMARY_TOKENS = 150
TICKETS_PER_DAY = 8_000
INPUT_RATE_PER_MILLION = 3
OUTPUT_RATE_PER_MILLION = 15

base_tokens = ceil((SYSTEM_CHARS + KB_CHARS + TICKET_CHARS) / CHARS_PER_TOKEN)
naive_steps = [base_tokens + OUTPUT_TOKENS_PER_STEP * step for step in range(STEPS)]
optimized_steps = [
    base_tokens if step == 0
    else base_tokens + OUTPUT_TOKENS_PER_STEP if step == 1
    else base_tokens + SUMMARY_TOKENS
    for step in range(STEPS)
]


def report(name, input_steps):
    input_per_ticket = sum(input_steps)
    output_per_ticket = STEPS * OUTPUT_TOKENS_PER_STEP
    daily_input = input_per_ticket * TICKETS_PER_DAY
    daily_output = output_per_ticket * TICKETS_PER_DAY
    cost = daily_input / 1_000_000 * INPUT_RATE_PER_MILLION
    cost += daily_output / 1_000_000 * OUTPUT_RATE_PER_MILLION
    print(f"{name} per-step input tokens: {input_steps}")
    print(f"{name} input tokens/ticket: {input_per_ticket:,}")
    print(f"{name} daily input/output tokens: {daily_input:,} / {daily_output:,}")
    print(f"{name} estimated daily cost: ${cost:,.2f}")


print(f"Base characters: {SYSTEM_CHARS + KB_CHARS + TICKET_CHARS:,}")
print(f"Base input tokens/step: {base_tokens:,}")
report("Naive", naive_steps)
report("Summarized", optimized_steps)
