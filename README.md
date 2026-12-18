# EX2 Custom Horn

Buzina customizada / soundboard no **alto-falante externo (AVAS)** do Geely EX2 (Geometry E).

## O que faz

- 🔎 **Busca sons no [My Instants](https://www.myinstants.com)** e toca na hora no alto-falante externo do carro.
- 🎛️ **Soundboard** estilo My Instants: toque pra prévia, segure pra salvar.
- 📂 **Importa áudios da USB** (mp3, wav, ogg, m4a).
- 🫧 **Bolha flutuante** com até 3 botões por cima de qualquer app — cor e emoji configuráveis por botão. Com 1 só som, a própria bolha é o gatilho.
- 🔊 **Controle de volume**: sobe o volume do AVAS só durante o som e restaura depois (não mexe no alerta de pedestre).

## ⚠️ Uso consciente

Este app é feito para **brincadeiras e diversão**. **Não** deve ser usado para:

- brigas de trânsito ou provocar/intimidar outros motoristas e pedestres;
- **simular viaturas, sirenes ou veículos de emergência** (polícia, ambulância, bombeiros) — além de perigoso, é crime;
- qualquer uso que atrapalhe, assuste ou coloque alguém em risco.

O alto-falante externo tem uso definido por lei (ver arts. 227–229 do CTB). **Não nos responsabilizamos** por multas, infrações, acidentes ou qualquer consequência do uso. Use com sabedoria e bom senso.

## Requisitos

Funciona **apenas no Geely EX2 com a central desbloqueada** — é um app de sistema (assinado com a chave de plataforma). O desbloqueio da central é feito pela **[sapodrive.com](https://sapodrive.com)**.

## Instalação

Baixe o `.apk` mais recente em **[Releases](../../releases)** e instale na central desbloqueada:

```
adb install -r customhorn.apk
```

## Contribuir

Código aberto — **PRs são bem-vindos**. O build usa `aapt2` + `javac` + `d8` (veja `build.sh`); a assinatura precisa da chave de plataforma do AOSP.

## Notas

- O AVAS é item de segurança (alerta de pedestre). O app **só adiciona** sons sob demanda — não desliga o alerta.
- Sons embutidos (`assets/sounds/`) são de domínio público / CC0.
- A busca do My Instants é uso pessoal, raspando a página pública; é um endpoint não-oficial e pode mudar.
- Projeto não oficial, sem afiliação com My Instants, Geely ou Sapo.
