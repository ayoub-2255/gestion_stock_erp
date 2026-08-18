import { CommonModule } from '@angular/common';
import { Component,OnInit } from '@angular/core';
import { FormBuilder,ReactiveFormsModule } from '@angular/forms';
import { debounceTime } from 'rxjs';
import { ApiService,AuditEvent } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { ErpPaginationComponent } from '../shared/erp-pagination.component';

@Component({standalone:true,imports:[CommonModule,ReactiveFormsModule,ErpPaginationComponent],template:`
<div class="erp-section-head"><div><span class="erp-kicker">Administration</span><h2 class="erp-title">Journal d'audit</h2><p class="erp-subtitle">Recherchez les connexions et actions importantes.</p></div><div class="flex gap-2"><ng-container *ngIf="canExport"><select class="erp-select mt-0 w-28" aria-label="Format d’export" [formControl]="exportFormat"><option value="xlsx">Excel</option><option value="csv">CSV</option><option value="pdf">PDF</option></select><button class="erp-button" (click)="export()" [disabled]="exporting||invalidPeriod">{{exporting?'Export...':'Exporter'}}</button></ng-container><button class="erp-button" (click)="load()">Actualiser</button></div></div>
<section class="erp-panel"><form class="mb-4 grid gap-3 md:grid-cols-4" [formGroup]="filters">
 <label><span class="erp-label">Recherche</span><input class="erp-input mt-0" placeholder="Utilisateur, action, entité..." formControlName="search"></label>
 <label><span class="erp-label">Action</span><select class="erp-select mt-0" formControlName="action"><option value="">Toutes les actions</option><option *ngFor="let action of actions" [value]="action">{{action}}</option></select></label>
 <label><span class="erp-label">Date de début</span><input class="erp-input mt-0" type="date" formControlName="from"></label>
 <label><span class="erp-label">Date de fin</span><input class="erp-input mt-0" type="date" formControlName="to"></label>
</form><div class="erp-alert-danger mb-4" *ngIf="invalidPeriod">La date de début doit précéder la date de fin.</div><div class="erp-alert-danger mb-4" *ngIf="error">{{error}}</div>
<div class="erp-table-wrap"><table class="erp-table"><thead><tr><th>Date</th><th>Utilisateur</th><th>Action</th><th>Entité</th><th>Identifiant</th></tr></thead><tbody><tr *ngFor="let event of events"><td>{{event.createdAt|date:'short'}}</td><td class="font-semibold">{{event.actor||'system'}}</td><td>{{event.action}}</td><td>{{event.entityName||'-'}}</td><td>{{event.entityId||'-'}}</td></tr></tbody></table></div><p class="erp-empty" *ngIf="!events.length&&!error">Aucun événement.</p><app-erp-pagination [page]="page" [pageSize]="pageSize" [totalPages]="totalPages" [totalElements]="total" label="événement(s)" (pageChange)="page=$event;load()" (pageSizeChange)="pageSize=$event;page=0;load()"></app-erp-pagination></section>`})
export class AuditComponent implements OnInit{
 events:AuditEvent[]=[];actions:string[]=[];page=0;pageSize=20;total=0;totalPages=1;error='';exporting=false;exportFormat=this.fb.control<'xlsx'|'csv'|'pdf'>('xlsx',{nonNullable:true});filters=this.fb.group({search:[''],action:[''],from:[''],to:['']});
 constructor(private api:ApiService,private fb:FormBuilder,private auth:AuthService){}
 get canExport(){return this.auth.hasPermission('AUDIT_EXPORT');}
 get invalidPeriod(){const f=this.filters.getRawValue();return !!f.from&&!!f.to&&f.from>f.to;}
 ngOnInit(){this.api.auditActions().subscribe({next:x=>this.actions=x,error:()=>this.actions=[]});this.load();this.filters.valueChanges.pipe(debounceTime(300)).subscribe(()=>{this.page=0;if(!this.invalidPeriod)this.load();});}
 load(){if(this.invalidPeriod)return;this.error='';this.api.auditEvents({page:this.page,size:this.pageSize,...this.filters.getRawValue() as any}).subscribe({next:r=>{this.events=r.content;this.total=r.totalElements;this.totalPages=Math.max(1,r.totalPages);},error:e=>this.error=e?.error?.message||'Accès audit refusé.'});}
 export(){if(this.invalidPeriod||this.exporting)return;this.exporting=true;const f=this.filters.getRawValue();this.api.downloadReport('audit',this.exportFormat.value,{search:f.search||undefined,action:f.action||undefined,from:f.from||undefined,to:f.to||undefined,title:'Journal d’audit'}).subscribe({next:r=>{if(r.body)this.save(r.body,this.filename(r.headers.get('content-disposition')));this.exporting=false;},error:e=>{this.exporting=false;this.error=e?.error?.message||'Export impossible.';}});}
 private filename(header:string|null){return header?.match(/filename="?([^";]+)"?/i)?.[1]||`journal-audit.${this.exportFormat.value}`;}
 private save(blob:Blob,name:string){const url=URL.createObjectURL(blob),a=document.createElement('a');a.href=url;a.download=name;a.click();URL.revokeObjectURL(url);}
}
