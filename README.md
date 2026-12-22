# Parasite Assistant: Terror

Mod Forge para Minecraft 1.20.1, compilado para Forge 47.4.28 e Java 17. Não precisa do Netherite Supremo: a textura do ParasitePlayer está incluída no próprio mod.

## Recursos

- O assistente nasce ao lado do jogador quando ele entra no mundo e renasce alguns segundos depois de morrer (não nasce outro quando o jogador renasce).
- Aparência de jogador, com o nome visível `parasite_player`. Continua sendo uma entidade própria do mod.
- Uma barra na lateral da tela mostra o humor de -100 a 100.
- Protege o dono contra qualquer mob que o ataque. No modo assistente, não escolhe jogadores como alvos.
- Humor abaixo de -30 ativa o modo terror: o assistente pode atacar jogadores e provocar explosões de blocos perto do dono.
- Se um jogador matar o assistente, o humor cai 35 pontos; o humor persiste quando ele renasce.
- Ferir aldeões, vendedores ambulantes ou golens de ferro próximos reduz o humor em 25 pontos.
- O item **Adam Sandler Photo** usa a imagem fornecida. Clique com ele no assistente para acalmá-lo e recuperar 35 pontos de humor.
- No chat, mencione `parasite_player` e diga `construir casa` para pedir uma casinha de madeira. Ele também responde a pedidos de humor, seguir, esperar e cumprimentos.

## TV e controle

- **TV** (bloco, modelo e textura próprios): dá **+3 de humor** ao assistente a cada 2 minutos, se ele estiver a até 24 blocos e a TV estiver ligada. Não funciona em humor -100 (travado). Receita: ferro ferro ferro / ferro vidro ferro / ferro pó de redstone ferro.
- **Controle da TV**: clique numa TV para ligar/desligar; clicando no ar liga/desliga a TV mais próxima (16 blocos). Receita: lingote de ferro + pó de redstone + botão de pedra (sem forma).

## Menu do parasite_player

Clique com o **botão direito** no parasite_player (sendo o dono) para abrir o menu. O botão esquerdo continua atacando normalmente. No modo terror o menu não abre (use a foto do Adam Sandler).

1. **Dar item aleatório**: mostra a chance de vir um item OP (2% com humor -100, 26% com 0, 50% com 100). Tempo de espera de 10 s.
2. **Coletar**: escolha minérios ou madeira. Ele procura perto de você, quebra os blocos e guarda os itens. Quando termina (ou enche), leva tudo até um baú ou barril num raio de 16 blocos; sem baú, larga os itens aos seus pés.
3. **Construir casa**: casa de terra ou casa de madeira (base de pedra, porta, teto de tronco com cerca).

- **Conversar**: no menu, escolha uma de 7 perguntas (ator favorito, origem do nome, série, por que é poderoso, animação, pillagers, villager favorito) e ele responde no chat. A janela fecha ao perguntar.

## Atividades enquanto descansa

Quando você manda ele **Descansar**, ele aproveita para (se o mobGriefing estiver ligado):

- Fazer uma **plantaçãozinha** 3x3 (água no meio, trigo, cenoura e batata) perto dele e colher/replantar o que amadurecer.
- Fazer um **cercado** 5x5 de cerca de carvalho e levar vacas, porcos, ovelhas e galinhas próximos para dentro; depois fecha o vão.
- Oferecer um **dente-de-leão** a aldeões (chance menor) e ao vendedor ambulante (chance maior), igual o iron golem. Se ele mostrar a flor para um **iron golem**, o golem mostra a flor de volta.

## Transformação (Stalker)

Ao chegar em **-100 de humor** o assistente se transforma no **Stalker** (para sempre naquele mundo; ele solta os itens que tinha):

