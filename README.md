# Parasite Assistant: Terror

Projeto-base para Forge 1.20.1 / 47.2.0, em Java 17. Não requer o mod Netherite Supremo. A textura do ParasitePlayer está incluída no projeto.

## Recursos

- Nome visível `parasite_player`.
- Ao interagir pela primeira vez, passa a acompanhar o jogador.
- No modo assistente, protege o dono contra monstros e recolhe itens caídos próximos. Clique nele com a mão vazia para receber os recursos guardados.
- Humor persistente de 0 a 100. Ferir aldeões, vendedores ambulantes ou golens de ferro perto dele reduz 25 pontos.
- Com humor acima de 80, compartilha pilhas maiores e presentes melhores.
- Com humor até 15, entra no modo terror e persegue jogadores que não sejam seu dono.
- O item **Adam Sandler Photo** usa a imagem fornecida como textura. Clique com ele no assistente para consumir a foto, acalmá-lo e aumentar o humor em 35 pontos. O item aparece na aba Ferramentas e Utilidades do criativo.
- Carne podre e olhos de aranha reduzem o humor para facilitar o teste do modo terror.

## Compilar

1. Instale Minecraft 1.20.1, Forge 47.2.0, Netherite Supremo 1.85.0 e um JDK 17.
2. Execute `gradlew.bat build` nesta pasta. O Gradle Wrapper baixa a versão necessária automaticamente.
3. O arquivo compilado aparece em `build/libs`. Uma cópia desta compilação está em `dist`.

Para testar, execute `gradlew.bat runClient`. No mundo, invoque o mob com `/summon parasiteassistant:parasite_player`.

## Independente do mod original

A textura do ParasitePlayer e todos os recursos usados são incluídos no próprio JAR. Não há dependência de código nem de assets do Netherite Supremo. Esta base cria uma entidade assistente própria; os ataques e habilidades exatos do mob original ainda não foram portados para o modo terror.