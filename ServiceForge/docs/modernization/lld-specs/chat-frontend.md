# LLD: Chat Interface Frontend (React)

**Module:** Chat Component  
**Stories:** M-005  
**Migration Type:** Frontend Rewrite

---

## Responsibilities

- Display message history
- Send user message
- Display assistant response
- Display pending proposal (with confirm/cancel buttons)
- Manage chat state (Zustand)

---

## Components

### Chat.tsx
**Props:** None  
**State:** Zustand store (`chatStore`)  
**Hooks:** `useChatTurn`, `useConfirmProposal`, `useCancelProposal`

### MessageList.tsx
**Props:** `messages`  
**State:** None (controlled component)

### MessageBubble.tsx
**Props:** `message` (role, content)  
**State:** None (presentational component)

### ProposalCard.tsx
**Props:** `proposal`, `onConfirm`, `onCancel`  
**State:** None (controlled component)

### ChatInput.tsx
**Props:** `onSend`, `disabled`  
**State:** `inputValue` (local state)

---

## State Management (Zustand)

```typescript
interface ChatStore {
  messages: Message[]
  pendingProposal: Proposal | null
  addMessage: (message: Message) => void
  setProposal: (proposal: Proposal | null) => void
  clearProposal: () => void
}
```

---

## APIs (via React Query)

- `useChatTurn(message, context)` → `POST /api/chat/turn`
- `useConfirmProposal(requestId)` → `POST /api/chat/proposals/confirm`
- `useCancelProposal(requestId)` → `POST /api/chat/proposals/cancel`

---

## Migration Notes

- **Angular → React:** Rewrite as functional components with hooks
- **RxJS → Zustand:** Replace observables with Zustand store
- **Angular Material → MUI:** Replace UI components (Card, Button, TextField)
- **Testing:** Use React Testing Library + Vitest
- **State Persistence:** Zustand store persists across remounts
