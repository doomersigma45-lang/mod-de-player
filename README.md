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
- Recolhe itens caídos perto do dono e pode entregá-los. Humor alto melhora os presentes.
- O item **Adam Sandler Photo** usa a imagem fornecida. Clique com ele no assistente para acalmá-lo e recuperar 35 pontos de humor.
- No chat, mencione `parasite_player` e diga `construir casa` para pedir uma casinha de madeira. Ele também responde a pedidos de humor, seguir, esperar e cumprimentos.

## Menu do parasite_player

Clique com o **botão esquerdo** no parasite_player (sendo o dono) para abrir o menu. Agachado + clique, ou no modo terror, ainda bate nele.

1. **Dar item aleatório**: mostra a chance de vir um item OP (2% com humor -100, 26% com 0, 50% com 100). Tempo de espera de 10 s.
2. **Coletar**: escolha minérios ou madeira. Ele procura perto de você, quebra os blocos e guarda; entrega tudo quando enche ou quando você manda parar.
3. **Construir casa**: casa de terra ou casa de madeira (base de pedra, porta, teto de tronco com cerca).

## Instalar e compilar

1. Use Minecraft 1.20.1 com Forge 47.4.28 e Java 17.
2. Coloque `parasite-assistant-0.3.0.jar` na pasta `mods`.
3. O Netherite Supremo é opcional. Remova OptiFine se ele causar o erro `NoSuchMethodError` durante a inicialização do Forge.
4. Para compilar o código, execute `gradlew.bat build`. O arquivo final fica em `build/libs`.

## Limite atual

Esta é uma entidade assistente independente que usa a textura do ParasitePlayer. As habilidades internas exatas do mob original ainda não foram portadas para o modo terror.