import { parseISO } from 'date-fns';
import { getEscalas, getMinhasAtividades, getMinhasEscalas, getUsuariosEscala } from '@/core/adapters/escala.service';
import { EscalaPage as EscalaFeaturePage } from '@/features/escala/pages/EscalaPage';
import { lerPeriodoDaUrl, periodoDaVisao, periodoVisivel } from '@/features/escala/utils/periodo';
import { sanitizeClientUser } from '@/lib/auth/client-user';
import { getRequiredServerAuth } from '@/lib/auth/server-auth';
import { canManageSchedules } from '@/lib/permissions';

type EscalaPageProps = {
  searchParams?: Promise<Record<string, string | string[] | undefined>>;
};

export default async function EscalaPage({ searchParams }: EscalaPageProps) {
  const { session, accessToken } = await getRequiredServerAuth();

  const { data, visao } = lerPeriodoDaUrl(await searchParams);
  const dataAberta = data ? parseISO(data) : new Date();
  const periodo = periodoVisivel(dataAberta, visao);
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
      periodo={periodoDaVisao(dataAberta, visao)}
      dataInicial={data}
      visaoInicial={visao}
    />
  );
}