- 670 de vida, 80 de dano, velocidade ~3x a do cavalo mais rápido, corpo magro e alto, um olho vermelho e boca grande com dentes e mandíbula que abre (peças do modelo, não só textura), braços e pernas finos e retorcidos.
- Mesmas habilidades (agarrar com golpes que ignoram armadura, colocar e quebrar blocos, abrir portas, nadar, 15% menos dano, imune a projéteis e veneno), mas **quebra blocos na força bruta**, corre muito e **não puxa** o jogador.
- Ele **persegue** o jogador de longe, observando de longe, e corre até o jogador se ele chegar perto (18 blocos) ou o ferir.
- Depois da transformação, **pillagers e variantes** (pillager, vindicator, evoker, illusioner, ravager) param de surgir naturalmente, e as **vilas ficam abandonadas**: os aldeões perto do jogador viram zumbis aldeões.
- **Spider Stalker** (variante, 25% de chance na transformação): igual ao Stalker, mas com tórax, abdômen e 8 patas de aranha no lugar da cintura e das pernas. Escala paredes, **não coloca blocos** e solta **teia** no jogador (teias temporárias no lugar dele e lentidão).
- Quando um stalker **mata o jogador, ele some**. Depois da transformação, stalkers **surgem sozinhos** até que um deles seja **morto**: um para **stalkear** o jogador a cada **5 a 15 minutos** (a 40-56 blocos) e outro para **atacar** a cada **7 a 20 minutos** (a 28-40 blocos, já indo atrás dele; se já houver um stalker por perto, ele é que parte para o ataque).
- **Diagnóstico** (precisa ser operador): `/stalkerevent status` mostra se os surgimentos estão ativos e quanto falta; `/stalkerevent enable` ativa (stalkear em 30 s, atacar em 60 s); `/stalkerevent stalk` e `/stalkerevent attack` forçam o surgimento agora. Os surgimentos só começam depois da transformação do assistente (um stalker criado com `/summon` não conta) e param se um stalker morrer.
- **Stalker caído**: quando um **jogador** o mata, ele cai no chão (com 5% da vida, imóvel e invulnerável). Clique com o botão direito nele: **1. Finalizar** (ele morre de verdade, como antes: os surgimentos param) ou **2. Perdoar** (ele volta a ser o assistente, com humor 0; os stalkers param de surgir e o assistente pode existir de novo). Depois de perdoado, ele pede desculpas: **1. Desculpar** (tudo continua igual) ou **2. Não** (humor -10). Se você fechar a tela, clique no assistente para ver a pergunta de novo.
- **Mundo corrompido**: enquanto o assistente está em modo terror (ou já virou stalker), o mundo se corrompe aos poucos (20 min até o máximo; se o terror acaba, ele se recupera devagar). Blocos e itens vão perdendo a cor e ficando pretos (menos ferro, diamante e netherite); mobs ganham uma camada preta, ficam mais magros, esticados e tortos, mais fortes (dano, vida e velocidade), e seus sons de ferido/ambiente/morte são trocados e ficam graves.
- **Mobs corrompidos** só querem atacar o jogador (até pacíficos e neutros, que ganham um ataque corpo a corpo) e causam até o triplo de dano.
- **Água negra**: no modo terror, a água vira um líquido preto que puxa para o fundo e dá dano (e volta ao normal quando o terror acaba). Perto dele, uma mão preta sai do líquido, puxa o jogador e o machuca.
- **Mobs corrompidos** também escalam paredes e quebram blocos só quando uma parede os impede de chegar ao jogador (com mobGriefing). Esqueletos corrompidos vêm montados em um cavalo esqueleto ou aranha, e suas flechas seguem o jogador e causam 15 de dano.
- **Stalker mais estável**: persegue em linha reta até o jogador (sem caminhos, sem girar), coloca blocos bem mais rápido, sobe construindo escada/coluna e faz pontes devagar, e dá um golpe quando chega a 4 blocos.
- **Kit inicial**: ao entrar num mundo pela primeira vez você ganha o manual em inglês, o manual em português e a Adam Sandler Photo.
- **Entregas**: ao conseguir armadura de ferro (e nos outros passos da missão), o assistente se teletransporta até você, mesmo de outra dimensão, e entrega os itens, incluindo uma picareta de diamante de brinde. Continua exigindo humor acima de 69.
- **Aliados**: mobs corrompidos e stalkers só atacam o jogador (nunca golens, aldeões ou uns aos outros, sem fogo amigo) e se ajudam: quando um enfrenta o jogador, os aliados a até 48 blocos também o atacam.
- **Modo terror** (o mundo só se corrompe depois que o assistente vira stalker): ao se transformar ele diz "Vamos ver se você consegue jogar com o mundo corrompendo e a dificuldade aumentando", fica te provocando no chat, e os inventários ficam pichados com xingamentos em inglês (sem palavrões). Depois de -75 de humor, as perdas de humor são triplicadas, então é bem mais fácil chegar a -100.
- **Paranoia** (modo terror, cresce até o 15º dia de jogo desde a transformação): sons estranhos atrás de você, silêncios repentinos, mensagens invertidas no chat, blocos (e tochas) sumindo abaixo da camada 60, mudanças bruscas de horário, estruturas que surgem do nada (pilar de blackstone ou porta solitária) com placas que contam a história em pistas, ele contando que ficou ao lado da sua cama, passos enquanto você minera e, perto do fim, perseguições. O stalker avisa com batimentos antes de ser visto.
- **Mundo morto**: a água vira líquido negro rapidamente (por chunks ao redor do jogador, um rio inteiro em poucos minutos), a terra e a grama viram terra infertil (coarse dirt, não volta quando o terror acaba) e as árvores perdem as folhas, só que bem devagar nas chunks já existentes. Chunks novas (recém-geradas) já nascem corrompidas. Mobs já carregados também se corrompem quando o nível sobe. Esqueletos surgem 4 vezes menos. Conquista **Bullseye**: ser morto por um esqueleto corrompido.
- **Creepers**: a explosão é 5 vezes maior (raio 15; carregado, 30).
- **Sons** (Stalker e Spider Stalker): grunhido aleatório parado, som de ferido, de morte, grito ao começar a atacar e o som de observar enquanto te stalkeia. Os arquivos `idle3`, `idle4`, `scream2` e `scream4` eram silenciosos e ficaram de fora.
- Para testar: `/summon parasiteassistant:stalker` ou `/summon parasiteassistant:spider_stalker`.

