import { GraduationCap } from 'lucide-react';
import { AtividadePublicada } from '@/core/domain/escala/escala.types';
import { cn } from '@/lib/utils';

export const ATIVIDADE_BADGE_CLASS = 'border-cyan-500/30 bg-cyan-500/10 text-cyan-700 dark:text-cyan-300';

/** Treinamentos e cursos de um dia, em formato de etiqueta. */
export function AtividadesDoDia({ atividades }: { atividades: AtividadePublicada[] }) {
  return atividades.map((atividade) => (
    <div
      key={`${atividade.data}-${atividade.codigo}`}
      className={cn('flex items-center gap-1 rounded border px-1.5 py-0.5 text-[10px] font-medium', ATIVIDADE_BADGE_CLASS)}
    >
      <GraduationCap className="h-3 w-3 shrink-0" aria-hidden />
      <span className="truncate">{atividade.nome}</span>
    </div>
  ));
}
