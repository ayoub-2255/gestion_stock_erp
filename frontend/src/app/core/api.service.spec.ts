import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ApiService } from './api.service';

describe('ApiService', () => {
  let service: ApiService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [ApiService, provideHttpClient(), provideHttpClientTesting()]
    });
    service = TestBed.inject(ApiService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('sends product filters as query parameters', () => {
    service.products({ search: 'tube', categoryId: 2, lowStock: true }).subscribe();

    const request = http.expectOne(req =>
      req.url === '/api/v1/catalog/products' &&
      req.params.get('search') === 'tube' &&
      req.params.get('categoryId') === '2' &&
      req.params.get('lowStock') === 'true'
    );
    expect(request.request.method).toBe('GET');
    request.flush([]);
  });

  it('uses CRUD endpoints for operations and partners', () => {
    service.addSale({ client: 'Client Exemple', total: 100 }).subscribe();
    const sale = http.expectOne('/api/v1/sales');
    expect(sale.request.method).toBe('POST');
    sale.flush({});

    service.addClient({ nomSociete: 'Client Exemple' }).subscribe();
    const client = http.expectOne('/api/v1/partners/clients');
    expect(client.request.method).toBe('POST');
    client.flush({});

    service.addWarehouse({ nom: 'Depot Exemple' }).subscribe();
    const warehouse = http.expectOne('/api/v1/inventory/warehouses');
    expect(warehouse.request.method).toBe('POST');
    warehouse.flush({});
  });

  it('sends server pagination and product-specific filters', () => {
    service.pagedList('products',{page:2,size:50,search:'tube',categoryId:3,lowStock:true}).subscribe();
    const request=http.expectOne(req=>req.url==='/api/v1/pages/products'&&req.params.get('page')==='2'&&req.params.get('size')==='50'&&req.params.get('categoryId')==='3'&&req.params.get('lowStock')==='true');
    expect(request.request.method).toBe('GET');request.flush({content:[],page:2,size:50,totalElements:0,totalPages:0});
  });

  it('sends personalized report filters and observes the filename header', () => {
    service.downloadReport('sales','pdf',{dateFrom:'2026-07-01',dateTo:'2026-07-31',partner:'Bati Nord',status:'FACTUREE',title:'Ventes juillet'}).subscribe(response=>expect(response.headers.get('content-disposition')).toContain('ventes-juillet.pdf'));
    const request=http.expectOne(req=>req.url==='/api/v1/reports/sales.pdf'&&req.params.get('dateFrom')==='2026-07-01'&&req.params.get('partner')==='Bati Nord'&&req.params.get('status')==='FACTUREE');
    expect(request.request.method).toBe('GET');request.flush(new Blob(),{headers:{'Content-Disposition':'attachment; filename="ventes-juillet.pdf"'}});
  });

  it('uses dedicated PATCH endpoints for status progressions', () => {
    const calls: Array<[() => void, string]> = [
      [() => service.updateSaleStatus(1, 'LIVREE').subscribe(), '/api/v1/sales/1/status'],
      [() => service.updatePurchaseStatus(2, 'RECEPTIONNEE').subscribe(), '/api/v1/purchases/2/status'],
      [() => service.updatePaymentStatus(3, 'VALIDE').subscribe(), '/api/v1/finance/payments/3/status'],
      [() => service.updateShipmentStatus(4, 'EN_TRANSIT').subscribe(), '/api/v1/import-export/shipments/4/status']
    ];
    for (const [call, url] of calls) {
      call();
      const request = http.expectOne(url);
      expect(request.request.method).toBe('PATCH');
      expect(request.request.body.statut).toBeTruthy();
      request.flush({});
    }
  });
});
