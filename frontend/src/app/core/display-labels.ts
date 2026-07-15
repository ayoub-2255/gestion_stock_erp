export interface DisplayOption {
  value: string;
  label: string;
}

export type OperationWorkflow = 'sales' | 'purchases' | 'payments' | 'shipments';

export const saleStatusOptions: DisplayOption[] = [
  { value: 'EN_PREPARATION', label: 'En préparation' },
  { value: 'FACTUREE', label: 'Facturée' },
  { value: 'LIVREE', label: 'Livrée' }
];

export const purchaseStatusOptions: DisplayOption[] = [
  { value: 'COMMANDEE', label: 'Commandée' },
  { value: 'RECEPTIONNEE', label: 'Réceptionnée' },
  { value: 'PAYEE', label: 'Payée' }
];

export const paymentStatusOptions: DisplayOption[] = [
  { value: 'EN_ATTENTE', label: 'En attente' },
  { value: 'VALIDE', label: 'Validé' },
  { value: 'REJETE', label: 'Rejeté' }
];

export const paymentTypeOptions: DisplayOption[] = [
  { value: 'ENCAISSEMENT', label: 'Encaissement' },
  { value: 'DECAISSEMENT', label: 'Décaissement' }
];

export const shipmentStatusOptions: DisplayOption[] = [
  { value: 'EN_PREPARATION', label: 'En préparation' },
  { value: 'EN_TRANSIT', label: 'En transit' },
  { value: 'DOCUMENTS_OK', label: 'Documents validés' },
  { value: 'LIVRE', label: 'Livré' }
];

export const shipmentModeOptions: DisplayOption[] = [
  { value: 'MARITIME', label: 'Maritime' },
  { value: 'TERRESTRE', label: 'Terrestre' },
  { value: 'AERIEN', label: 'Aérien' }
];

export const movementTypeOptions: DisplayOption[] = [
  { value: 'ENTREE', label: 'Entrée' },
  { value: 'SORTIE', label: 'Sortie' },
  { value: 'AJUSTEMENT', label: 'Ajustement' }
];

const labels = new Map<string, string>([
  ...saleStatusOptions,
  ...purchaseStatusOptions,
  ...paymentStatusOptions,
  ...paymentTypeOptions,
  ...shipmentStatusOptions,
  ...shipmentModeOptions,
  ...movementTypeOptions
].map(option => [option.value, option.label]));

export function displayLabel(value: string | null | undefined): string {
  if (!value) return '-';
  return labels.get(value) ?? value;
}

export function nextStatusOptions(workflow: OperationWorkflow, currentStatus: string): DisplayOption[] {
  const targets: Record<OperationWorkflow, Record<string, string[]>> = {
    sales: {
      EN_PREPARATION: ['FACTUREE', 'LIVREE'],
      FACTUREE: ['LIVREE']
    },
    purchases: {
      COMMANDEE: ['RECEPTIONNEE'],
      RECEPTIONNEE: ['PAYEE']
    },
    payments: {
      EN_ATTENTE: ['VALIDE', 'REJETE']
    },
    shipments: {
      EN_PREPARATION: ['EN_TRANSIT'],
      EN_TRANSIT: ['DOCUMENTS_OK'],
      DOCUMENTS_OK: ['LIVRE']
    }
  };
  return (targets[workflow][currentStatus] ?? []).map(value => ({ value, label: displayLabel(value) }));
}

export function statusTone(value: string | null | undefined): string {
  switch (value) {
    case 'VALIDE':
    case 'PAYEE':
    case 'FACTUREE':
    case 'LIVREE':
    case 'LIVRE':
    case 'RECEPTIONNEE':
    case 'ENTREE':
      return 'border-emerald-200 bg-emerald-50 text-emerald-700';
    case 'REJETE':
    case 'SORTIE':
      return 'border-red-200 bg-red-50 text-red-700';
    case 'EN_ATTENTE':
    case 'EN_PREPARATION':
    case 'EN_TRANSIT':
    case 'COMMANDEE':
    case 'DOCUMENTS_OK':
    case 'AJUSTEMENT':
      return 'border-amber-200 bg-amber-50 text-amber-800';
    default:
      return 'border-slate-200 bg-slate-50 text-slate-700';
  }
}
