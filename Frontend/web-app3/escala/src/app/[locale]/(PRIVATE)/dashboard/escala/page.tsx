import { differenceInCalendarDays, endOfMonth, format, isValid, parseISO, startOfMonth } from 'date-fns';
import { getEscalas, getMinhasAtividades, getMinhasEscalas, getUsuariosEscala } from '@/core/adapters/escala.service';
import { EscalaPage as EscalaFeaturePage } from '@/features/escala/pages/EscalaPage';
import { sanitizeClientUser } from '@/lib/auth/client-user';
import { getRequiredServerAuth } from '@/lib/auth/server-auth';
import { canManageSchedules } from '@/lib/permissions';

type EscalaPageProps = {
  searchParams?: Promise<Record<string, string | string[] | undefined>>;
};

/** Periodo aberto no calendario. Sem valores validos de ate um ano, vale o mes atual. */
function resolvePeriodo(params?: Record<string, string | string[] | undefined>) {
  const { inicio, fim } = params ?? {};
  const isoDate = /^\d{4}-\d{2}-\d{2}$/;
  if (typeof inicio === 'string' && typeof fim === 'string' && isoDate.test(inicio) && isoDate.test(fim)) {
    const start = parseISO(inicio);
    const end = parseISO(fim);
    const dias = isValid(start) && isValid(end) ? differenceInCalendarDays(end, start) : -1;
    if (dias >= 0 && dias < 366) return { inicio, fim };
  }
  const hoje = new Date();
  return {
    inicio: format(startOfMonth(hoje), 'yyyy-MM-dd'),
    fim: format(endOfMonth(hoje), 'yyyy-MM-dd'),
  };
}

export default async function EscalaPage({ searchParams }: EscalaPageProps) {
  const { session, accessToken } = await getRequiredServerAuth();

  const params = await searchParams;
  const periodo = resolvePeriodo(params);
  const roles = session.user.roles ?? [];
  const canViewAllEscalas = canManageSchedules(roles);
  const options = { authToken: accessToken };
  const [escalas, usuarios, atividades] = await Promise.all([
    canViewAllEscalas ? getEscalas(periodo, options) : getMinhasEscalas(periodo, options),
    canViewAllEscalas ? getUsuariosEscala(undefined, options) : [],
    canViewAllEscalas ? [] : getMinhasAtividades(periodo, options),
  ]);

  return (
    <EscalaFeaturePage
      user={sanitizeClientUser(session.user)}
      escalas={escalas}
      usuarios={usuarios}
      atividades={atividades}
      dataInicial={params?.inicio ? periodo.inicio : undefined}
    />
  );
}
