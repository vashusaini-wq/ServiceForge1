import { Component } from '@angular/core';
import { ChatContextMessage, ChatTurnResponse, ReservationProposal } from '../models/chat.model';
import { ChatService } from '../services/chat.service';

interface ChatMessage {
  role: 'user' | 'assistant';
  text: string;
  result?: Record<string, unknown>;
  proposal?: ReservationProposal;
}

@Component({
  selector: 'app-chat',
  templateUrl: './chat.component.html',
  styleUrls: ['./chat.component.css']
})
export class ChatComponent {
  message = '';
  messages: ChatMessage[] = [];
  busy = false;
  error = '';

  constructor(private chatService: ChatService) {}

  send(): void {
    const text = this.message.trim();
    if (!text || this.busy) return;
    this.message = '';
    this.error = '';
    this.messages.push({ role: 'user', text });
    this.busy = true;
    const context: ChatContextMessage[] = this.messages
      .slice(0, -1)
      .slice(-20)
      .map(({ role, text, result }) => ({
        role,
        content: text + (result ? `\nResult: ${JSON.stringify(result)}` : '')
      }));
    this.chatService.turn({ message: text, context }).subscribe({
      next: response => this.addResponse(response),
      error: () => {
        this.error = 'Could not reach the ServiceForge chat service.';
        this.busy = false;
      }
    });
  }

  private addResponse(response: ChatTurnResponse): void {
    this.messages.push({
      role: 'assistant',
      text: response.message,
      result: response.result ?? undefined,
      proposal: response.proposal ?? undefined
    });
    this.busy = false;
  }

  confirm(proposal: ReservationProposal): void {
    if (this.busy) return;
    this.busy = true;
    this.chatService.confirm(proposal.requestId).subscribe({
      next: response => this.addResponse(response),
      error: () => {
        this.error = 'Could not confirm the proposal.';
        this.busy = false;
      }
    });
  }

  cancel(proposal: ReservationProposal): void {
    if (this.busy) return;
    this.busy = true;
    this.chatService.cancel(proposal.requestId).subscribe({
      next: response => this.addResponse(response),
      error: () => {
        this.error = 'Could not cancel the proposal.';
        this.busy = false;
      }
    });
  }

  expiresSoon(proposal: ReservationProposal): boolean {
    return new Date(proposal.expiresAt).getTime() <= Date.now();
  }
}
