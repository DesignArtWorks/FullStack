'use client';

import { startTransition } from 'react';
import { format } from 'date-fns';
import { usePathname, useRouter } from 'next/navigation';
import { Escala as LegacyEscala } from '@/interfaces/escala/escala.interface';
import { AtividadePublicada, UsuarioEscala } from '@/core/domain/escala/escala.types';
import { EscalaCalendar } from './EscalaCalendar';
import { EscalaCreateDialog } from './EscalaCreateDialog';
import { VisaoCalendario } from '../utils/periodo';
import { useEscalaUiStore } from '../store/useEscalaUiStore';

type EscalaPageClientProps = {
  escalas: LegacyEscala[];
  usuarios?: UsuarioEscala[];
  atividades?: AtividadePublicada[];
  dataInicial?: string;
  visaoInicial?: VisaoCalendario;
  canViewAllEscalas: boolean;
};

export function EscalaPageClient({ escalas, usuarios, atividades, dataInicial, visaoInicial, canViewAllEscalas }: EscalaPageClientProps) {
  const createDialogOpen = useEscalaUiStore((state) => state.createDialogOpen);
  const openCreateDialog = useEscalaUiStore((state) => state.openCreateDialog);
  const setCreateDialogOpen = useEscalaUiStore((state) => state.setCreateDialogOpen);

  const router = useRouter();
  const pathname = usePathname();

  function loadPeriod(data: Date, visao: VisaoCalendario) {
    const params = new URLSearchParams({ data: format(data, 'yyyy-MM-dd'), visao });
    startTransition(() => router.replace(`${pathname}?${params}`, { scroll: false }));
  }

  return (
    <>
      <EscalaCalendar
        escalas={escalas}
        atividades={atividades}
        initialDate={dataInicial}
        initialView={visaoInicial}
        onDateChange={loadPeriod}
        isAdmin={canViewAllEscalas}
        onAddEvent={openCreateDialog}
      />
      <EscalaCreateDialog
        open={createDialogOpen}
        onOpenChange={setCreateDialogOpen}
        initialUsuarios={usuarios}
      />
    </>
  );
}
