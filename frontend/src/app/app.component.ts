import { Component, OnInit, OnDestroy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { FinishedGood, SalesOrder, LowStockAlert, OrderRequest, OrderItemRequest } from './models/inventory.models';
import { InventoryService } from './services/inventory.service';
import { SalesService } from './services/sales.service';
import { AlertService } from './services/alert.service';

interface CartItem {
  finishedGood: FinishedGood;
  quantity: number;
}

interface ToastNotification {
  id: number;
  alert: LowStockAlert;
  type: 'low_stock' | 'info';
}

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './app.component.html',
  styleUrl: './app.component.css'
})
export class AppComponent implements OnInit, OnDestroy {
  title = 'Finished Goods Inventory System';
  
  // Navigation
  activeTab: 'dashboard' | 'inventory' | 'sales-log' | 'history' | 'alerts' = 'dashboard';
  
  // Inventory State
  finishedGoods: FinishedGood[] = [];
  searchQuery: string = '';
  newFinishedGood: FinishedGood = {
    sku: '',
    name: '',
    description: '',
    stockQuantity: 10,
    lowStockThreshold: 3,
    price: 9.99
  };
  selectedForRestock: FinishedGood | null = null;
  restockQuantity: number = 10;
  showAddProductModal: boolean = false;
  
  // Sales State
  salesOrders: SalesOrder[] = [];
  customerName: string = '';
  cart: CartItem[] = [];
  selectedProductForCart: FinishedGood | null = null;
  cartProductQuantity: number = 1;
  checkoutError: string | null = null;
  checkoutSuccess: boolean = false;

  // Alerts State
  alerts: LowStockAlert[] = [];
  showAllAlerts: boolean = false;
  
  // Real-time Toast Notifications
  toasts: ToastNotification[] = [];
  private toastCounter = 0;

  // Dashboard Stats
  totalProductsCount = 0;
  lowStockCount = 0;
  totalRevenue = 0;
  totalSalesCount = 0;

  constructor(
    private inventoryService: InventoryService,
    private salesService: SalesService,
    private alertService: AlertService
  ) {}

  ngOnInit(): void {
    // Connect to Server-Sent Events stream for real-time low-stock alerts
    this.alertService.connectToAlertStream();

    // Subscribe to incoming real-time alerts
    this.alertService.alert$.subscribe((alert: LowStockAlert) => {
      this.addToast(alert);
      this.loadInventory();
      this.loadAlerts();
    });

    // Load initial data
    this.loadInventory();
    this.loadSalesOrders();
    this.loadAlerts();
  }

  ngOnDestroy(): void {
    this.alertService.disconnectFromAlertStream();
  }

  // --- DATA LOADING ---

  loadInventory(): void {
    this.inventoryService.getAllFinishedGoods().subscribe({
      next: (goods) => {
        this.finishedGoods = goods;
        this.calculateStats();
      },
      error: (err) => console.error('Error loading finished goods:', err)
    });
  }

  loadSalesOrders(): void {
    this.salesService.getAllSalesOrders().subscribe({
      next: (orders) => {
        this.salesOrders = orders;
        this.calculateStats();
      },
      error: (err) => console.error('Error loading sales orders:', err)
    });
  }

  loadAlerts(): void {
    this.alertService.getAllAlerts(this.showAllAlerts).subscribe({
      next: (alertsList) => {
        this.alerts = alertsList;
        this.calculateStats();
      },
      error: (err) => console.error('Error loading alerts:', err)
    });
  }

  calculateStats(): void {
    this.totalProductsCount = this.finishedGoods.length;
    this.lowStockCount = this.finishedGoods.filter(
      fg => fg.stockQuantity <= fg.lowStockThreshold
    ).length;
    this.totalSalesCount = this.salesOrders.length;
    this.totalRevenue = this.salesOrders.reduce((sum, order) => sum + order.totalAmount, 0);
  }

  toggleAlertFilter(): void {
    this.showAllAlerts = !this.showAllAlerts;
    this.loadAlerts();
  }

  // --- INVENTORY ACTIONS ---

  openAddProductModal(): void {
    this.newFinishedGood = {
      sku: '',
      name: '',
      description: '',
      stockQuantity: 10,
      lowStockThreshold: 3,
      price: 9.99
    };
    this.showAddProductModal = true;
  }

  closeAddProductModal(): void {
    this.showAddProductModal = false;
  }

  createFinishedGood(): void {
    if (!this.newFinishedGood.sku || !this.newFinishedGood.name || this.newFinishedGood.price <= 0) {
      alert('Please fill in all mandatory fields with valid values.');
      return;
    }

    this.inventoryService.createFinishedGood(this.newFinishedGood).subscribe({
      next: () => {
        this.loadInventory();
        this.closeAddProductModal();
      },
      error: (err) => {
        console.error('Error creating finished good:', err);
        alert(err.error?.message || 'Failed to create product. SKU might already exist.');
      }
    });
  }

