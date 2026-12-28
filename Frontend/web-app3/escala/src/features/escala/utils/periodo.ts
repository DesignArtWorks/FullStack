import {
  endOfMonth,
  endOfWeek,
  endOfYear,
  format,
  isValid,
  parseISO,
  startOfMonth,
  startOfWeek,
  startOfYear,
} from 'date-fns';

export type VisaoCalendario = 'month' | 'week' | 'year';

type Intervalo = { inicio: string; fim: string };

const SEMANA = { weekStartsOn: 1 } as const;
const DATA_ISO = /^(19|20|21)\d{2}-\d{2}-\d{2}$/;

function intervalo(inicio: Date, fim: Date): Intervalo {
  return { inicio: format(inicio, 'yyyy-MM-dd'), fim: format(fim, 'yyyy-MM-dd') };
}

/** Mes, semana ou ano que contem a data. */
export function periodoDaVisao(data: Date, visao: VisaoCalendario): Intervalo {
  if (visao === 'week') return intervalo(startOfWeek(data, SEMANA), endOfWeek(data, SEMANA));
  if (visao === 'year') return intervalo(startOfYear(data), endOfYear(data));
  return intervalo(startOfMonth(data), endOfMonth(data));
}

/** Dias desenhados na tela. A grade do mes inclui dias dos meses vizinhos. */
export function periodoVisivel(data: Date, visao: VisaoCalendario): Intervalo {
  if (visao !== 'month') return periodoDaVisao(data, visao);
  return intervalo(startOfWeek(startOfMonth(data), SEMANA), endOfWeek(endOfMonth(data), SEMANA));
}

/** Dia atual no Brasil. O servidor roda em UTC e, a noite, ja estaria no dia seguinte. */
function hojeNoBrasil() {
  return new Intl.DateTimeFormat('en-CA', { timeZone: 'America/Sao_Paulo' }).format(new Date());
}

/** Le `data` e `visao` da URL. Valor ausente ou invalido abre o mes atual. */
export function lerPeriodoDaUrl(params: Record<string, string | string[] | undefined> = {}) {
  const { data, visao } = params;
  const dataValida = typeof data === 'string' && DATA_ISO.test(data) && isValid(parseISO(data));
  return {
    data: dataValida ? data : hojeNoBrasil(),
    visao: (visao === 'week' || visao === 'year' ? visao : 'month') as VisaoCalendario,
  };
}
