import { TestBed } from '@angular/core/testing';
import { AppComponent } from './app.component';
import { provideHttpClient } from '@angular/common/http';
import { InventoryService } from './services/inventory.service';
import { SalesService } from './services/sales.service';
import { AlertService } from './services/alert.service';
import { of } from 'rxjs';

describe('AppComponent', () => {
  let mockInventoryService: any;
  let mockSalesService: any;
  let mockAlertService: any;

  beforeEach(async () => {
    mockInventoryService = {
      getAllFinishedGoods: () => of([]),
      createFinishedGood: (fg: any) => of(fg),
      restockFinishedGood: (id: number, qty: number) => of({}),
      deleteFinishedGood: (id: number) => of({})
    };

    mockSalesService = {
      getAllSalesOrders: () => of([])
    };

    mockAlertService = {
      getAllAlerts: () => of([]),
      connectToAlertStream: () => {},
      disconnectFromAlertStream: () => {},
      alert$: of()
    };

    await TestBed.configureTestingModule({
      imports: [AppComponent],
      providers: [
        provideHttpClient(),
        { provide: InventoryService, useValue: mockInventoryService },
        { provide: SalesService, useValue: mockSalesService },
        { provide: AlertService, useValue: mockAlertService }
      ]
    }).compileComponents();
  });

  it('should create the app', () => {
    const fixture = TestBed.createComponent(AppComponent);
    const app = fixture.componentInstance;
    expect(app).toBeTruthy();
  });

  it(`should have the correct title`, () => {
    const fixture = TestBed.createComponent(AppComponent);
    const app = fixture.componentInstance;
    expect(app.title).toEqual('Finished Goods Inventory System');
  });

  it('should render brand name in header', () => {
    const fixture = TestBed.createComponent(AppComponent);
    fixture.detectChanges();
    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('.nav-brand h1')?.textContent).toContain('Stockflow');
  });
});
