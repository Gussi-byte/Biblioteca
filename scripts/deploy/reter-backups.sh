#!/usr/bin/env bash
set -Eeuo pipefail
if [[ ! ${BACKUP_RETENTION_DAYS:-} =~ ^[1-9][0-9]{0,3}$ ]] ||
   [[ ${BACKUP_DRY_RUN:-} != true && ${BACKUP_DRY_RUN:-} != false ]]; then
  echo 'Retenção exige 1 a 9999 dias e dry_run true/false.' >&2
  exit 1
fi
DIRETORIO_BACKUP=${BACKUP_DIRECTORY:?Diretório de backup obrigatório}
if [[ $DIRETORIO_BACKUP != /*/backups || -L $DIRETORIO_BACKUP ]]; then
  echo 'Diretório de backup inválido ou link simbólico; exclusão bloqueada.' >&2
  exit 1
fi
if [[ ! -d $DIRETORIO_BACKUP ]]; then
  echo "Diretório de backups ainda não existe; nada a remover."
  exit 0
fi

# Também recusa links em ancestrais e caminhos com componentes normalizáveis.
# Validar só o último diretório permitiria alcançar outro local por um atalho.
diretorio_fisico=$(realpath -e -- "$DIRETORIO_BACKUP") || {
  echo 'Não foi possível validar o diretório físico de backups; exclusão bloqueada.' >&2
  exit 1
}
if [[ $diretorio_fisico != "$DIRETORIO_BACKUP" ]]; then
  echo 'O diretório de backups deve ser canônico e não conter links; exclusão bloqueada.' >&2
  exit 1
fi

# Preserva no mínimo os três dumps não vazios mais recentes,
# mesmo se todos ultrapassarem o prazo. Não comprova restauração.
padrao='.*/biblioteca_pre_flyway_[A-Za-z0-9_-]+[.]dump'
inventario=$(find "$DIRETORIO_BACKUP" -regextype posix-extended -maxdepth 1 -type f \
  -regex "$padrao" ! -empty -printf '%T@ %f\n' | sort -nr)
preservados=()
while IFS= read -r entrada; do
  [[ -n $entrada ]] || continue
  preservados+=("${entrada#* }")
  [[ ${#preservados[@]} -lt 3 ]] || break
done <<< "$inventario"

expirados=$(find "$DIRETORIO_BACKUP" -regextype posix-extended -maxdepth 1 -type f \
  -regex "$padrao" -mmin "+$((BACKUP_RETENTION_DAYS * 1440))" -printf '%f\n')
candidatos=0
while IFS= read -r nome_expirado; do
  [[ -n $nome_expirado ]] || continue
  candidato="$DIRETORIO_BACKUP/$nome_expirado"
  manter=false
  for nome in "${preservados[@]}"; do
    if [[ ${candidato##*/} == "$nome" ]]; then manter=true; break; fi
  done
  if [[ $manter == true ]]; then continue; fi
  candidatos=$((candidatos + 1))
  if [[ $BACKUP_DRY_RUN == false ]]; then
    [[ -f $candidato && ! -L $candidato ]] || exit 1
    rm -- "$candidato"
  fi
done <<< "$expirados"
echo "Retenção: dry_run=$BACKUP_DRY_RUN; candidatos=$candidatos; mínimo preservado=${#preservados[@]}."
