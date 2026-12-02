import { expect, type Locator } from '@playwright/test';

/** Verifica texto escuro sobre superfície clara e texto claro sobre superfície escura. */
export async function conferirContrasteDaSuperficie(texto: Locator, tema: 'claro' | 'escuro') {
  await expect(texto).toBeVisible();
  const cores = await texto.evaluate((elemento) => {
    const amostra = document.createElement('canvas').getContext('2d')!;
    const pintar = (cor: string) => {
      amostra.fillStyle = cor;
      amostra.fillRect(0, 0, 1, 1);
    };
    const luminancia = () => {
      const canais = Array.from(amostra.getImageData(0, 0, 1, 1).data, (valor) => {
        const canal = valor / 255;
        return canal <= 0.04045 ? canal / 12.92 : ((canal + 0.055) / 1.055) ** 2.4;
      });
      return canais[0] * 0.2126 + canais[1] * 0.7152 + canais[2] * 0.0722;
    };
    const fundos: string[] = [];
    for (let atual: Element | null = elemento; atual; atual = atual.parentElement) {
      fundos.unshift(getComputedStyle(atual).backgroundColor);
    }
    pintar('white');
    fundos.forEach(pintar);
    const fundo = luminancia();
    pintar(getComputedStyle(elemento).color);
    return { fundo, texto: luminancia() };
  });
  const [escura, clara] =
    tema === 'escuro' ? [cores.fundo, cores.texto] : [cores.texto, cores.fundo];
  expect(
    (clara + 0.05) / (escura + 0.05),
    `Contraste no modo ${tema}: ${texto}`,
  ).toBeGreaterThanOrEqual(4.5);
}