  openRestockModal(fg: FinishedGood): void {
    this.selectedForRestock = fg;
    this.restockQuantity = 10;
  }

  closeRestockModal(): void {
    this.selectedForRestock = null;
  }

  restockProduct(): void {
    if (!this.selectedForRestock || this.restockQuantity <= 0) return;

    this.inventoryService.restockFinishedGood(this.selectedForRestock.id!, this.restockQuantity).subscribe({
      next: () => {
        this.loadInventory();
        this.loadAlerts();
        this.closeRestockModal();
      },
      error: (err) => console.error('Error restocking product:', err)
    });
  }

  deleteProduct(id: number): void {
    if (confirm('Are you sure you want to delete this finished good item?')) {
      this.inventoryService.deleteFinishedGood(id).subscribe({
        next: () => {
          this.loadInventory();
          this.loadAlerts();
        },
        error: (err) => {
          console.error('Error deleting product:', err);
          alert(err.error?.message || 'Failed to delete product.');
        }
      });
    }
  }

  getFilteredGoods(): FinishedGood[] {
    if (!this.searchQuery) return this.finishedGoods;
    const query = this.searchQuery.toLowerCase();
    return this.finishedGoods.filter(
      fg => fg.sku.toLowerCase().includes(query) || fg.name.toLowerCase().includes(query)
    );
  }

  // --- CHECKOUT / SALES ACTIONS ---

  addToCart(): void {
    if (!this.selectedProductForCart || this.cartProductQuantity <= 0) return;

    // Check if quantity exceeds available stock
    if (this.cartProductQuantity > this.selectedProductForCart.stockQuantity) {
      alert(`Cannot add to cart. Only ${this.selectedProductForCart.stockQuantity} units available.`);
      return;
    }

    // Check if item already exists in cart
    const existingIndex = this.cart.findIndex(
      item => item.finishedGood.id === this.selectedProductForCart!.id
    );

    if (existingIndex > -1) {
      const newQty = this.cart[existingIndex].quantity + this.cartProductQuantity;
      if (newQty > this.selectedProductForCart.stockQuantity) {
        alert(`Cannot add more. Total in cart would exceed available stock (${this.selectedProductForCart.stockQuantity} units).`);
        return;
      }
      this.cart[existingIndex].quantity = newQty;
    } else {
      this.cart.push({
        finishedGood: this.selectedProductForCart,
        quantity: this.cartProductQuantity
      });
    }

    // Reset select fields
    this.selectedProductForCart = null;
    this.cartProductQuantity = 1;
  }

  removeFromCart(index: number): void {
    this.cart.splice(index, 1);
  }

  getCartTotal(): number {
    return this.cart.reduce((sum, item) => sum + (item.finishedGood.price * item.quantity), 0);
  }

  submitSalesOrder(): void {
    if (!this.customerName.trim()) {
      this.checkoutError = 'Customer Name is required.';
      return;
    }
    if (this.cart.length === 0) {
      this.checkoutError = 'Your cart is empty.';
      return;
    }

    this.checkoutError = null;
    this.checkoutSuccess = false;

    const itemsRequest: OrderItemRequest[] = this.cart.map(item => ({
      finishedGoodId: item.finishedGood.id!,
      quantity: item.quantity
    }));

    const orderRequest: OrderRequest = {
      customerName: this.customerName,
      items: itemsRequest
    };

    this.salesService.createSalesOrder(orderRequest).subscribe({
      next: (order) => {
        this.checkoutSuccess = true;
        this.cart = [];
        this.customerName = '';
        this.loadInventory();
        this.loadSalesOrders();
        this.loadAlerts();
        
        // Auto dismiss success flag
        setTimeout(() => this.checkoutSuccess = false, 5000);
      },
      error: (err) => {
        console.error('Checkout error:', err);
        this.checkoutError = err.error?.message || 'An error occurred during checkout. Please try again.';
      }
    });
  }

  // --- ALERTS ACTIONS ---

  resolveAlert(alertId: number): void {
    this.alertService.resolveAlert(alertId).subscribe({
      next: () => {
        this.loadAlerts();
      },
      error: (err) => console.error('Error resolving alert:', err)
    });
  }

  // --- TOAST NOTIFICATIONS ---

  private addToast(alert: LowStockAlert): void {
    const id = this.toastCounter++;
    const toast: ToastNotification = {
      id,
      alert,
      type: 'low_stock'
    };
    this.toasts.push(toast);

    // Auto-remove toast after 7 seconds
    setTimeout(() => this.removeToast(id), 7000);
  }

  removeToast(id: number): void {
    this.toasts = this.toasts.filter(t => t.id !== id);
  }
}
