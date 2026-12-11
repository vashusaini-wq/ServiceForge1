import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { ChatTurnRequest, ChatTurnResponse } from '../models/chat.model';

@Injectable({ providedIn: 'root' })
export class ChatService {
  private readonly baseUrl = `${environment.apiBaseUrl}/chat`;

  constructor(private http: HttpClient) {}

  turn(request: ChatTurnRequest): Observable<ChatTurnResponse> {
    return this.http.post<ChatTurnResponse>(`${this.baseUrl}/turn`, request);
  }

  confirm(requestId: string): Observable<ChatTurnResponse> {
    return this.http.post<ChatTurnResponse>(`${this.baseUrl}/proposals/confirm`, { requestId });
  }

  cancel(requestId: string): Observable<ChatTurnResponse> {
    return this.http.post<ChatTurnResponse>(`${this.baseUrl}/proposals/cancel`, { requestId });
  }
}
