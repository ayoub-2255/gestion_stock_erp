import { TestBed } from '@angular/core/testing';
import { of, Subject } from 'rxjs';
import { ApiService, Order } from '../core/api.service';
import { SalesComponent } from './sales.component';

describe('SalesComponent status progression', () => {
  it('prevents duplicate requests and updates the row without resetting list state', async () => {
    const original: Order = {id: 1, numero: 'VTE-1', client: 'Client', statut: 'EN_PREPARATION', total: 100, date: '2026-07-15', stockApplied: false, lignes: []};
    const updated: Order = {...original, statut: 'LIVREE', stockApplied: true};
    const response = new Subject<Order>();
    const api = jasmine.createSpyObj<ApiService>('ApiService', ['sales', 'products', 'clients', 'updateSaleStatus', 'downloadDocument']);
    api.sales.and.returnValue(of([original]));
    api.products.and.returnValue(of([]));
    api.clients.and.returnValue(of([]));
    api.updateSaleStatus.and.returnValue(response);
    await TestBed.configureTestingModule({imports: [SalesComponent], providers: [{provide: ApiService, useValue: api}]}).compileComponents();
    const fixture = TestBed.createComponent(SalesComponent);
    fixture.detectChanges();
    fixture.componentInstance.search = 'VTE';
    fixture.componentInstance.page = 2;
    fixture.componentInstance.openProgress(original);

    fixture.componentInstance.progressSale('LIVREE');
    fixture.componentInstance.progressSale('LIVREE');
    expect(api.updateSaleStatus).toHaveBeenCalledTimes(1);
    response.next(updated);
    response.complete();

    expect(fixture.componentInstance.sales[0].statut).toBe('LIVREE');
    expect(fixture.componentInstance.search).toBe('VTE');
    expect(fixture.componentInstance.page).toBe(2);
    expect(fixture.componentInstance.nextStatuses(updated)).toEqual([]);
  });
});