## Espada Suprema e armadura de netherite

- **Espada Suprema** (nome roxo/épico): receita sem forma com uma espada de netherite, uma de ferro e uma de diamante. 80 de dano, 5000 de durabilidade, e quem a segura na mão ganha **Resistência III** e **Força II** (a Força soma +6 de dano).
- **Armadura de netherite**: cada peça reduz 18,75% do dano, e o conjunto completo reduz **75%** (além da proteção normal). Não anula dano, só reduz.

## Missão do netherite

Com o humor acima de 69 e o assistente por perto, ele guia você (cada passo é entregue uma vez):

1. Ao conseguir uma **peça de armadura de ferro**: ele dropa **15 obsidianas, um isqueiro e a Bússola do Nether**.
2. **Bússola do Nether**: na mão, mostra na tela a distância até o detrito ancestral mais próximo e **faz todos os detritos ancestrais por perto brilharem** (contorno laranja pulsante, visível através dos blocos; só os já carregados, até ~48 blocos).
3. Ao conseguir um **lingote de netherite**: ele dropa **7 moldes de melhoria de netherite** e pede **dois blocos de netherite**.
4. Ao fazer os 2 blocos: pede para esquentar na **fornalha**. O bloco de netherite vira **Netherite Líquido** (item que, colocado, vira o fluido).
5. Pegue o fluido com um **balde** e **clique no assistente com o balde**: ele vira a **versão de netherite** (textura nova, 1100 de vida, 70 de dano, armadura 20 e resistência a knockback, 25% menos dano, imune a fogo/lava, humor 100, sem cansaço e raramente perde humor).

## Tecla K

A tecla **K** (configurável em Controles > Parasite Assistant) teletransporta o assistente para perto de você, mesmo de outra dimensão (não funciona se ele estiver em modo terror).

## Inventário e arco

- No menu (clique direito), **Inventário** abre uma tela com 4 slots de armadura, mão principal, mão secundária e o estoque (9 slots). O que ele veste aparece no corpo, a armadura conta como defesa e as armas dão dano. Ele mantém tudo (armadura, mãos e estoque) quando morre e volta com os itens.
- Com um **arco** na mão principal ele atira em quem ataca (monstros perto de você; em você, no modo terror) de qualquer distância até 28 blocos, com o arco em qualquer uma das mãos. Ele também ataca monstros que você bater. A flecha **persegue o alvo** (nunca erra), é sempre **crítica** e usa Força, Impacto e Chama do arco. Flechas são infinitas.

