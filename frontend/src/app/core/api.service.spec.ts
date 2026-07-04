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
});
