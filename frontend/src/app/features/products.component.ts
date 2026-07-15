import { CommonModule } from '@angular/common';
import { Component, OnInit } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { debounceTime } from 'rxjs';
import { ApiService, Category, Product, Supplier } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { ErpModalComponent } from '../shared/erp-modal.component';
import { ErpPaginationComponent } from '../shared/erp-pagination.component';

@Component({standalone:true,imports:[CommonModule,ReactiveFormsModule,ErpModalComponent,ErpPaginationComponent],template:`
<div class="erp-section-head"><div><span class="erp-kicker">Catalogue</span><h2 class="erp-title">Produits</h2><p class="erp-subtitle">Consultez et filtrez le catalogue.</p></div><div class="flex gap-2"><button class="erp-button" (click)="load()" [disabled]="loading">{{loading?'Chargement...':'Actualiser'}}</button><button class="erp-button-primary" (click)="openCreate()" *ngIf="canWrite">Nouveau produit</button></div></div>
<div class="erp-alert-success mb-4" *ngIf="success">{{success}}</div><div class="erp-alert-danger mb-4" *ngIf="error">{{error}}</div>
<section class="erp-panel"><div class="erp-toolbar mb-4"><input class="erp-input mt-0 min-w-0 flex-1 lg:w-80" placeholder="Rechercher référence, désignation, catégorie..." [formControl]="filters.controls.search"><select class="erp-select mt-0 lg:w-52" [formControl]="filters.controls.categoryId"><option [ngValue]="null">Toutes catégories</option><option *ngFor="let c of categories" [ngValue]="c.id">{{c.nom}}</option></select><label class="flex min-h-9 items-center gap-2 px-3 text-sm font-semibold"><input type="checkbox" [formControl]="filters.controls.lowStock"> Sous seuil</label></div>
<div class="erp-table-wrap"><table class="erp-table"><thead><tr><th>Référence</th><th>Désignation</th><th>Catégorie</th><th>Fournisseur</th><th>Stock</th><th>Marge</th><th>Actions</th></tr></thead><tbody><tr *ngFor="let p of products"><td class="font-black">{{p.reference}}</td><td>{{p.designation}}</td><td>{{p.categorie||'-'}}</td><td>{{p.fournisseurPrincipal||'-'}}</td><td><span class="erp-badge" [class.border-red-200]="isLow(p)" [class.bg-red-50]="isLow(p)" [class.text-red-700]="isLow(p)">{{p.stockActuel}} / {{p.stockMinimum}}</span></td><td>{{margin(p)|number:'1.0-0'}} MAD</td><td><div class="flex gap-2" *ngIf="canWrite"><button class="erp-button" (click)="edit(p)">Éditer</button><button class="erp-button-danger" (click)="remove(p)">Supprimer</button></div><span *ngIf="!canWrite">Lecture seule</span></td></tr></tbody></table></div><p class="erp-empty mt-4" *ngIf="!loading&&!products.length">Aucun produit.</p>
<app-erp-pagination [page]="page" [pageSize]="pageSize" [totalPages]="totalPages" [totalElements]="totalElements" label="produit(s)" (pageChange)="page=$event;load()" (pageSizeChange)="pageSize=$event;page=0;load()"></app-erp-pagination></section>

<app-erp-modal *ngIf="formOpen" [title]="editingId?'Modifier le produit':'Nouveau produit'" kicker="Catalogue" size="lg" (closeRequested)="closeForm()">
  <div class="erp-alert-danger mb-4" *ngIf="modalError">{{modalError}}</div>
  <form class="grid gap-3 md:grid-cols-2 xl:grid-cols-3" [formGroup]="form" (ngSubmit)="saveProduct()">
    <label><span class="erp-label">Référence *</span><input class="erp-input" formControlName="reference"></label><label><span class="erp-label">Désignation *</span><input class="erp-input" formControlName="designation"></label>
    <label><span class="erp-label">Catégorie *</span><select class="erp-select" formControlName="categoryId"><option *ngFor="let c of categories" [ngValue]="c.id">{{c.nom}}</option></select></label>
    <label><span class="erp-label">Marque</span><select class="erp-select" formControlName="marque"><option *ngFor="let b of brands" [value]="b.nom">{{b.nom}}</option></select></label>
    <label><span class="erp-label">Unité</span><select class="erp-select" formControlName="unite"><option *ngFor="let u of units" [value]="u.nom">{{u.nom}}</option></select></label>
    <label><span class="erp-label">Fournisseur principal *</span><select class="erp-select" formControlName="fournisseurPrincipal"><option *ngFor="let s of suppliers" [value]="s.raisonSociale">{{s.raisonSociale}}</option></select></label>
    <label><span class="erp-label">Stock</span><input class="erp-input" type="number" min="0" formControlName="stockActuel"></label><label><span class="erp-label">Minimum</span><input class="erp-input" type="number" min="0" formControlName="stockMinimum"></label><label><span class="erp-label">Maximum</span><input class="erp-input" type="number" min="0" formControlName="stockMaximum"></label>
    <label><span class="erp-label">Prix achat</span><input class="erp-input" type="number" min="0" formControlName="prixAchat"></label><label><span class="erp-label">Prix vente</span><input class="erp-input" type="number" min="0" formControlName="prixVente"></label>
    <div class="flex justify-end gap-2 md:col-span-2 xl:col-span-3"><button type="button" class="erp-button" (click)="closeForm()">Annuler</button><button class="erp-button-primary" [disabled]="form.invalid||saving||!suppliers.length">{{saving?'Enregistrement...':'Enregistrer'}}</button></div>
  </form>
</app-erp-modal>`})
export class ProductsComponent implements OnInit{
 products:Product[]=[];categories:Category[]=[];brands:any[]=[];units:any[]=[];suppliers:Supplier[]=[];loading=false;saving=false;formOpen=false;editingId:number|null=null;success='';error='';modalError='';page=0;pageSize=20;totalPages=1;totalElements=0;
 filters=this.fb.group({search:[''],categoryId:[null as number|null],lowStock:[false]});
 form=this.fb.group({reference:['',Validators.required],designation:['',Validators.required],categoryId:[null as number|null,Validators.required],marque:[''],unite:['Piece'],fournisseurPrincipal:['',Validators.required],stockActuel:[0,Validators.min(0)],stockMinimum:[0,Validators.min(0)],stockMaximum:[0,Validators.min(0)],prixAchat:[0,Validators.min(0)],prixVente:[0,Validators.min(0)]});
 constructor(private api:ApiService,private fb:FormBuilder,private auth:AuthService){}
 get canWrite(){return this.auth.hasRole('ADMINISTRATEUR','RESPONSABLE_STOCK');}
 ngOnInit(){this.api.referentials().subscribe(r=>{this.categories=r.categories;this.brands=r.marques;this.units=r.unites;});this.api.suppliers().subscribe(x=>this.suppliers=x);this.filters.valueChanges.pipe(debounceTime(250)).subscribe(()=>{this.page=0;this.load();});this.load();}
 load(){this.loading=true;this.error='';const f=this.filters.getRawValue();this.api.pagedList<Product>('products',{page:this.page,size:this.pageSize,search:f.search||'',categoryId:f.categoryId,lowStock:!!f.lowStock}).subscribe({next:r=>{this.products=r.content;this.totalElements=r.totalElements;this.totalPages=Math.max(1,r.totalPages);this.loading=false;},error:e=>{this.error=e?.error?.message||'Impossible de charger les produits.';this.loading=false;}});}
 openCreate(){this.editingId=null;this.form.reset({reference:'',designation:'',categoryId:this.categories[0]?.id??null,marque:this.brands[0]?.nom||'',unite:this.units[0]?.nom||'Piece',fournisseurPrincipal:this.suppliers[0]?.raisonSociale||'',stockActuel:0,stockMinimum:0,stockMaximum:0,prixAchat:0,prixVente:0});this.form.markAsPristine();this.modalError='';this.formOpen=true;}
 edit(p:Product){this.editingId=p.id;this.form.reset({reference:p.reference,designation:p.designation,categoryId:p.categoryId??null,marque:p.marque||'',unite:p.unite||'Piece',fournisseurPrincipal:p.fournisseurPrincipal||'',stockActuel:p.stockActuel,stockMinimum:p.stockMinimum,stockMaximum:p.stockMaximum||0,prixAchat:p.prixAchat,prixVente:p.prixVente});this.form.markAsPristine();this.modalError='';this.formOpen=true;}
 closeForm(){if(this.form.dirty&&!confirm('Abandonner les modifications ?'))return;this.formOpen=false;}
 saveProduct(){if(this.form.invalid||this.saving)return;this.saving=true;this.modalError='';const payload=this.form.getRawValue();const req=this.editingId?this.api.updateProduct(this.editingId,payload):this.api.addProduct(payload);req.subscribe({next:()=>{this.saving=false;this.form.markAsPristine();this.formOpen=false;this.success=this.editingId?'Produit mis à jour.':'Produit ajouté.';this.load();},error:e=>{this.saving=false;this.modalError=e?.error?.message||'Enregistrement impossible.';}});}
 remove(p:Product){if(!confirm(`Supprimer ${p.designation} ?`))return;this.api.deleteProduct(p.id).subscribe({next:()=>{this.success='Produit supprimé.';this.load();},error:e=>this.error=e?.error?.message||'Suppression impossible.'});}
 isLow(p:Product){return Number(p.stockActuel)<=Number(p.stockMinimum);}margin(p:Product){return Number(p.prixVente)-Number(p.prixAchat);}
}
