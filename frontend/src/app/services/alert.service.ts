import { Injectable, NgZone } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, Subject } from 'rxjs';
import { LowStockAlert } from '../models/inventory.models';

@Injectable({
  providedIn: 'root'
})
export class AlertService {
  private apiUrl = 'http://localhost:8080/api/alerts';
  
  // Subject to multicast real-time alerts to subscribed UI components
  private alertSubject = new Subject<LowStockAlert>();
  public alert$ = this.alertSubject.asObservable();

  private eventSource: EventSource | null = null;

  constructor(
    private http: HttpClient,
    private zone: NgZone
  ) { }

  getAllAlerts(all: boolean = false): Observable<LowStockAlert[]> {
    return this.http.get<LowStockAlert[]>(`${this.apiUrl}?all=${all}`);
  }

  resolveAlert(id: number): Observable<LowStockAlert> {
    return this.http.post<LowStockAlert>(`${this.apiUrl}/${id}/resolve`, {});
  }

  /**
   * Connects to the Server-Sent Events (SSE) stream for real-time notifications.
   * Runs the EventSource within the Angular NgZone to trigger UI change detection automatically.
   */
  connectToAlertStream(): void {
    if (this.eventSource) {
      this.eventSource.close();
    }

    this.eventSource = new EventSource(`${this.apiUrl}/stream`);

    this.eventSource.addEventListener('LOW_STOCK_ALERT', (event: MessageEvent) => {
      this.zone.run(() => {
        try {
          const alert: LowStockAlert = JSON.parse(event.data);
          this.alertSubject.next(alert);
        } catch (e) {
          console.error('Failed to parse SSE low-stock event data:', e);
        }
      });
    });

    this.eventSource.addEventListener('INIT', (event: MessageEvent) => {
      console.log('SSE connection initialized:', event.data);
    });

    this.eventSource.onerror = (error) => {
      console.error('SSE connection error, closing connection:', error);
      // Wait and attempt reconnection
      this.zone.runOutsideAngular(() => {
        setTimeout(() => {
          this.zone.run(() => this.connectToAlertStream());
        }, 5000);
      });
    };
  }

  disconnectFromAlertStream(): void {
    if (this.eventSource) {
      this.eventSource.close();
      this.eventSource = null;
    }
  }
}
