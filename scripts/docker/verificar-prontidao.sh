#!/bin/sh
# Executado dentro da imagem; usa wget/grep já presentes no runtime Alpine.
# Consulta rotas locais, sem baixar recursos embutidos nem enviar credenciais.
set -eu

for rota in /portal /portal/bibliotecas /portal/suporte /login /cadastro; do
  if ! pagina=$(wget -q -Y off -T 10 -O - "http://127.0.0.1:8080$rota"); then
    echo "Prontidão HTTP recusada: $rota" >&2
    exit 1
  fi
  if ! printf '%s' "$pagina" | grep -qi '</html>'; then
    echo "Prontidão recusada por HTML incompleto: $rota" >&2
    exit 1
  fi
done
echo 'Prontidão confirmada: HTML completo nas cinco rotas públicas.'
