import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { SalesOrder, OrderRequest } from '../models/inventory.models';

@Injectable({
  providedIn: 'root'
})
export class SalesService {
  private apiUrl = 'http://localhost:8080/api/sales';

  constructor(private http: HttpClient) { }

  getAllSalesOrders(): Observable<SalesOrder[]> {
    return this.http.get<SalesOrder[]>(this.apiUrl);
  }

  createSalesOrder(orderRequest: OrderRequest): Observable<SalesOrder> {
    return this.http.post<SalesOrder>(this.apiUrl, orderRequest);
  }
}
