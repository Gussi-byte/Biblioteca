import { papeisEnsaio, prepararPapeis, concederRuntime, verificarPapeis } from './papeis-postgres.mjs';
import assert from 'node:assert/strict';
import { spawnSync } from 'node:child_process';
import { randomBytes, createHash } from 'node:crypto';
import { existsSync, mkdtempSync, readFileSync, readdirSync, rmSync, writeFileSync } from 'node:fs';
import { createServer } from 'node:net';
import { tmpdir } from 'node:os';
import { basename, dirname, join, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const raiz = fileURLToPath(new URL('../../', import.meta.url));
const sha256 = valor => createHash('sha256').update(valor).digest('hex');
const citar = nome => '"' + nome.replaceAll('"', '""') + '"';

// Usa as migrations publicadas, inclusive a variante PostgreSQL. Não inventa histórico Flyway.
export function migrationsPublicadas(base = raiz) {
  const arquivos = ['migration', 'migration-postgresql'].flatMap(pasta => {
    const diretorio = join(base, 'src/main/resources/db', pasta);
    return readdirSync(diretorio).filter(nome => /^V\d+__.+\.sql$/.test(nome))
      .map(nome => ({ versao: Number(/^V(\d+)__/.exec(nome)[1]), caminho: join(diretorio, nome) }));
  }).sort((a, b) => a.versao - b.versao);
  assert.ok(arquivos.length > 0, 'Nenhuma migration encontrada.');
  arquivos.forEach((arquivo, i) => assert.equal(arquivo.versao, i + 1, 'Migrations ausentes ou duplicadas.'));
  return arquivos;
}

export function argumentosValidos(args) {
  assert.equal(args[0], '--executar', 'Use --executar para criar um cluster descartável.');
  assert.equal(args[1], '--bin', 'Informe --bin com os executáveis PostgreSQL.');
  assert.equal(args.length, 3, 'Somente --executar --bin DIRETORIO são aceitos.');
  const bin = resolve(args[2]);
  for (const nome of ['initdb', 'pg_ctl', 'psql', 'pg_dump', 'pg_restore']) {
    assert.ok(existsSync(join(bin, nome + (process.platform === 'win32' ? '.exe' : ''))), `Ferramenta ausente: ${nome}.`);
  }
  return bin;
}

async function portaLivre() {
  const servidor = createServer();
  await new Promise((ok, falha) => { servidor.once('error', falha); servidor.listen(0, '127.0.0.1', ok); });
  const porta = servidor.address().port;
  await new Promise((ok, falha) => servidor.close(erro => erro ? falha(erro) : ok()));
  return porta;
}

export async function ensaiar(bin) {
  const inicio = performance.now();
  const migrations = migrationsPublicadas();
  const porta = await portaLivre();
  const pasta = mkdtempSync(join(tmpdir(), 'biblioteca-restore-'));
  const dados = join(pasta, 'cluster');
  const senhaArquivo = join(pasta, 'senha-sintetica');
  const dump = join(pasta, 'ensaio.dump');
  // Nunca herda host, serviço, senha, opções ou diretório de dados PostgreSQL do operador.
  const env = Object.fromEntries(Object.entries(process.env).filter(([nome]) => !/^PG/i.test(nome)));
  env.PGPASSWORD = randomBytes(32).toString('hex');
  env.PGCONNECT_TIMEOUT = '5';
  env.PGCLIENTENCODING = 'UTF8';
  env.PGOPTIONS = '-c statement_timeout=10000 -c lock_timeout=5000';
  const conexao = ['--host=127.0.0.1', `--port=${porta}`, '--username=biblioteca_restore', '--no-password'];
  let clusterInicializado = false;
  let limparArquivos = true;
  let fase = 'preparação';
  let senhasPapeis;
  const executar = (ferramenta, args, { input, timeout = 30_000, aceitarFalha = false, papel } = {}) => {
    const resultado = spawnSync(join(bin, ferramenta + (process.platform === 'win32' ? '.exe' : '')), args, {
      env: papel ? { ...env, PGPASSWORD: senhasPapeis[papeisEnsaio[papel]] } : env, input, encoding: 'utf8', timeout, maxBuffer: 8 * 1024 * 1024, windowsHide: true,
      // O servidor iniciado por pg_ctl não pode herdar os pipes do processo Node no Windows.
      stdio: ferramenta === 'pg_ctl' ? 'ignore' : 'pipe',
    });
    if (resultado.error || (!aceitarFalha && resultado.status !== 0)) {
      // Não publicar stdout/stderr dos clientes, ambiente ou linha de comando.
      throw new Error(`Falha no ensaio: ${fase} (${ferramenta}, status ${resultado.status ?? 'indisponível'}).`);
    }
    return resultado;
  };
  const sql = (banco, consulta, aceitarFalha = false) => executar('psql', [
    ...conexao, `--dbname=${banco}`, '-X', '-q', '-t', '-A', '-v', 'ON_ERROR_STOP=1',
  ], { input: consulta, aceitarFalha }).stdout.trim();
  const conexaoComo = papel => conexao.map(arg => arg.startsWith('--username=') ? `--username=${papeisEnsaio[papel]}` : arg);
  const sqlComo = (papel, banco, consulta, aceitarFalha = false) => {
    const resultado = executar('psql', [...conexaoComo(papel), `--dbname=${banco}`, '-X', '-q', '-t', '-A', '-v', 'ON_ERROR_STOP=1', '-v', 'VERBOSITY=sqlstate'],
      { input: consulta, aceitarFalha, papel });
    return aceitarFalha ? resultado : resultado.stdout.trim();
  };
  const sqlMigracao = (banco, consulta) => sqlComo('migracao', banco, consulta);
  const pararELimpar = () => {
    if (clusterInicializado) {
      const status = executar('pg_ctl', ['-D', dados, 'status'], { aceitarFalha: true });
      if (status.status === 0) {
        const parada = executar('pg_ctl', ['-D', dados, '-m', 'fast', '-w', '-t', '15', 'stop'], { aceitarFalha: true, timeout: 20_000 });
        limparArquivos = parada.status === 0;
      } else limparArquivos = status.status === 3;
    }
    if (!limparArquivos) throw new Error(`Não foi possível confirmar a parada; temporário preservado: ${pasta}`);
    // Alvo exato criado pelo próprio ensaio, nunca um diretório informado pelo usuário.
    assert.equal(dirname(resolve(pasta)), resolve(tmpdir()));
    assert.match(basename(pasta), /^biblioteca-restore-/);
    rmSync(pasta, { recursive: true, force: true });
  };
  const interromper = () => { try { pararELimpar(); } finally { process.exitCode = 1; } };
  process.once('SIGINT', interromper);
  process.once('SIGTERM', interromper);
  try {
    writeFileSync(senhaArquivo, env.PGPASSWORD + '\n', { mode: 0o600 });
    fase = 'initdb';
    executar('initdb', ['-D', dados, '-U', 'biblioteca_restore', '--auth=scram-sha-256', '--encoding=UTF8', '--no-locale', `--pwfile=${senhaArquivo}`], { timeout: 90_000 });
    clusterInicializado = true;
    rmSync(senhaArquivo);
    fase = 'startup isolado';
    executar('pg_ctl', ['-D', dados, '-l', join(pasta, 'postgres.log'), '-o', `-h 127.0.0.1 -p ${porta} -c unix_socket_directories=`, '-w', '-t', '30', 'start'], { timeout: 40_000 });
    assert.equal(sql('postgres', 'SHOW listen_addresses;'), '127.0.0.1');
    assert.equal(sql('postgres', 'SHOW unix_socket_directories;'), '');
    sql('postgres', 'CREATE DATABASE ensaio_origem; CREATE DATABASE ensaio_restaurado; CREATE DATABASE ensaio_negativo;');
    senhasPapeis = prepararPapeis(sql);
    for (const arquivo of migrations) {
      fase = `SQL V${arquivo.versao}`;
      sqlMigracao('ensaio_origem', readFileSync(arquivo.caminho, 'utf8'));
      if (arquivo.versao === 1) sqlMigracao('ensaio_origem', readFileSync(new URL('./fixtures/recuperacao-postgres.sql', import.meta.url), 'utf8'));
    }
    fase = 'dados atuais do ensaio';
    sqlMigracao('ensaio_origem', readFileSync(new URL('./fixtures/recuperacao-postgres-atual.sql', import.meta.url), 'utf8'));
    const medir = banco => {
      const tabelas = JSON.parse(sql(banco, `SELECT json_agg(tablename ORDER BY tablename) FROM pg_tables WHERE schemaname='public';`));
      const registros = Object.fromEntries(tabelas.map(tabela => [tabela, sql(banco,
        `SELECT COALESCE(jsonb_agg(to_jsonb(t) ORDER BY to_jsonb(t)::text), '[]') FROM public.${citar(tabela)} t;`)]));
      const sequencias = JSON.parse(sql(banco, `SELECT json_agg(sequencename ORDER BY sequencename) FROM pg_sequences WHERE schemaname='public';`));
      return { tabelas, registros,
        colunas: sql(banco, `SELECT jsonb_agg(row(table_name,column_name,ordinal_position,is_nullable,data_type,udt_schema,udt_name,
          character_maximum_length,numeric_precision,numeric_scale,column_default,is_identity,identity_generation,is_generated,generation_expression)
          ORDER BY table_name,ordinal_position) FROM information_schema.columns WHERE table_schema='public';`),
        configuracaoSequencias: sql(banco, `SELECT jsonb_agg(row(sequencename,data_type::text,start_value,min_value,max_value,increment_by,cycle,cache_size)
          ORDER BY sequencename) FROM pg_sequences WHERE schemaname='public';`),
        sequencias: Object.fromEntries(sequencias.map(nome => [nome, sql(banco, `SELECT last_value, is_called FROM public.${citar(nome)};`)])),
        // O deparser pode distribuir casts em arrays durante dump/restore (PG18).
        // Reparsear CHECKs em tabelas temporárias normaliza ambos os lados sem apagar
        // operadores/tipos ou enfraquecer a comparação das expressões.
        constraints: sql(banco, `CREATE TEMP TABLE checks_canon (tabela text, nome text, definicao text);
          DO $$ DECLARE c record; BEGIN
            FOR c IN SELECT t.relname, x.conname, pg_get_constraintdef(x.oid) AS definicao
              FROM pg_constraint x JOIN pg_class t ON t.oid=x.conrelid JOIN pg_namespace n ON n.oid=t.relnamespace
              WHERE n.nspname='public' AND x.contype='c' LOOP
              EXECUTE format('CREATE TEMP TABLE check_ensaio (LIKE public.%I)', c.relname);
              EXECUTE format('ALTER TABLE check_ensaio ADD CONSTRAINT %I %s', c.conname, c.definicao);
              INSERT INTO checks_canon SELECT c.relname, c.conname, pg_get_constraintdef(x.oid)
                FROM pg_constraint x WHERE x.conrelid='pg_temp.check_ensaio'::regclass AND x.conname=c.conname;
              DROP TABLE check_ensaio;
            END LOOP;
          END $$;
          SELECT jsonb_agg(row(tabela,nome,definicao) ORDER BY tabela,nome) FROM (
            SELECT t.relname AS tabela,c.conname AS nome,pg_get_constraintdef(c.oid) AS definicao
              FROM pg_constraint c JOIN pg_class t ON t.oid=c.conrelid JOIN pg_namespace n ON n.oid=t.relnamespace
              WHERE n.nspname='public' AND c.contype<>'c'
            UNION ALL SELECT tabela,nome,definicao FROM checks_canon) x;`),
        indices: sql(banco, `SELECT jsonb_agg(row(tablename,indexname,indexdef) ORDER BY tablename,indexname) FROM pg_indexes WHERE schemaname='public';`),
      };
    };
    fase = 'permissões dos papéis';
    const tabelasRuntime = JSON.parse(sql('ensaio_origem', "SELECT json_agg(tablename ORDER BY tablename) FROM pg_tables WHERE schemaname='public';"));
    concederRuntime(sqlMigracao, tabelasRuntime);
    const privilegios = verificarPapeis(sqlComo, sqlMigracao, sql);
    const proximoUsuario = sql('ensaio_origem', 'SELECT last_value + CASE WHEN is_called THEN 1 ELSE 0 END FROM usuarios_id_seq;');
    fase = 'inventário anterior';
    const antes = medir('ensaio_origem');
    fase = 'dump privado';
    const inicioDump = performance.now();
    executar('pg_dump', [...conexaoComo('backup'), '--dbname=ensaio_origem', '--format=custom', '--no-owner', '--no-privileges', `--file=${dump}`], { papel: 'backup' });
    const dumpMs = performance.now() - inicioDump;
    const bytesDump = readFileSync(dump);
    assert.ok(bytesDump.length > 0, 'Dump vazio.');
    fase = 'restauração';
    const inicioRestore = performance.now();
    executar('pg_restore', [...conexaoComo('migracao'), '--dbname=ensaio_restaurado', '--exit-on-error', '--single-transaction', '--no-owner', '--no-privileges', dump], { papel: 'migracao' });
    const restoreMs = performance.now() - inicioRestore;
    fase = 'comparação de dados e schema';
    const depois = medir('ensaio_restaurado');
    for (const categoria of Object.keys(antes)) {
      if (JSON.stringify(depois[categoria]) === JSON.stringify(antes[categoria])) continue;
      throw new Error(`Divergência de ${categoria} após restauração.`);
    }
    assert.equal(sql('ensaio_restaurado', `SELECT count(*) FROM emprestimos e JOIN reservas r ON r.id=e.reserva_id
      JOIN usuario_biblioteca v ON v.usuario_id=e.usuario_id AND v.biblioteca_id=e.biblioteca_id
      JOIN exemplares x ON x.id=e.exemplar_id AND x.biblioteca_id=e.biblioteca_id;`), '1');
    assert.match(sql('ensaio_restaurado', 'SELECT descricao FROM obras WHERE id=1;'), /acentuação preservada/);
    fase = 'restrições após restore';
    // Os erros esperados são capturados por SQLSTATE. Outro erro ou aceitação indevida faz o teste falhar.
    sql('ensaio_restaurado', `DO $$ BEGIN
      BEGIN UPDATE usuarios SET email='leitor@example.invalid' WHERE id=2; RAISE EXCEPTION 'Duplicidade aceita'; EXCEPTION WHEN unique_violation THEN NULL; END;
      BEGIN UPDATE preferencias_portal_usuario SET tema='OUTRO' WHERE usuario_id=1; RAISE EXCEPTION 'Tema inválido aceito'; EXCEPTION WHEN check_violation THEN NULL; END;
      BEGIN UPDATE engajamento_sessoes SET segundos=-1; RAISE EXCEPTION 'Tempo negativo aceito'; EXCEPTION WHEN check_violation THEN NULL; END;
      BEGIN UPDATE solicitacao_biblioteca_horarios SET fim=inicio; RAISE EXCEPTION 'Horário inválido aceito'; EXCEPTION WHEN check_violation THEN NULL; END;
      BEGIN INSERT INTO solicitacoes_criacao_biblioteca
        (id, solicitante_id, chave_envio, nome, visibilidade, descricao, pais, cidade, regiao, endereco, criado_em)
        SELECT '00000000-0000-4000-8000-000000000003'::uuid, solicitante_id, '00000000-0000-4000-8000-000000000003'::uuid, nome, visibilidade, descricao, pais, cidade, regiao, endereco, criado_em
          FROM solicitacoes_criacao_biblioteca;
        RAISE EXCEPTION 'Pedido duplicado aceito'; EXCEPTION WHEN unique_violation THEN NULL; END;
      BEGIN UPDATE solicitacoes_criacao_biblioteca SET pendencia=null; RAISE EXCEPTION 'Estado inconsistente aceito'; EXCEPTION WHEN check_violation THEN NULL; END;
      BEGIN INSERT INTO imagens_biblioteca (id,solicitacao_id,conteudo)
        VALUES ('00000000-0000-4000-8000-000000000004','00000000-0000-4000-8000-000000000002',decode(repeat('00',524289),'hex'));
        RAISE EXCEPTION 'Imagem acima do limite aceita'; EXCEPTION WHEN check_violation THEN NULL; END;
      INSERT INTO bibliotecas (nome,slug,ativa,criado_em,atualizado_em) VALUES ('Ensaio 2','ensaio-2',TRUE,now(),now());
      BEGIN UPDATE emprestimos SET biblioteca_id=(SELECT id FROM bibliotecas WHERE slug='ensaio-2'); RAISE EXCEPTION 'Vínculo cruzado aceito'; EXCEPTION WHEN foreign_key_violation THEN NULL; END;
    END $$;`);
    assert.equal(sql('ensaio_restaurado', `INSERT INTO usuarios (nome_usuario,email,senha,perfil,ativo,criado_em,atualizado_em)
      VALUES ('Novo Ensaio','novo@example.invalid','nao-autenticavel','LEITOR',TRUE,now(),now()) RETURNING id;`), proximoUsuario);
    // Dumps sem ACL não restauram os grants do runtime. Reaplicá-los é uma etapa explícita.
    assert.equal(sqlComo('runtime', 'ensaio_restaurado', 'SELECT count(*) FROM usuarios;', true).status, 3);
    concederRuntime(sqlMigracao, tabelasRuntime, 'ensaio_restaurado');
    assert.equal(sqlComo('runtime', 'ensaio_restaurado', 'SELECT count(*) FROM usuarios;'), '3');
    fase = 'dump truncado';
    const truncado = join(pasta, 'truncado.dump');
    writeFileSync(truncado, bytesDump.subarray(0, Math.floor(bytesDump.length / 2)));
    const falha = executar('pg_restore', [...conexaoComo('migracao'), '--dbname=ensaio_negativo', '--exit-on-error', '--single-transaction', '--no-owner', '--no-privileges', truncado], { aceitarFalha: true, papel: 'migracao' });
    assert.notEqual(falha.status, 0, 'Dump truncado foi aceito.');
    assert.equal(sql('ensaio_negativo', `SELECT count(*) FROM pg_tables WHERE schemaname='public';`), '0', 'Restore inválido deixou tabelas parciais.');
    return { resultado: 'aprovado', escopo: 'cluster descartável com dados fictícios; SQL das migrations, sem execução Flyway/JPA',
      postgres: executar('psql', ['--version']).stdout.trim(), privilegios, migrations: migrations.map(arquivo => ({
        versao: arquivo.versao, arquivo: arquivo.caminho.substring(raiz.length).replaceAll('\\', '/'), sha256: sha256(readFileSync(arquivo.caminho)),
      })), tabelasComparadas: antes.tabelas.length, sequenciasComparadas: Object.keys(antes.sequencias).length,
      registrosPorTabela: Object.fromEntries(Object.entries(antes.registros).map(([tabela, json]) => [tabela, JSON.parse(json).length])),
      dumpBytes: bytesDump.length, dumpSha256: sha256(bytesDump), dadosSha256: sha256(JSON.stringify(antes)),
      validacoes: ['dados de todas as tabelas', 'colunas e tipos', 'sequências e suas configurações', 'constraints', 'índices', 'vínculos da circulação',
        'unicidade de e-mail', 'CHECK de tema', 'tempo de uso não negativo', 'horário válido de pedido', 'unicidade de pedido por conta', 'recusa entre bibliotecas', 'novo ID após restore', 'dump truncado recusado sem tabelas parciais'],
      dumpMs: Math.round(dumpMs), restoreMs: Math.round(restoreMs), duracaoMs: Math.round(performance.now() - inicio) };
  } finally {
    process.removeListener('SIGINT', interromper);
    process.removeListener('SIGTERM', interromper);
    pararELimpar();
  }
}

if (process.argv[1] && resolve(process.argv[1]) === fileURLToPath(import.meta.url)) {
  try { console.log(JSON.stringify(await ensaiar(argumentosValidos(process.argv.slice(2))), null, 2)); }
  catch (erro) { console.error(erro.message); process.exitCode = 1; }
}
