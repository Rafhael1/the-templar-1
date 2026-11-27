# V - A travessia da Anatólia

**1097.** Após Dorileia, calor, escassez e perdas de animais desgastam a expedição. A fase transforma
essas dificuldades em sobrevivência e decisões de transporte. Os números, a tempestade e as decisões
são uma composição de gameplay, sem pretensão de reproduzir um episódio específico documentado.

## Percurso e identidade

Mapa de 11.648 × 544 pixels: partida entre montanhas ocres, bifurcação, planalto com cisterna,
acampamento da caravana e tempestade final até o abrigo rochoso. As rotas alta (Y=192) e baixa (Y=64)
se sobrepõem entre X=1280 e 3520 e voltam a se encontrar. O mapa tem doze inimigos, incluindo um arqueiro na trilha
alta, um lanceiro no leito seco,
um guarda na cisterna elevada e dois encontros na tempestade.

A arte é pixel art própria e reproduzível: montanhas, povoado, tendas, toldos verdes, cisternas,
mulas com alforjes e mantas, maca presa ao arreio e oásis entre rochas. As mulas têm seis poses de marcha
com passos alternados. Cada mula tem posição própria e acompanha a marcha subindo degraus e passando sob plataformas com
espaço suficiente. Depois da perda dos animais, a caravana passa a mostrar dois animais e a carga escolhida. O gerador
`tools/generate_anatolia.py`
usará sempre a mesma semente e não altera recursos de fases anteriores.

## Decisões

A marcha pausa ao alcançar os pontos de decisão. O jogador compara dois cartões com as reservas atuais e confirma com o
mouse ou com 1/2.
As consequências aplicam-se uma única vez, e a saída exige as três decisões.

| Parada             | Opção 1                                                                  | Opção 2                                                                                 |
|--------------------|--------------------------------------------------------------------------|-----------------------------------------------------------------------------------------|
| X=1728, rota       | Trilha alta: -14 água, -24 comida, -10 calor; acesso ao patamar superior | Leito seco: -28 água, -10 comida, +18 calor; caminho inferior                           |
| X=4352, água       | Batedores: -18 comida, +36 água, -15 calor                               | Conservar rações, sem reposição imediata; subir à cisterna guardada se precisar de água |
| X=6208, transporte | Após perder 2 animais: transportar 6 feridos e 2 volumes; velocidade 85% | Transportar 2 feridos e 6 volumes; velocidade 100%                                      |

Restam oito lugares de carga após a perda dos animais. Os feridos sem transporte seguem com a
retaguarda; o resultado final se refere à caravana do jogador e não declara a morte dessas pessoas.

## Sobrevivência legível

Valores iniciais: água 72, comida 78 e calor 12; limites 0 a 100. Andando, o consumo é 0,42 água/s e
0,20 comida/s; parado, 0,18 água/s e 0,08 comida/s. A sombra reduz calor em 8/s; o sol acrescenta 1/s e
a tempestade, 6,5/s. As cisternas acrescentam 10 água/s, além do consumo normal. Seus toldos também
oferecem sombra. Pare junto à água para reabastecer completamente.

O painel inferior mostra os três recursos e a carga. A partir de calor 80, há aviso para buscar sombra.
Calor 100, água 0 ou comida 0 iniciam uma contagem visível de cinco segundos antes de cada coração
perdido. O aviso identifica insolação, desidratação ou fome; os acertos têm som e flash, e sua causa
aparece também na tela de morte. Recuperar a condição segura zera a contagem.

## Checkpoint e conclusão

X=7808: o acampamento restaura vida e especiais, acrescenta 20 de água e 12 de comida e zera calor e contagem. Salva a
rota, as decisões, os animais e a distribuição da carga. Morrer depois dele restaura
esse estado; morrer antes reinicia a logística da fase. Reentrar no checkpoint mantém a regra geral de
recarga de especiais, sem repetir o reabastecimento de rações.

A tempestade ocupa X=8064–10112; toldos e bandeiras verdes indicam o caminho. O abrigo começa em
X=10112, e alcançar a saída em X=11264 conclui a fase. Cada dano ambiental na tempestade envia um dos feridos com a
retaguarda. O desfecho
informa feridos e equipamentos entregues, evacuações e quantos receberam tratamento. Cada tratamento usa oito unidades
de água e seis de comida do estoque que chegou ao abrigo. A continuação e o salvamento usam o progresso normal da
campanha.

## Verificação

Testes cobrem custos, posições das rotas, pausa de escolhas, oito combinações de decisões, perigo
com aviso antes do dano, recuperação em cisterna, checkpoint, retorno após morte e bloqueio de saída
antes das escolhas. O smoke test de desktop percorre a fase com combate ativo, confirma escolhas pela interface e
registra as decisões, a tempestade, o abrigo e o resultado.
