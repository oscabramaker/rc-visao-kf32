# RC Visão para Android

**Veja o quadro inteiro da câmera do KF32 e ajuste a imagem enquanto pilota.** O RC Visão usa o transporte e os comandos do Video+ Car 1.1.6 e acrescenta uma interface em português, análise de imagem local e diagnóstico.

[**Baixar 3.0 Beta 1**](https://github.com/oscabramaker/rc-visao-kf32/releases/download/v3.0.0-beta.1/RC-Visao-3.0-beta1.apk) · [Versão estável 1.0](https://github.com/oscabramaker/rc-visao-kf32/releases/tag/v1.0.0) · [Relatar problema](https://github.com/oscabramaker/rc-visao-kf32/issues)

A 3.0 é uma prévia. A assinatura, o pacote, o cálculo do enquadramento e a inferência em uma foto foram verificados. A captura ao vivo, o desempenho da IA e os controles ainda precisam de validação no carrinho.

## Como começar

1. Instale o APK no Android. A beta atualiza o RC Visão assinado pelo projeto. O Video+ Car original permanece separado. Para reinstalar a 1.0 depois da beta, pode ser necessário desinstalar a beta e perder os ajustes locais.
2. Ligue o KF32, conecte o celular ao Wi-Fi do carrinho e mantenha a conexão mesmo sem internet. Feche outros aplicativos que usem a câmera.
3. Toque em **Abrir câmera**. Com o carrinho parado, segure **Painel** para voltar ao quadro inteiro em 1×.
4. Use **Pilotar** para alternar os controles da tela. **Mais** recupera a barra original. Volte em **Painel → Vídeo → Barra compacta**.

## Ajustar a lente

O KF32 usado como referência transmitiu MJPEG em 640 × 480 com proporção 4:3. Em uma tela de 2608 × 1220, o quadro completo ocupa aproximadamente 1627 × 1220 pixels. As faixas laterais são esperadas.

| Objetivo | Ajuste em Painel → Lente |
| --- | --- |
| Ver todas as bordas | **Quadro completo** restaura o formato recebido, os dois eixos, a curvatura e o zoom. |
| Ocupar a largura da tela | **Pano** redistribui a imagem com mais expansão nas laterais. Pode distorcer objetos nas bordas. |
| Corrigir um círculo achatado | Ajuste largura e altura separadamente. Use como referência um objeto redondo visto de frente. |
| Corrigir linhas curvas | Use uma porta como referência e mova **Curvatura** gradualmente a partir de 100%. |

Zoom e eixos acima de 100% podem recortar a imagem. O app não amplia o campo óptico, não muda a abertura física e não cria resolução adicional no sensor. Os ajustes são voltados à prévia. Confira o resultado das gravações no próprio celular.

## Assistência visual

Em **IA**, ative **Pessoas e objetos** e feche o painel. Comece com boa luz e um objeto grande, como uma cadeira. As caixas indicam a classe e a confiança. O número em milissegundos representa a análise local, não a latência da transmissão.

- **Detalhe no centro** examina uma região menor a cada três análises. O modo rápido dispensa essa etapa.
- **Confiança mínima** começa em 50%. Aumente para reduzir marcações falsas. Diminua se objetos estiverem sendo ignorados.
- **Alerta no centro** destaca objetos na zona central e alterações de contraste no piso. Não mede distância.
- **Seguir linha** indica uma direção estimada para faixas claras ou escuras. As guias de estacionamento são referências fixas.

A IA usa SSD MobileNet V1 localmente. A análise não envia imagens para um servidor. Ela pode errar, especialmente com pouca luz, objetos pequenos ou movimento. A direção e a frenagem permanecem manuais.

## Pilotagem e diagnóstico

O gamepad é experimental. Ative os joysticks na tela, desligue o sensor de movimento e habilite o gamepad em **Painel → Pilotar**. Centralize o analógico esquerdo antes de segurar L1. Solte L1 para enviar o comando neutro. Teste primeiro com as rodas suspensas.

Para investigar travamentos, use **Painel → Vídeo → Diagnóstico**. Espere 15 segundos e toque em **Copiar relatório**. Sem vídeo, use **Diagnóstico Wi-Fi** na entrada. O relatório oculta o nome completo da rede e pode incluir o gateway local. Revise o texto antes de publicar. Compare uma execução com IA ligada e outra desligada.

## Desenvolvimento

No Windows, com Java 17 e keytool no PATH, abra **Gerar-APK.cmd** e selecione sua cópia do Video+ Car 1.1.6. O gerador verifica os hashes, baixa as dependências, compila os fontes de [src](src), executa os testes e assina sua cópia. A assinatura local é diferente da distribuição. Guarde local.p12 e local.key em privado.

| Arquivo | SHA-256 |
| --- | --- |
| APK original aceito | `1590b14e1cfefe99bda9fb902a13a8c1c0bde7d53d9bbab9033e3f477d965106` |
| RC Visão 3.0 Beta 1 | `67c90af836b53d1dbe32f65811822daeb6418859fdb1121c878e997d097f15cb` |

Projeto independente sem vínculo com o fabricante. O APK usa componentes do Video+ Car, TensorFlow Lite 2.14 e o modelo SSD MobileNet V1 com metadados do TensorFlow. Os direitos dos componentes pertencem aos respectivos titulares. O código do projeto cobre as alterações, não o aplicativo original completo.
