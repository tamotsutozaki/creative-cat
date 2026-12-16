<p align="center"><img src="docs/titulos/titulo.png" alt="Gato Criativo" width="100%"></p>

<img align="right" src="docs/gato-mago.png" alt="O Gato Mago, um gato cinza e branco de chapéu de mago" width="300">

Mod para Minecraft (Fabric) em que um gato mago troca tempo de modo criativo por conquistas.

Você escolhe com o gato uma conquista que ainda não fez, pode ser do Minecraft ou de qualquer mod instalado, cumpre ela no sobrevivência e volta pra ele carimbar o contrato. Cada conquista carimbada vale 30 minutos de criativo no seu banco de tempo. O criativo do gato serve só pra construir: o menu mostra apenas blocos de construção e não dá pra pegar itens, abrir baús, atacar nem ganhar conquistas enquanto ele estiver ligado.

<br clear="right">

<p><img src="docs/titulos/requisitos.png" alt="Requisitos" height="60"></p>

- Minecraft 26.3
- Fabric Loader 0.20.1 ou mais novo
- [Fabric API](https://modrinth.com/mod/fabric-api)
- [GeckoLib](https://modrinth.com/mod/geckolib) 5.5.7 ou mais novo
- Java 25

O mod precisa estar instalado no servidor e em todos os jogadores.

<p><img src="docs/titulos/como-jogar.png" alt="Como jogar" height="60"></p>

1. Faça o **Sino do Gato** (barbante, barra de ouro e pepita de ouro, um embaixo do outro) e toque o sino. O gato aparece na sua frente. Só existe um gato por mundo; tocar o sino de novo chama ele de onde estiver, inclusive de outra dimensão.
2. Clique com o botão direito no gato pra abrir o pergaminho do contrato. Escolha um mod e depois uma conquista.
3. Faça a conquista. O gato avisa no chat quando ela estiver feita.
4. Volte até o gato (ou toque o sino) e clique em **Carimbar!**. O tempo entra no seu banco.
5. No pergaminho, **Ativar criativo** guarda seu inventário e liga o criativo. O relógio fica ao lado da barra de itens. Pra pausar, volte até o gato. Quando o tempo acaba, você volta ao sobrevivência com o inventário de antes e, se estiver voando, desce devagar sem dano de queda.

Cada jogador tem a sua escolha e o seu banco. Dá pra trocar de conquista a qualquer momento antes de cumprir.

Shift + clique direito faz o gato sentar ou seguir você.

<p><img src="docs/titulos/o-que-fica-de-fora.png" alt="O que fica de fora" height="60"></p>

- **Conquistas:** coleções (todos os biomas, todas as comidas…), conquistas que pedem mais de 2 jogadores e algumas piadas. Conquistas com 6 requisitos ou mais são tratadas como coleção automaticamente, inclusive as de mods que o Gato Criativo não conhece.
- **Itens no criativo:** minérios e itens valiosos, blocos de progresso (mesa de encantamento, bigorna, sinalizador, conduíte, âncora de renascimento…), TNT, máquinas e baús de mods, ovos de spawn e afins. Baldes de água e lava, quadros, molduras, suportes de armadura, mudas e sementes são liberados.

<p><img src="docs/titulos/configuracao.png" alt="Configuração" height="60"></p>

O arquivo `config/gatocriativo.json` é criado na primeira vez que o mundo abre. Só vale o arquivo de quem hospeda o mundo.

| Campo | Padrão | O que faz |
|---|---|---|
| `minutos_por_conquista` | 30 | Quanto criativo cada conquista carimbada rende. |
| `distancia_do_gato_em_blocos` | 8 | A que distância do gato dá pra usar o pergaminho. |
| `itens_liberados_no_criativo` | vazio | Itens liberados mesmo estando proibidos, ex.: `"minecraft:lapis_block"`. |
| `itens_proibidos_no_criativo` | vazio | Itens tirados do criativo do gato. Pra tirar um mod inteiro: `"nomedomod:*"`. |

Depois de mudar, use `/gato recarregar` ou reabra o mundo.

<p><img src="docs/titulos/conquistas-por-datapack.png" alt="Conquistas por datapack" height="60"></p>

As conquistas excluídas e o nome de cada mod no pergaminho ficam em `data/gatocriativo/conquistas/<namespace>.json`, um arquivo por namespace de conquistas. Dá pra sobrescrever ou acrescentar por datapack:

```json
{
	"mod": "Nome que aparece no pergaminho",
	"excluidas": [
		"namespace:caminho/da_conquista"
	]
}
```

As tags `gatocriativo:proibidos` e `gatocriativo:permitidos` (itens) e `gatocriativo:inquebraveis` (blocos) também podem ser mudadas por datapack.

<p><img src="docs/titulos/comandos.png" alt="Comandos" height="60"></p>

Todos precisam de permissão de operador.

| Comando | O que faz |
|---|---|
| `/gato onde` | Diz onde o gato está e o que está fazendo. |
| `/gato conquistas [jogador]` | Quantas conquistas ainda dá pra escolher, por mod. |
| `/gato oferece <conquista>` | Se o gato oferece uma conquista e, se não, por quê. |
| `/gato banco [jogador] [minutos]` | Mostra ou muda o tempo de criativo no banco. |
| `/gato cumprir [jogador]` | Completa na hora a conquista escolhida. |
| `/gato recarregar` | Relê a config. |
| `/gato pao` · `dormir` · `acordar` | Muda o humor do gato. |
| `/gato sumir` | Remove o gato; o próximo toque do sino cria outro. |

<p><img src="docs/titulos/compilando.png" alt="Compilando" height="60"></p>

Com o JDK 25 instalado:

```
./gradlew build
```

O jar fica em `build/libs/`.

<p><img src="docs/titulos/licenca.png" alt="Licença" height="60"></p>

[MIT](LICENSE)
