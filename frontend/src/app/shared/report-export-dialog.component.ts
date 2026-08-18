import { CommonModule } from '@angular/common';
import { Component, EventEmitter, Input, OnInit, Output } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { merge } from 'rxjs';
import { ApiService, ReportFilters, ReportType } from '../core/api.service';
import { ErpModalComponent } from './erp-modal.component';
import { ErpMultiSelectComponent } from './erp-multi-select.component';

@Component({
  selector: 'app-report-export-dialog',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, ErpModalComponent,ErpMultiSelectComponent],
  template: `
    <app-erp-modal [title]="'Personnaliser l’export ' + moduleLabel" kicker="Rapports" size="md" (closeRequested)="close()">
      <form class="grid gap-4 md:grid-cols-2" [formGroup]="form" (ngSubmit)="download()">
        <div class="erp-alert-danger md:col-span-2" *ngIf="error">{{ error }}</div>
        <label><span class="erp-label">Format</span><select class="erp-select" formControlName="format"><option value="xlsx">Excel</option><option value="csv">CSV</option><option value="pdf">PDF</option></select></label>
        <label class="md:col-span-2"><span class="erp-label">Titre du document</span><input class="erp-input" maxlength="120" formControlName="title"></label>

        <ng-container>
          <label><span class="erp-label">Date de début</span><input class="erp-input" type="date" formControlName="dateFrom"></label>
          <label><span class="erp-label">Date de fin</span><input class="erp-input" type="date" formControlName="dateTo"></label>
        </ng-container>

        <label *ngIf="partners.length"><span class="erp-label">{{ partnerLabel }}</span><app-erp-multi-select [options]="partnerOptions" [selected]="form.controls.partner.value||[]" placeholder="Tous" (selectedChange)="setMulti('partner',$event)"></app-erp-multi-select></label>
        <label *ngIf="categories.length"><span class="erp-label">Catégorie</span><select class="erp-select" formControlName="categoryId"><option [ngValue]="null">Toutes</option><option *ngFor="let item of categories" [ngValue]="item.id">{{ item.nom }}</option></select></label>
        <label *ngIf="statuses.length"><span class="erp-label">Statut</span><app-erp-multi-select [options]="statuses" [selected]="form.controls.status.value||[]" placeholder="Tous les statuts" [searchable]="false" (selectedChange)="setMulti('status',$event)"></app-erp-multi-select></label>
        <label *ngIf="type === 'payments'"><span class="erp-label">Type</span><select class="erp-select" formControlName="paymentType"><option value="">Tous</option><option value="ENCAISSEMENT">Encaissement</option><option value="DECAISSEMENT">Décaissement</option></select></label>
        <label class="flex items-center gap-2 md:col-span-2" *ngIf="type === 'stock'"><input type="checkbox" formControlName="lowStock"> Uniquement les produits sous seuil</label>

        <p class="erp-alert-danger md:col-span-2" *ngIf="invalidPeriod">La date de début doit précéder la date de fin.</p>
        <div class="flex justify-end gap-2 md:col-span-2"><button type="button" class="erp-button" (click)="close()">Annuler</button><button class="erp-button-primary" [disabled]="form.invalid || invalidPeriod || loading">{{ loading ? 'Génération...' : 'Télécharger' }}</button></div>
      </form>
    </app-erp-modal>
  `
})
export class ReportExportDialogComponent implements OnInit {
  @Input({ required: true }) type: ReportType = 'stock';
  @Input() partners: string[] = [];
  @Input() categories: Array<{ id: number; nom: string }> = [];
  @Input() statuses: Array<{ value: string; label: string }> = [];
  @Input() partnerLabel = 'Partenaire';
  @Output() closed = new EventEmitter<void>();

  loading = false;
  error = '';
  form = this.fb.group({
    format: ['xlsx' as 'csv' | 'xlsx' | 'pdf', Validators.required], title: ['', [Validators.required, Validators.maxLength(120)]],
    dateFrom: [''], dateTo: [''], partner: [[] as string[]], categoryId: [null as number | null], status: [[] as string[]], paymentType: [''], lowStock: [false]
  });

