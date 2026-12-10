# LLD: Technician Calendar Frontend (React)

**Module:** Technician Calendar Component  
**Stories:** M-002  
**Migration Type:** Frontend Rewrite

---

## Responsibilities

- Display technician list (dropdown)
- Display technician's jobs (calendar view)
- Book new job (form with validation)
- Show conflict errors

---

## Components

### TechnicianCalendar.tsx
**Props:** None  
**State:** `selectedTechnicianId`, `jobs`, `bookingForm`  
**Hooks:** `useTechnicians`, `useJobs`, `useBookJob`

### TechnicianSelector.tsx
**Props:** `technicians`, `selectedId`, `onChange`  
**State:** None (controlled component)

### JobCalendar.tsx
**Props:** `jobs`, `onDateClick`  
**State:** None (controlled component)

### BookJobForm.tsx
**Props:** `technicianId`, `onSubmit`, `onCancel`  
**State:** Form state (React Hook Form)  
**Validation:** customerName required, startTime < endTime

---

## State Management

**React Query:** API calls, caching, refetching  
**React Hook Form:** Form validation, error handling  
**Local State:** UI state (modals, dropdowns)

---

## APIs (via React Query)

- `useTechnicians()` → `GET /api/technicians`
- `useJobs(technicianId)` → `GET /api/technicians/{id}/jobs`
- `useBookJob()` → `POST /api/technicians/{id}/jobs`

---

## Migration Notes

- **Angular → React:** Rewrite as functional components with hooks
- **RxJS → React Query:** Replace observables with React Query
- **Angular Material → MUI:** Replace UI components
- **Reactive Forms → React Hook Form:** Replace form validation
- **Testing:** Use React Testing Library + Vitest
