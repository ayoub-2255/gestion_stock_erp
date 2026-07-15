import { A11yModule } from '@angular/cdk/a11y';
import { CommonModule, DOCUMENT } from '@angular/common';
import { Component, EventEmitter, HostListener, Inject, Input, OnDestroy, OnInit, Output } from '@angular/core';

@Component({
  selector: 'app-erp-modal',
  standalone: true,
  imports: [A11yModule, CommonModule],
  template: `
    <div class="fixed inset-0 z-50 grid place-items-center bg-slate-950/55 p-4" (mousedown)="onBackdrop($event)">
      <section
        class="max-h-[92vh] w-full overflow-auto rounded-lg bg-white p-6 shadow-2xl"
        [ngClass]="widthClass"
        role="dialog"
        aria-modal="true"
        [attr.aria-label]="title"
        cdkTrapFocus
        [cdkTrapFocusAutoCapture]="true">
        <div class="mb-5 flex items-start justify-between gap-4">
          <div>
            <span class="erp-kicker" *ngIf="kicker">{{ kicker }}</span>
            <h3 class="erp-title">{{ title }}</h3>
            <p class="erp-subtitle" *ngIf="subtitle">{{ subtitle }}</p>
          </div>
          <button type="button" class="erp-button shrink-0" (click)="requestClose()">Fermer</button>
        </div>
        <ng-content></ng-content>
      </section>
    </div>
  `
})
export class ErpModalComponent implements OnInit, OnDestroy {
  @Input({ required: true }) title = '';
  @Input() kicker = '';
  @Input() subtitle = '';
  @Input() size: 'sm' | 'md' | 'lg' | 'xl' = 'lg';
  @Output() closeRequested = new EventEmitter<void>();

  constructor(@Inject(DOCUMENT) private document: Document) {}

  get widthClass() {
    return {
      'max-w-xl': this.size === 'sm',
      'max-w-2xl': this.size === 'md',
      'max-w-4xl': this.size === 'lg',
      'max-w-6xl': this.size === 'xl'
    };
  }

  ngOnInit() { this.document.body.classList.add('overflow-hidden'); }
  ngOnDestroy() { this.document.body.classList.remove('overflow-hidden'); }

  @HostListener('document:keydown.escape')
  onEscape() { this.requestClose(); }

  onBackdrop(event: MouseEvent) {
    if (event.target === event.currentTarget) this.requestClose();
  }

  requestClose() { this.closeRequested.emit(); }
}
