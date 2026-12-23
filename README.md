# Launcher por Voz para Baixa Visão

Alô Vô é uma tela inicial de Android, em português, para idosos com baixa visão.

> Primeira versão: comandos e busca de contatos têm testes automáticos. Telas, voz e chamadas ainda precisam ser testadas em aparelhos reais.

- **FALAR**: "ligar para a Maria", "ligar para o João pelo WhatsApp", "que horas são", "quem me ligou", "ler mensagens", "abrir configurações", "tocar Roberto Carlos no YouTube"
- **Cinco botões gigantes**, que falam o próprio nome: Telefone, WhatsApp, YouTube, Câmera e Fotos
- **Anuncia em voz alta quem está ligando**, no telefone e no WhatsApp, com botões enormes de atender e desligar
- **Ajustes** para quem cuida: segure a hora por 3 segundos ou diga "ajustes"

Java puro, sem bibliotecas. Android 8 ou mais novo. O app não pede acesso à internet; o reconhecimento de fala é feito pelo serviço de voz do celular.

## Compilar

No Ubuntu 24.04:

```bash
sudo apt install openjdk-21-jdk-headless aapt apksigner zipalign dalvik-exchange libandroid-23-java
./build.sh        # gera AloVo.apk e, na primeira vez, a chave de assinatura chave.jks
```

A senha da chave vem da variável `ALOVO_SENHA` ou do arquivo `senha-chave.txt`, criado na primeira vez. Guarde a chave e a senha: sem elas não dá para atualizar o app já instalado. Nenhuma das duas vai para o repositório.

## Privacidade

O app lê contatos, histórico de chamadas e notificações do WhatsApp só para falar em voz alta e fazer ligações. Ele não tem permissão de internet e não envia nada.

## Testes

```bash
mkdir -p /tmp/t && javac -encoding UTF-8 -d /tmp/t src/br/alovo/{Comando,Contato,Buscador}.java test/Teste.java && java -cp /tmp/t Teste
```

Os testes cobrem os comandos de voz e a busca de contatos. Telas e chamadas precisam ser testadas no aparelho.