## Atributos e habilidades

- **550 de vida** e **45 de dano**. Recebe 15% a menos de dano. Imune a projéteis e veneno.
- Puxa o oponente e, quando ele chega perto, **agarra** e acerta vários golpes seguidos que **ignoram armadura**. Também coloca blocos (ponte/escada) e quebra blocos para alcançá-lo (respeita a regra mobGriefing), abre portas e nada.
- Pode comer comida (clique direito segurando comida): cura e ganha +7 de humor.
- No menu há a opção **Descansar**: ele senta e recupera vida e humor até você chamar de novo ou ele ser atacado.
- **Craft** do Adam Sandler Photo: 1 papel + 1 bloco de ouro (sem forma).

## Humor, cansaço e inimigos

- Em **-100 de humor** ele não melhora mais: foto, comida e descanso não aumentam o humor.
- O modo terror não explode mais blocos sozinho. Ele só joga uma **TNT** quando uma parede grossa (ou que não cede) o impede de chegar ao oponente, e não joga se você estiver perto da explosão.
- Ele **sempre ataca pillagers e variantes** (vindicator, evoker, illusioner, ravager, witch), e eles o atacam de volta. Os outros mobs hostis, em geral (85% deles), o ignoram.
- Se ficar 10 minutos sem descansar, ele reclama no chat a cada 30 s e o humor cai um pouco a cada reclamação. Se você nunca o deixar descansar (menu > Descansar), o humor chega ao modo terror e ele ataca você.

## Instalar e compilar

1. Use Minecraft 1.20.1 com Forge 47.4.28 e Java 17.
2. Coloque `parasite-assistant-0.42.0.jar` na pasta `mods`.
3. O Netherite Supremo é opcional. Remova OptiFine se ele causar o erro `NoSuchMethodError` durante a inicialização do Forge.
4. Para compilar o código, execute `gradlew.bat build`. O arquivo final fica em `build/libs`.

## Limite atual

Esta é uma entidade assistente independente que usa a textura do ParasitePlayer. As habilidades internas exatas do mob original ainda não foram portadas para o modo terror.
## Dimensões distorcidas (0.31.0)

No modo terror (assistente já virou Stalker), **dormir** leva você a uma de 6 dimensões aleatórias. Dentro delas a **cama não explode**: usar uma cama te tira da dimensão (ou você volta sozinho depois de ~6 minutos). Comando de teste: `/distorted <frutiger_aero|dreamcore|terror|fogcore|old_minecraft|industrial_hell|return>`.

1. **frutiger_aero** – cidade futurista branca com vidro azul/verde, aquários com peixes.
2. **dreamcore** – cidadezinha de casas grandes e ruas de terra numa planície.
3. **terror** – lugar escuro de blocos distorcidos, sons invertidos.
4. **fogcore** – florestas e uma cidade abandonada sob neblina densa.
5. **old_minecraft** – só planície, selva e deserto, com texturas Golden Days.
6. **industrial_hell** – indústria infinita com canos, engrenagens, lava e neblina.

Cada dimensão tem blocos próprios (aba Blocos de Construção). Texturas Golden Days: "Golden Days Base" por PoeticRainbow (ver `assets/parasiteassistant/golden/credits.txt`).

