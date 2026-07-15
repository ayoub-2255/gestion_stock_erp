import { CommonModule } from '@angular/common';
import { Component, EventEmitter, Input, Output } from '@angular/core';

@Component({
  selector: 'app-erp-pagination',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="mt-4 flex flex-col gap-3 text-sm sm:flex-row sm:items-center sm:justify-between">
      <div class="flex items-center gap-2 text-slate-600">
        <span>{{ totalElements }} {{ label }}</span>
        <label class="flex items-center gap-2">
          <span class="sr-only">Taille de page</span>
          <select class="erp-select mt-0 w-20" [value]="pageSize" (change)="changeSize($event)">
            <option [value]="10">10</option><option [value]="20">20</option><option [value]="50">50</option>
          </select>
        </label>
      </div>
      <div class="flex items-center gap-2">
        <button type="button" class="erp-button" [disabled]="page <= 0" (click)="go(page - 1)">Précédent</button>
        <span class="px-3 py-2">Page {{ page + 1 }} / {{ safeTotalPages }}</span>
        <button type="button" class="erp-button" [disabled]="page + 1 >= safeTotalPages" (click)="go(page + 1)">Suivant</button>
      </div>
    </div>
  `
})
export class ErpPaginationComponent {
  @Input() page = 0;
  @Input() pageSize = 20;
  @Input() totalPages = 1;
  @Input() totalElements = 0;
  @Input() label = 'résultat(s)';
  @Output() pageChange = new EventEmitter<number>();
  @Output() pageSizeChange = new EventEmitter<number>();

  get safeTotalPages() { return Math.max(1, this.totalPages || 1); }
  go(page: number) { this.pageChange.emit(Math.max(0, Math.min(page, this.safeTotalPages - 1))); }
  changeSize(event: Event) { this.pageSizeChange.emit(Number((event.target as HTMLSelectElement).value)); }
}
