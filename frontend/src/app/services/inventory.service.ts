import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { FinishedGood } from '../models/inventory.models';

@Injectable({
  providedIn: 'root'
})
export class InventoryService {
  private apiUrl = 'http://localhost:8080/api/inventory';

  constructor(private http: HttpClient) { }

  getAllFinishedGoods(): Observable<FinishedGood[]> {
    return this.http.get<FinishedGood[]>(this.apiUrl);
  }

  getFinishedGoodById(id: number): Observable<FinishedGood> {
    return this.http.get<FinishedGood>(`${this.apiUrl}/${id}`);
  }

  createFinishedGood(fg: FinishedGood): Observable<FinishedGood> {
    return this.http.post<FinishedGood>(this.apiUrl, fg);
  }

  restockFinishedGood(id: number, quantity: number): Observable<FinishedGood> {
    return this.http.post<FinishedGood>(`${this.apiUrl}/${id}/restock?quantity=${quantity}`, {});
  }

  deleteFinishedGood(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`);
  }
}
