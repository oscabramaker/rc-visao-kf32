# RC Visão • KF32

**A câmera do carrinho fica espremida ou com zoom demais?** O RC Visão adiciona um botão **Lente** à tela de direção do Video+ Car para ajustar o vídeo ao vivo sem mexer nos controles.

[**Baixar o APK para Android**](https://github.com/oscabramaker/rc-visao-kf32/releases/download/v1.0.0/RC-Visao-KF32.apk) · [Versões](https://github.com/oscabramaker/rc-visao-kf32/releases) · [Relatar um problema](https://github.com/oscabramaker/rc-visao-kf32/issues)

Versão independente baseada no Video+ Car 1.1.6. Correção confirmada por um usuário do KF32. Outros modelos e versões do aplicativo ainda precisam de testes. Não há versão para iPhone.

## Primeira volta

1. Instale o APK no Android. Ele pode ficar ao lado do Video+ Car original.
2. Ligue o carrinho e conecte o celular ao Wi-Fi dele. No modelo testado, o nome começa com `rccar_`. Mantenha a conexão mesmo se o celular indicar que a rede está sem internet.
3. Feche o aplicativo original, abra **RC Visão** e entre na tela de direção.
4. Com o carrinho parado, toque em **Lente** no centro inferior. Comece em **Auto**, com zoom e largura em **100%**.

## Como acertar a imagem

Aponte a câmera de frente para um objeto circular, como um relógio de parede. Use o centro da imagem para avaliar o formato.

| O que você vê | O que ajustar |
| --- | --- |
| Círculo estreito e alto | Experimente **16:9** ou aumente a largura aos poucos. |
| Círculo largo e baixo | Experimente **4:3** ou diminua a largura. |
| Bordas cortadas | Volte a **Auto** e deixe o zoom em **100%**. |
| Faixas pretas | Elas preservam o enquadramento quando a tela e a câmera têm formatos diferentes. **Tela** ocupa o espaço disponível e pode distorcer a imagem. |

O zoom vai de 60% a 200% e a largura de 50% a 180%. O app salva os ajustes. Para voltar ao padrão, segure **Lente** ou toque em **Restaurar**.

A correção atua na visualização ao vivo. Fotos e gravações seguem o processamento original. Reduzir o zoom não recupera áreas que a câmera deixou fora da transmissão.

## Para desenvolvedores

[**Lens.java**](Lens.java) contém a interface e a lógica de enquadramento. O componente lê as dimensões do vídeo, calcula o maior retângulo que cabe na tela e aplica a largura e o zoom escolhidos. O gerador usa a versão compilada em `classes4.dex`.

Para gerar uma cópia com sua própria assinatura no Windows, baixe o código do repositório, extraia o ZIP e use Java 17 com `java` e `keytool` no PATH. Abra **Gerar-APK.cmd** e selecione sua cópia do Video+ Car 1.1.6. O script baixa Apktool e Uber APK Signer, confere os hashes e grava o APK em uma nova pasta `build-*`. A chave local e sua senha protegida pelo Windows ficam em `local.p12` e `local.key`. Mantenha esses arquivos privados. Uma compilação com outra assinatura não atualiza diretamente a versão publicada.

| Arquivo | SHA-256 |
| --- | --- |
| APK original aceito pelo gerador | `1590b14e1cfefe99bda9fb902a13a8c1c0bde7d53d9bbab9033e3f477d965106` |
| RC Visão v1.0.0 publicado | `2efe73b6069fad6155efae63a4321f734d0ec51f34e404574cc7e088a1c04318` |

Projeto comunitário sem vínculo com o fabricante. O APK inclui componentes do aplicativo original. Os direitos desses componentes pertencem aos respectivos titulares.

Ao relatar um problema, informe o modelo do carrinho, o celular, a versão do Android e os ajustes usados. Evite publicar senhas, o nome completo da rede ou imagens com dados pessoais.
