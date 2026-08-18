import { CommonModule } from '@angular/common';
import { Component, EventEmitter, Input, Output } from '@angular/core';
import { FormsModule } from '@angular/forms';

export interface MultiSelectOption { value:string;label:string; }

@Component({selector:'app-erp-multi-select',standalone:true,imports:[CommonModule,FormsModule],template:`
<div class="relative">
  <button type="button" class="erp-select mt-0 flex w-full items-center justify-between text-left" [attr.aria-expanded]="open" (click)="open=!open">
    <span class="truncate">{{summary}}</span><span aria-hidden="true">⌄</span>
  </button>
  <div *ngIf="open" class="absolute z-30 mt-1 w-full min-w-64 rounded-md border border-slate-200 bg-white p-3 shadow-xl">
    <input *ngIf="searchable" class="erp-input mt-0" [(ngModel)]="search" placeholder="Rechercher..." aria-label="Rechercher dans les options">
    <div class="mt-2 flex gap-2 text-xs"><button type="button" class="font-bold text-sky-700" (click)="selectAll()">Tout sélectionner</button><button type="button" class="font-bold text-slate-500" (click)="clear()">Effacer</button></div>
    <div class="mt-2 max-h-52 overflow-auto">
      <label class="flex cursor-pointer items-center gap-2 rounded px-2 py-2 hover:bg-slate-50" *ngFor="let option of filtered">
        <input type="checkbox" [checked]="selected.includes(option.value)" (change)="toggle(option.value)"><span>{{option.label}}</span>
      </label>
      <p class="p-2 text-sm text-slate-500" *ngIf="!filtered.length">Aucune option.</p>
    </div>
    <button type="button" class="erp-button mt-2 w-full" (click)="open=false">Terminer</button>
  </div>
</div>`})
export class ErpMultiSelectComponent{
 @Input() options:MultiSelectOption[]=[];@Input() selected:string[]=[];@Input() placeholder='Toutes';@Input() searchable=true;@Output() selectedChange=new EventEmitter<string[]>();open=false;search='';
 get filtered(){const q=this.search.toLowerCase().trim();return q?this.options.filter(o=>o.label.toLowerCase().includes(q)):this.options;}
 get summary(){if(!this.selected.length)return this.placeholder;if(this.selected.length===1)return this.options.find(o=>o.value===this.selected[0])?.label||this.selected[0];return `${this.selected.length} sélectionné(s)`;}
 toggle(value:string){this.selectedChange.emit(this.selected.includes(value)?this.selected.filter(x=>x!==value):[...this.selected,value]);}
 selectAll(){this.selectedChange.emit(this.options.map(o=>o.value));}clear(){this.selectedChange.emit([]);}
}
