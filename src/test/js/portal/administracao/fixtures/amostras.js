/** Amostras fictícias e fixas para revisão visual; não representam telemetria. */
import { criarHorasDemonstrativas } from './amostras-tempo.js';
const etapas = ['Entrar na conta', 'Acessar a galeria', 'Entrar na biblioteca', 'Solicitar uma reserva'];
export const AMOSTRAS = {
  semana: {
    periodo: '26/11 a 02/12/2026', referencia: '2026-12-02', cadastrosSemana: 42, contas: 196, retornos: 68,
    serie: [['2026-11-26', 84], ['2026-11-27', 102], ['2026-11-28', 96], ['2026-11-29', 138], ['2026-11-30', 124], ['2026-12-01', 164], ['2026-12-02', 132]],
    // Agregados fictícios: quantidade de sessões e segundos ativos; não são visualizações.
    tempoUso: {
      dias: [
        ['2026-11-26', 24, 7200], ['2026-11-27', 30, 10800], ['2026-11-28', 18, 4320],
        ['2026-11-29', 26, 7800], ['2026-11-30', 40, 16800], ['2026-12-01', 58, 27840], ['2026-12-02', 44, 18420],
      ],

    },
    // Picos fictícios de sessões simultâneas, independentes das visualizações.
    picosSimultaneos: [
      { data: '2026-11-26', valores: [0, 2, 6, 9, 7, 3] },
      { data: '2026-11-27', valores: [0, 2, 8, 11, 8, 3] },
      { data: '2026-11-28', valores: [0, 1, 5, 7, 4, 2] },
      { data: '2026-11-29', valores: [0, 2, 5, 6, 4, 2] },
      { data: '2026-11-30', valores: [1, 3, 11, 16, 12, 5] },
      { data: '2026-12-01', valores: [1, 4, 14, 19, 16, 7] },
      { data: '2026-12-02', valores: [1, 3, 10, 15, 11, 5] },
    ],
    funil: etapas.map((nome, i) => ({ nome, quantidade: [240, 168, 108, 36][i] })),
    paginas: [
      ['portal-inicio', 210], ['portal-galeria', 180], ['biblioteca-acervo', 140], ['biblioteca-perfil', 72],
      ['portal-suporte', 48], ['portal-login', 44], ['biblioteca-inicio', 40], ['portal-cadastro', 30],
      ['biblioteca-estante', 28], ['biblioteca-emprestimos', 16], ['biblioteca-usuarios', 12],
      ['biblioteca-repositorio', 8], ['portal-administracao', 6], ['portal-relatorios', 4], ['portal-logs', 2],
    ],
  },
};

// Os dois agrupamentos partem da mesma amostra, sem inventar um 25º horário.
const tempo = AMOSTRAS.semana.tempoUso;
tempo.porDia = tempo.dias.map(([data, sessoes, segundos]) => ({ data, horas: criarHorasDemonstrativas(sessoes, segundos) }));
tempo.horas = Array.from({ length: 24 }, (_, hora) => tempo.porDia.reduce((totais, dia) => [totais[0] + dia.horas[hora][0], totais[1] + dia.horas[hora][1]], [0, 0]));