  constructor(private fb: FormBuilder, private api: ApiService) {}

  ngOnInit() {
    const today = new Date();
    const start = new Date(today.getFullYear(), today.getMonth(), 1);
    this.form.patchValue({
      title: this.autoTitle(),
      dateFrom: this.type === 'stock' ? '' : this.iso(start),
      dateTo: this.type === 'stock' ? '' : this.iso(today)
    });
    this.form.controls.title.setValue(this.autoTitle(),{emitEvent:false});
    merge(this.form.controls.partner.valueChanges,this.form.controls.categoryId.valueChanges,this.form.controls.dateFrom.valueChanges,this.form.controls.dateTo.valueChanges)
      .subscribe(()=>{if(!this.form.controls.title.dirty)this.form.controls.title.setValue(this.autoTitle(),{emitEvent:false});});
  }

  get invalidPeriod() { const v=this.form.getRawValue(); return !!v.dateFrom && !!v.dateTo && v.dateFrom > v.dateTo; }
  get partnerOptions(){return this.partners.map(value=>({value,label:value}));}
  get moduleLabel(){return ({stock:'du stock',sales:'des ventes',purchases:'des achats',payments:'des paiements',audit:'du journal d’audit'} as const)[this.type];}
  close() { if (!this.loading) this.closed.emit(); }
  setMulti(control:'partner'|'status',values:string[]){this.form.controls[control].setValue(values);this.form.controls[control].markAsDirty();}

  download() {
    if (this.form.invalid || this.invalidPeriod) return;
    const value = this.form.getRawValue();
    const filters: ReportFilters = {
      dateFrom: value.dateFrom || undefined, dateTo: value.dateTo || undefined, partner: value.partner?.join(',') || undefined,
      categoryId: value.categoryId ?? undefined, status: value.status?.join(',') || undefined, paymentType: value.paymentType || undefined,
      lowStock: !!value.lowStock, title: value.title || undefined
    };
    this.loading = true; this.error = '';
    this.api.downloadReport(this.type, value.format!, filters).subscribe({
      next: response => { if (response.body) this.save(response.body, this.filename(response.headers.get('content-disposition'), value.format!)); this.loading=false; this.closed.emit(); },
      error: err => { this.loading=false; this.error=err?.error?.message || 'Impossible de générer le rapport.'; }
    });
  }

  private defaultTitle() { return ({stock:'Rapport de stock',sales:'Rapport des ventes',purchases:'Rapport des achats',payments:'Rapport des paiements',audit:'Journal d’audit'} as const)[this.type]; }
  private autoTitle(){const v=this.form.getRawValue();let title=this.defaultTitle();if(v.partner?.length)title+=` - ${v.partner.join(', ')}`;if(v.categoryId){const category=this.categories.find(c=>c.id===v.categoryId);if(category)title+=` - ${category.nom}`;}if(this.type!=='stock'&&v.dateFrom&&v.dateTo){const start=new Date(`${v.dateFrom}T00:00:00`),end=new Date(`${v.dateTo}T00:00:00`);const sameMonth=start.getFullYear()===end.getFullYear()&&start.getMonth()===end.getMonth();title+=sameMonth?` - ${new Intl.DateTimeFormat('fr-FR',{month:'long',year:'numeric'}).format(start)}`:` - ${v.dateFrom} au ${v.dateTo}`;}return title;}
  private iso(value: Date) { return `${value.getFullYear()}-${String(value.getMonth()+1).padStart(2,'0')}-${String(value.getDate()).padStart(2,'0')}`; }
  private filename(header: string | null, format: string) { const match=header?.match(/filename="?([^";]+)"?/i); return match?.[1] || `rapport-${this.type}.${format}`; }
  private save(blob: Blob, filename: string) { const url=URL.createObjectURL(blob);const link=document.createElement('a');link.href=url;link.download=filename;link.click();URL.revokeObjectURL(url); }
}