### 0.34.0
- A corrupção do mundo (texturas, água preta, mobs corrompidos, creeper 5x) só acontece no **overworld**.
- Nenhum mob nasce nas dimensões distorcidas (só peixes dos aquários).
- **industrial_hell:** maioria em corredores apertados, alguns salões abertos; todos os blocos são inquebráveis.
- **frutiger_aero:** parte é planície com grama; as torres têm interior (salas verdes com sofás, coluna d'água, claraboia) e há cúpulas geodésicas.
- **fogcore:** árvores mortas, sem folhas, de madeira escura.
- **dreamcore:** casas isoladas e portas abertas com portal preto no topo de morros; o portal leva a outra dimensão de sonho.

### 0.34.0 – mobs únicos das dimensões
Cada mob existe em **um único exemplar**; se morrer, ressurge depois de 3 a 6 minutos para stalkear/atacar de novo.
- **dreamcore:** *Dream man* (17 HP, 6,7 de dano, rápido, escala paredes, anda de quatro) e *Eye* (25 HP, 7 de dano, atravessa blocos, stalkeia).
- **fogcore:** *Slenderman* (450 HP, 80 de dano, teletransporte, agarra, assiste de longe; base de enderman com textura/sons do pack) e *The Rake* (35 HP, 10 de dano, corre, rasteja por frestas; modelo/textura do CreepyPastaCraft).
- **terror:** *Herobrine* (1500 HP, 150 de dano, invencível, atravessa paredes, raios, tira mobs/jogador do mundo, rouba itens).
- **industrial_hell:** *Unfortunate Development* (do Stalker Overhaul: modelo, textura e sons; 500 HP; laser, stalk, quebra blocos).
Créditos: CreepyPastaCraft (Rake), Stalker Overhaul (Unfortunate Development), pack Slenderman "The MC Arrival" (textura/sons).

### 0.34.0
- Unfortunate Development agora usa **GeckoLib** (mesmo modelo/animações do mod original: correr ao caçar, andar calmo, parado, "avistou"), então fica de frente certa. **Requer o GeckoLib 4.8.6 instalado** junto do mod.
- 1350 de vida e 90 de dano; ele e o laser quebram os blocos da dimensão (menos bedrock).

### 0.35.0
- Stalker e Unfortunate Development percebem o jogador de longe (até 100 blocos) e através de blocos.
- Unfortunate Development: aproxima sem ser visto; quando o jogador o vê ele congela encarando e toca `spotted`; se o jogador se afastar/aproximar ou parar de olhar, persegue tocando `chase_1/3/4`.
- Ele só escala paredes se o jogador estiver bem acima (5+ blocos) e quebra somente o bloco que bloqueia a subida.
- Sons `cavenoise_1..4` são ambiente do industrial_hell (primeiro ~30-60 s após entrar, depois a cada 5-7 min).
- Morrer em uma dimensão de sonho devolve todo o inventário ao renascer.

### 0.36.0
- Quando o terror está ativo (assistente virou stalker), o mod Re-Avaritia (`avaritia`) é neutralizado, sem precisar dele para compilar:
  - Armadura de Avaritia: efeitos ruins (fraqueza, lentidão, fadiga, fome), vida reduzida a 1 e qualquer dano mata.
  - Qualquer item de Avaritia na mão causa 0 de dano; a espada não faz nada.
  - Itens e blocos de Avaritia não podem ser usados (clique, quebrar, comer, arco); o assistente avisa que o mod é "praticamente inútil".

### 0.36.1
- A neutralização do Re-Avaritia agora vale sempre, mesmo com o modo terror desativado.

### 0.37.0
- Armadura de Avaritia: a maldição agora usa atributos (lentidão, dano, velocidade de ataque), que o Avaritia não remove; a morte cancelada pela armadura/totem de Avaritia é restaurada.
- Dwellers (Stalker, Spider Stalker e mobs dos sonhos) mais inteligentes: alerta em bando, quem fica parado por 2min30 é caçado por todos, apagam tochas/lanternas ao caçar, stalker prevê o movimento do jogador.
- Terror mais assustador: batimentos e escuridão crescentes perto de dwellers, passos às costas, gritos distantes, relâmpagos falsos, sussurros invertidos e portas.

### 0.37.1
- Conjunto completo de Avaritia: o cancelamento/zeragem de dano (hurt e damage) do Avaritia agora é desfeito por último, então a armadura completa também mata com qualquer dano.

### 0.38.0
- parasite_player aparece na lista de jogadores (TAB) e a mensagem "parasite_player joined the game" aparece quando você entra no mundo.
- Domesticar (menu: Coletar / atividades): lobos, gatos e cavalos selvagens ficam seus; se você matar um animal que ele domesticou, ele perde 30 de humor.
- Conseguir comida: caça até 6 galinhas, porcos, vacas e ovelhas (deixa pelo menos 2 de cada por perto), coloca a carne em fornalha/defumador próximo (com combustível, se tiver) e avisa quando coloca e quando fica pronta.
- Minerar (visão): vê diamante, ferro e ouro através dos blocos até 20 blocos, avisa e cava só o necessário até chegar neles.

### 0.38.1
- O parasite_player usa a própria skin (rosto) na lista de jogadores (TAB).

### 0.38.2
- Os animais domesticados pertencem ao parasite_player (não ao jogador): ele os leva consigo, os chama de volta se ficarem longe e os lobos ajudam nas lutas dele. Matar um deles ainda custa 30 de humor.

### 0.38.3
- O assistente quebra blocos bem mais rápido (cerca de 3x) ao coletar minérios, madeira e ao cavar.

### 0.39.0
- O assistente age sozinho quando está livre (fora do modo terror), sem precisar de ordens:
  - Equipa armaduras e espadas melhores que estejam no estoque dele.
  - Fabrica o que consegue com o estoque, usando as receitas reais: tábuas, gravetos, espadas, armaduras de ferro/diamante e fornalha.
  - Funde minério de ferro/ouro bruto em fornalhas por perto e recolhe os lingotes.
  - Domestica lobos, gatos e cavalos selvagens que encontra perto.
  - Se estiver sem equipamento e livre por ~2 min, sai para buscar madeira ou minérios por até 3 min.
- Conquistas do assistente (aviso no chat como as do jogo, +5 de humor cada): Melhor amigo, Líder da matilha, Caçador, Chef de cozinha, Diamantes!, Adquirir ferro, Era do Ferro, Mão na massa, Hora de esquentar, Cobrir-me de armadura, Armadura completa, Armado e perigoso.
- As opções do menu continuam existindo.

### 0.39.1
- Conquistas também por itens que ele carrega (ferro, diamante, ouro), por exemplo se você der um lingote de ferro.
- Ele usa a mesa de trabalho: vai até ela para receitas 3x3, coloca uma se tiver uma no estoque, ou faz uma com 4 tábuas; reclama se não tiver mesa.
- Pega do chão armaduras e espadas que melhorem o que ele veste e equipa na hora.
- Checa o que fazer a cada 2 s (antes 5 s).

### 0.39.2
- Pegar equipamento do chão agora é checado a cada 1 s e não depende de o assistente estar "livre" (só de estar sem alvo, fora do terror e em pé). Pega na hora se estiver a até 2,5 blocos; se o item não for melhor que o que ele veste, ele avisa.
- Ao ver armadura ou espada melhor caída, ele avisa e vai correndo pegar.

### 0.42.0
- Eventos novos no modo terror (overworld), inspirados em wonderland.jar, The Broken Script, Flywheel of Terror e Belowland: mensagens de "Null" escritas ao contrário, Null entra/sai do mundo, título piscando, pirâmide de tijolos que surge sozinha, animais e aldeões te encarando, barulhos sem origem e raio quando você quebra blocos perto da sua cama.

### 0.41.1
- No modo terror a névoa, o céu cinza, o olho e as cores invertidas aparecem desde o início (antes só cresciam com a corrupção).

### 0.41.0
- Corrupção agora também no Nether e no End (nunca nas dimensões distorcidas).
- Blocos com cores invertidas, céu cinza de dia, neblina maior, sol vira um olho (frames do GIF) e partículas pretas caindo do céu.
- Mobs corrompidos com sons invertidos e mais lentos/graves.
- Stalker nada mais rápido que um barco, cava para baixo, quebra portas/vidros e sobe em pilar estilo ParasitePlayer do Netherite Supremo.

### 0.40.0
- O assistente nada de verdade: usa a pose e a animação de nado do jogador (corpo inclinado, braços e pernas nadando), mergulha atrás do alvo/dono e nada em ~14 blocos/s (mais rápido que um golfinho).
- Enquanto ele nada, jogadores a até 12 blocos ganham Graça do Golfinho II (só durante o nado, fora do modo terror).
