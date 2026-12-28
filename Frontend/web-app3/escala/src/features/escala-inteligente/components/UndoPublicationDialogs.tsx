import { format, parseISO } from 'date-fns';
import { Undo2 } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { CyclePublicationUndo } from '@/core/domain/models/schedule.model';

type UndoPublicationDialogsProps = {
  confirmOpen: boolean;
  onConfirmOpenChange: (open: boolean) => void;
  onConfirm: () => void;
  result: CyclePublicationUndo | null;
  onCloseResult: () => void;
};

export function UndoPublicationDialogs({ confirmOpen, onConfirmOpenChange, onConfirm, result, onCloseResult }: UndoPublicationDialogsProps) {
  return (
    <>
      <Dialog open={confirmOpen} onOpenChange={onConfirmOpenChange}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Desfazer a publicacao?</DialogTitle>
            <DialogDescription>
              De hoje em diante, a escala diaria volta ao que era antes desta publicacao, com os turnos e trocas que ela
              desfez. Dias passados e turnos ja iniciados nao mudam. Se algo tiver mudado depois dela, nada e desfeito e
              os motivos sao mostrados.
            </DialogDescription>
          </DialogHeader>
          <DialogFooter>
            <Button type="button" variant="outline" onClick={() => onConfirmOpenChange(false)}>
              Cancelar
            </Button>
            <Button type="button" variant="destructive" onClick={onConfirm}>
              <Undo2 className="size-4" />
              Desfazer publicacao
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>

      {result && (
        <Dialog open onOpenChange={(open) => !open && onCloseResult()}>
          <DialogContent>
            <DialogHeader>
              <DialogTitle>Publicacao da versao {result.undoneVersion} desfeita</DialogTitle>
              <DialogDescription>
                {result.cancelledShifts} turnos cancelados, {result.restoredShifts} devolvidos e {result.restoredSwaps}{' '}
                trocas devolvidas. O ciclo voltou a {result.cycle.status === 'RETIFICADO' ? 'retificacao' : 'rascunho'}.
              </DialogDescription>
            </DialogHeader>
            {result.unchangedDays.length > 0 && (
              <div className="space-y-2">
                <h3 className="text-sm font-medium">Dias que nao mudaram. Corrija a mao se precisar.</h3>
                <ul className="max-h-48 space-y-1 overflow-y-auto text-sm text-muted-foreground">
                  {result.unchangedDays.map((day) => (
                    <li key={`${day.employeeId}-${day.date}`}>
                      {format(parseISO(day.date), 'dd/MM')} · {day.employeeName}
                    </li>
                  ))}
                  {result.unlistedUnchangedDays > 0 && <li>E mais {result.unlistedUnchangedDays}.</li>}
                </ul>
              </div>
            )}
            <DialogFooter>
              <Button type="button" onClick={onCloseResult}>
                Fechar
              </Button>
            </DialogFooter>
          </DialogContent>
        </Dialog>
      )}
    </>
  );
}
