# LLD: TechnicianAvailabilityService

**Module:** TechnicianAvailabilityService  
**Complexity:** Medium (time interval logic, conflict detection)

---

## Responsibilities
- Calculate available time slots for technicians
- Detect job booking conflicts
- Enforce travel buffer (45 minutes)
- Validate time range constraints

---

## APIs

### getAvailableSlots(technicianId, startTime, endTime)
**Returns:** List<TimeSlot>  
**Throws:** IllegalArgumentException

**Logic:**
1. Validate time range (start < end)
2. Fetch technician's jobs in range
3. Calculate reserved intervals `[start, end + 45 minutes)`
4. Compute available slots (gaps between reserved intervals)
5. Return available slots

---

### hasConflict(technicianId, startTime, endTime)
**Returns:** boolean

**Logic:**
1. Fetch technician's jobs
2. For each job:
   - Check if `[start, end + 45 minutes)` overlaps `[newStart, newEnd)`
3. Return true if any overlap

---

## Data
- **Reads:** jobs (filtered by technician_id)
- **Writes:** None (read-only)

---

## Integrations
- JobRepository

---

## Internal Design
- **Travel Buffer:** 45 minutes (half-open interval)
- **Conflict Detection:** Interval overlap check
- **⚠️ Race Condition:** No pessimistic locking (phantom reads possible)
