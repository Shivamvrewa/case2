export interface FinishedGood {
  id?: number;
  sku: string;
  name: string;
  description?: string;
  stockQuantity: number;
  lowStockThreshold: number;
  price: number;
}

export interface SalesOrderItem {
  id?: number;
  finishedGood: FinishedGood;
  quantity: number;
  pricePerUnit: number;
}

export interface SalesOrder {
  id?: number;
  customerName: string;
  orderDate: string;
  totalAmount: number;
  items: SalesOrderItem[];
}

export interface LowStockAlert {
  id?: number;
  finishedGood: FinishedGood;
  currentStock: number;
  threshold: number;
  alertTime: string;
  resolved: boolean;
}

export interface OrderItemRequest {
  finishedGoodId: number;
  quantity: number;
}

export interface OrderRequest {
  customerName: string;
  items: OrderItemRequest[];
}
