import { ComponentFixture, TestBed } from '@angular/core/testing';
import { OperationStatusDialogComponent } from './operation-status-dialog.component';

describe('OperationStatusDialogComponent', () => {
  let fixture: ComponentFixture<OperationStatusDialogComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({imports: [OperationStatusDialogComponent]}).compileComponents();
    fixture = TestBed.createComponent(OperationStatusDialogComponent);
    fixture.componentInstance.currentStatus = 'EN_PREPARATION';
    fixture.componentInstance.options = [{value: 'FACTUREE', label: 'Facturée'}, {value: 'LIVREE', label: 'Livrée'}];
    fixture.detectChanges();
  });

  afterEach(() => fixture.destroy());

  it('only proposes the allowed target statuses and submits the selected one', () => {
    const options = fixture.nativeElement.querySelectorAll('option');
    expect(Array.from(options).map((option: any) => option.value)).toEqual(['FACTUREE', 'LIVREE']);
    spyOn(fixture.componentInstance.submitted, 'emit');
    fixture.componentInstance.selectedStatus = 'LIVREE';
    fixture.componentInstance.submit();
    expect(fixture.componentInstance.submitted.emit).toHaveBeenCalledWith('LIVREE');
  });

  it('blocks submission and closing while saving', () => {
    spyOn(fixture.componentInstance.submitted, 'emit');
    spyOn(fixture.componentInstance.closed, 'emit');
    fixture.componentInstance.saving = true;
    fixture.componentInstance.submit();
    fixture.componentInstance.close();
    expect(fixture.componentInstance.submitted.emit).not.toHaveBeenCalled();
    expect(fixture.componentInstance.closed.emit).not.toHaveBeenCalled();
  });
});
