import { format, parseISO } from 'date-fns';
import { Loader2, Upload } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { CyclePublicationLossType, CyclePublicationPreview } from '@/core/domain/models/schedule.model';

const LOSS_LABELS: Record<CyclePublicationLossType, string> = {
  EDIT: 'ajuste manual sera substituido',
  REMOVAL: 'turno retirado a mao volta',
  SWAP: 'troca sera desfeita',
};

type PublicationPreviewDialogProps = {
  preview: CyclePublicationPreview | null;
  /** A escala mudou depois da previa anterior e estes sao os numeros novos. */
  outdated: boolean;
  publishing: boolean;
  onCancel: () => void;
  onConfirm: () => void;
};

export function PublicationPreviewDialog({ preview, outdated, publishing, onCancel, onConfirm }: PublicationPreviewDialogProps) {
  if (!preview) return null;

  const totals = [
    { label: 'Turnos a gravar', value: preview.createdShifts },
    { label: 'Turnos substituidos', value: preview.cancelledShifts },
    { label: 'Ajustes manuais perdidos', value: preview.lostEdits },
    { label: 'Trocas desfeitas', value: preview.cancelledSwaps },
  ];

  return (
    <Dialog open onOpenChange={(open) => !open && !publishing && onCancel()}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>Publicar a versao {preview.businessVersion}?</DialogTitle>
          <DialogDescription>
            {preview.updatesDailySchedule
              ? `A escala diaria das pessoas deste ciclo sera substituida de ${format(parseISO(preview.effectiveFrom), 'dd/MM/yyyy')} ate o fim do mes. Dias passados e turnos ja iniciados nao mudam.`
              : 'A gravacao da escala diaria esta desligada. So o status do ciclo sera alterado.'}
          </DialogDescription>
        </DialogHeader>

        {outdated && (
          <p role="alert" className="rounded-2xl border border-amber-200 bg-amber-50 p-3 text-sm text-amber-900">
            A escala mudou depois da previa anterior. Confira os novos numeros antes de publicar.
          </p>
        )}

        {preview.updatesDailySchedule && (
          <>
            <dl className="grid grid-cols-2 gap-3">
              {totals.map((total) => (
                <div key={total.label} className="rounded-2xl border p-3">
                  <dt className="text-xs text-muted-foreground">{total.label}</dt>
                  <dd className="text-xl font-semibold">{total.value}</dd>
                </div>
              ))}
            </dl>
            {preview.losses.length > 0 && (
              <div className="space-y-2">
                <h3 className="text-sm font-medium">O que sera perdido</h3>
                <ul className="max-h-48 space-y-1 overflow-y-auto text-sm text-muted-foreground">
                  {preview.losses.map((loss) => (
                    <li key={`${loss.type}-${loss.employeeId}-${loss.date}`}>
                      {format(parseISO(loss.date), 'dd/MM')} · {loss.employeeName}: {LOSS_LABELS[loss.type]}
                    </li>
                  ))}
                  {preview.unlistedLosses > 0 && <li>E mais {preview.unlistedLosses}.</li>}
                </ul>
              </div>
            )}
            {preview.keptSwaps > 0 && (
              <p className="text-sm text-muted-foreground">
                {preview.keptSwaps} trocas serao mantidas por ja terem um dia cumprido.
              </p>
            )}
          </>
        )}

        <DialogFooter>
          <Button type="button" variant="outline" onClick={onCancel} disabled={publishing}>
            Cancelar
          </Button>
          <Button type="button" onClick={onConfirm} disabled={publishing}>
            {publishing ? <Loader2 className="size-4 animate-spin" /> : <Upload className="size-4" />}
            {preview.updatesDailySchedule ? 'Publicar e substituir' : 'Publicar'}
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
